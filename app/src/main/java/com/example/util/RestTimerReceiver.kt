package com.example.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import java.util.Locale

class RestTimerReceiver : BroadcastReceiver() {
    companion object {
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
            return "${base}_$tag"
        }

        private fun resolvedLocale(context: Context): Locale {
            val locales = context.resources.configuration.locales
            return if (locales.size() > 0) locales[0] else Locale.getDefault()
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
        val timerName = intent?.getStringExtra(RestTimerScheduler.EXTRA_TIMER_NAME)
            ?.takeIf { it.isNotBlank() }
            ?: context.getString(R.string.notification_rest_timer_default_name)
        val endTime = intent?.getLongExtra(RestTimerScheduler.EXTRA_TIMER_END_TIME, 0L) ?: 0L
        // Identifies this exact timer so the alarm broadcast and the in-app countdown loop
        // never play the alert twice for the same rest period.
        val timerKey = if (endTime > 0L) endTime.toString() else "alarm_${System.currentTimeMillis()}"

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wakeLock = powerManager?.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "fitpulse:rest_timer_wakelock"
        )

        try {
            // Keep the CPU awake for the whole alert (~3s sound) even if the app was closed
            // or the device was dozing.
            wakeLock?.acquire(
                (RestTimerAlertCoordinator.ALERT_DURATION_MS + 2_000L).coerceAtMost(10_000L)
            )

            // 1. Phone vibration + alert sound ("beep beep beep" ... pause ... "beeeeeep")
            RestTimerAlertCoordinator.playFinishedAlert(context, timerKey)

            // 2. Notify in-memory event manager for active ViewModels/screens
            RestTimerEventManager.notifyFinished()

            // 3. Post system notification
            showFinishedNotification(context, timerName)
        } catch (_: Exception) {
        } finally {
            if (wakeLock?.isHeld == true) {
                try {
                    wakeLock.release()
                } catch (_: Exception) {}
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
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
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
