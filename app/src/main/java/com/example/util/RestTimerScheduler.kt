package com.example.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.MainActivity

object RestTimerScheduler {
    const val ACTION_REST_TIMER_EXPIRED = "com.example.fitpulse.ACTION_REST_TIMER_EXPIRED"
    const val EXTRA_TIMER_NAME = "extra_timer_name"
    const val EXTRA_TIMER_END_TIME = "extra_timer_end_time"
    private const val REQUEST_CODE = 9021
    private const val TAG = "RestTimerScheduler"
    private const val PENDING_PREFS = "rest_timer_pending"
    private const val KEY_END_TIME = "end_time"
    private const val KEY_NAME = "name"

    /**
     * Schedules an exact system alarm to trigger when the rest timer duration completes.
     * Works when the app is in the background, screen is off, or device is in Doze/standby.
     *
     * @param endTimeMillis absolute end time of the timer. It travels with the alarm so the
     * receiver can de-duplicate the alert against the in-app countdown loop.
     */
    fun scheduleRestTimer(context: Context, durationSeconds: Int, timerName: String, endTimeMillis: Long) {
        val totalSec = durationSeconds.coerceAtLeast(1)
        val triggerAtMillis = if (endTimeMillis > 0L) endTimeMillis else System.currentTimeMillis() + (totalSec * 1000L)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val intent = Intent(context, RestTimerReceiver::class.java).apply {
            action = ACTION_REST_TIMER_EXPIRED
            putExtra(EXTRA_TIMER_NAME, timerName)
            putExtra(EXTRA_TIMER_END_TIME, endTimeMillis)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Persisted so a reboot/package replacement can reschedule (or fire) this timer;
        // alarms themselves do not survive either event.
        runCatching {
            context.applicationContext.getSharedPreferences(PENDING_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putLong(KEY_END_TIME, triggerAtMillis)
                .putString(KEY_NAME, timerName)
                .commit()
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                } else {
                    // No exact-alarm permission: setAlarmClock is exact and permission-exempt.
                    // The previous inexact fallback (setAndAllowWhileIdle) was delivered up to
                    // tens of seconds EARLY in the field, which also double-alerted (early
                    // receiver fire + on-time in-app finish). The alarm-clock icon side effect
                    // is accepted: timing correctness is the feature.
                    Log.w(TAG, "exact alarm permission unavailable; falling back to setAlarmClock")
                    alarmManager.setAlarmClock(
                        AlarmManager.AlarmClockInfo(triggerAtMillis, pendingIntent),
                        pendingIntent
                    )
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (e: SecurityException) {
            // Permission raced away: setAlarmClock needs no permission; inexact is last resort.
            Log.w(TAG, "exact alarm scheduling denied; falling back to setAlarmClock", e)
            try {
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAtMillis, pendingIntent),
                    pendingIntent
                )
            } catch (_: Exception) {
                try {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                } catch (fallbackError: Exception) {
                    Log.w(TAG, "could not schedule rest timer", fallbackError)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "could not schedule rest timer", e)
        }
    }

    /**
     * Cancels any scheduled rest timer alarm.
     */
    fun cancelRestTimer(context: Context) {
        clearPendingTimer(context)
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, RestTimerReceiver::class.java).apply {
                action = ACTION_REST_TIMER_EXPIRED
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pendingIntent)
        } catch (_: Exception) {}
    }

    /** The persisted pending timer as (end time millis, timer name), or null when none. */
    internal fun pendingTimer(context: Context): Pair<Long, String>? = runCatching {
        val prefs = context.applicationContext.getSharedPreferences(PENDING_PREFS, Context.MODE_PRIVATE)
        val endTime = prefs.getLong(KEY_END_TIME, 0L)
        if (endTime <= 0L) null else endTime to (prefs.getString(KEY_NAME, null) ?: "")
    }.getOrNull()

    /** Drops the persisted pending timer; called when it is cancelled or has fired. */
    internal fun clearPendingTimer(context: Context) {
        runCatching {
            context.applicationContext.getSharedPreferences(PENDING_PREFS, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .commit()
        }
    }
}
