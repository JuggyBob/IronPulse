package com.example.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.locale.AppLanguage
import com.example.data.locale.AppLocale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

class RestTimerReceiver : BroadcastReceiver() {
    companion object {
        private const val TAG = "RestTimerReceiver"

        /** Channel id used by older builds; retired during the locale-channel migration. */
        internal const val LEGACY_CHANNEL_ID = "fitpulse_rest_timer_channel"
        const val NOTIFICATION_ID = 4001

        private const val CHANNEL_PREF = "fitpulse_notification_channels"
        private const val KEY_LAST_CHANNEL = "rest_timer_channel_id"

        /**
         * Locale-qualified channel id.
         *
         * Android does not allow a created channel's name or description to be renamed. A channel
         * is therefore created per locale: each language gets a channel whose visible name and
         * description are correct in that language. On the next alert the previous app-owned
         * channel is deleted (never another app's channel), so at most one of our channels is
         * visible in system settings. The legacy id from older builds is retired the same way.
         */
        internal fun channelId(context: Context): String = channelId(context, resolvedLocale(context))

        /** Explicit-locale overload for tests and for a future injected app locale. */
        internal fun channelId(context: Context, locale: Locale): String {
            val base = context.getString(R.string.notification_rest_channel_id_base)
            val tag = locale.toLanguageTag().ifBlank { "en" }.lowercase(Locale.ROOT).replace('-', '_')
            return "${base}_${tag}_silent"
        }

        private fun resolvedLocale(context: Context): Locale {
            // The persisted app language wins over the system locale, which is all a cold
            // receiver process would otherwise see on pre-33 devices.
            val tag = AppLocale.persistedTagBlocking(context)
            val language = if (tag.isBlank()) {
                AppLocale.platformLanguage(context) ?: AppLanguage.DEFAULT
            } else {
                AppLanguage.fromTag(tag)
            }
            return language.displayLocale
        }

        private fun localizedContext(context: Context): Context {
            val tag = AppLocale.persistedTagBlocking(context)
            val language = if (tag.isBlank()) {
                AppLocale.platformLanguage(context) ?: AppLanguage.DEFAULT
            } else {
                AppLanguage.fromTag(tag)
            }
            return AppLocale.wrap(context.applicationContext, language)
        }

        /** Guard rail: only channels this app owns may be deleted during a locale switch. */
        internal fun isAppOwnedChannel(context: Context, id: String): Boolean {
            val base = context.getString(R.string.notification_rest_channel_id_base)
            return id == LEGACY_CHANNEL_ID || id.startsWith("${base}_")
        }

        internal fun currentChannelId(
            context: Context,
            manager: NotificationManager,
            locale: Locale = resolvedLocale(context)
        ): String {
            val id = channelId(context, locale)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val prefs = context.getSharedPreferences(CHANNEL_PREF, Context.MODE_PRIVATE)
                val previous = prefs.getString(KEY_LAST_CHANNEL, null)
                buildSet {
                    previous?.let { add(it) }
                    add(LEGACY_CHANNEL_ID)
                }.filter { it != id && isAppOwnedChannel(context, it) }
                    .forEach { manager.deleteNotificationChannel(it) }

                val channel = NotificationChannel(
                    id,
                    context.getString(R.string.notification_rest_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.notification_rest_channel_description)
                    // Silent channel: the alert sound is played by the app itself on the alarm
                    // stream per user settings. A channel ding would double-alert and duck
                    // music playback at timer end.
                    setSound(null, null)
                    // The vibration is played by the app itself with a controlled pattern,
                    // so the channel must not add a second, competing buzz.
                    enableVibration(false)
                    enableLights(true)
                }
                manager.createNotificationChannel(channel)
                prefs.edit().putString(KEY_LAST_CHANNEL, id).apply()
            }
            return id
        }
    }

    override fun onReceive(context: Context, intent: Intent?) {
        var timerName = intent?.getStringExtra(RestTimerScheduler.EXTRA_TIMER_NAME)
            ?.takeIf { it.isNotBlank() }
            ?: context.getString(R.string.notification_rest_timer_default_name)
        var endTime = intent?.getLongExtra(RestTimerScheduler.EXTRA_TIMER_END_TIME, 0L) ?: 0L

        // Alarms do not survive a reboot or an app update: restore the persisted timer
        // instead of silently losing the alert.
        val action = intent?.action
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val pending = RestTimerScheduler.pendingTimer(context) ?: return
            val nowMs = System.currentTimeMillis()
            if (pending.first > nowMs) {
                val remainingSeconds = ((pending.first - nowMs) / 1000L).toInt().coerceAtLeast(1)
                RestTimerScheduler.scheduleRestTimer(context, remainingSeconds, pending.second, pending.first)
                return
            }
            // The end time passed while the device was off: fall through and alert now.
            endTime = pending.first
            timerName = pending.second.takeIf { it.isNotBlank() } ?: timerName
        }
        // This firing consumes the persisted timer (also a no-op after the boot branch above).
        RestTimerScheduler.clearPendingTimer(context)

        // Inexact fallback alarms can be delivered well before the trigger time. An early
        // broadcast must reschedule silently for the real end time instead of alerting early
        // (the in-app loop would then alert again at the true end, double-beeping).
        if (endTime > 0L) {
            val remainingMs = endTime - System.currentTimeMillis()
            if (remainingMs > 2_000L) {
                val remainingSeconds = ((remainingMs + 999L) / 1000L).toInt().coerceAtLeast(1)
                RestTimerScheduler.scheduleRestTimer(context, remainingSeconds, timerName, endTime)
                return
            }
        }

        // Identifies this exact timer so the alarm broadcast and the in-app countdown loop
        // never play the alert twice for the same rest period.
        val timerKey = if (endTime > 0L) endTime.toString() else "alarm_${System.currentTimeMillis()}"
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wakeLock = powerManager?.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "fitpulse:rest_timer_wakelock"
        )

        // goAsync keeps the broadcast (and this process) alive until the alert has finished
        // playing; the wake lock is held for the same span instead of being released as soon
        // as the synchronous setup returns.
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                try {
                    // Keep the CPU awake for the whole alert (~3s sound) even if the app was
                    // closed or the device was dozing.
                    wakeLock?.acquire(
                        (RestTimerAlertCoordinator.ALERT_DURATION_MS + 2_000L).coerceAtMost(10_000L)
                    )
                } catch (e: Exception) {
                    Log.w(TAG, "could not acquire the rest-timer wake lock", e)
                }

                // 1. Phone vibration + alert sound ("beep beep beep" ... pause ... "beeeeeep")
                runCatching { RestTimerAlertCoordinator.playFinishedAlert(context, timerKey) }
                    .onFailure { Log.w(TAG, "rest-timer alert playback failed", it) }

                // 2. Notify in-memory event manager for active ViewModels/screens
                runCatching { RestTimerEventManager.notifyFinished(endTime) }
                    .onFailure { Log.w(TAG, "rest-timer in-app finish signal failed", it) }

                // 3. Post system notification, with strings in the persisted app language
                runCatching { showFinishedNotification(localizedContext(context), timerName) }
                    .onFailure { Log.w(TAG, "rest-timer notification failed", it) }

                delay(RestTimerAlertCoordinator.ALERT_DURATION_MS)
            } finally {
                if (wakeLock?.isHeld == true) {
                    try {
                        wakeLock.release()
                    } catch (_: Exception) {}
                }
                pendingResult.finish()
            }
        }
    }

    private fun showFinishedNotification(context: Context, timerName: String) {
        try {
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    ?: return
            val channelId = currentChannelId(context, notificationManager)

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingOpenIntent = PendingIntent.getActivity(
                context,
                0,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(context.getString(R.string.notification_rest_title))
                .setContentText(context.getString(R.string.notification_rest_body, timerName))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingOpenIntent)
                .build()

            notificationManager.notify(NOTIFICATION_ID, notification)
        } catch (_: Exception) {}
    }
}
