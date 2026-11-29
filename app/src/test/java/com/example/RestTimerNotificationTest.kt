/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 */
package com.example

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.util.RestTimerReceiver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

/** Focused checks for rest-timer notification copy and the locale-aware channel strategy. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RestTimerNotificationTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test
    fun `notification copy is resource backed and keeps the timer name placeholder`() {
        assertEquals(
            "Workout Rest Timer",
            context.getString(R.string.notification_rest_channel_name)
        )
        assertEquals(
            "Alerts when your rest timer finishes",
            context.getString(R.string.notification_rest_channel_description)
        )
        assertEquals("Rest Finished! 📳", context.getString(R.string.notification_rest_title))
        assertEquals(
            "Leg Day is complete. Ready for your next set!",
            context.getString(R.string.notification_rest_body, "Leg Day")
        )
        assertEquals("Rest Timer", context.getString(R.string.notification_rest_timer_default_name))
    }

    @Test
    fun `channel ids are locale specific and only app owned ids are eligible for deletion`() {
        val english = RestTimerReceiver.channelId(context, Locale.US)
        val german = RestTimerReceiver.channelId(context, Locale.GERMANY)
        assertNotEquals(english, german)
        assertTrue(english.startsWith("fitpulse_rest_timer_channel_"))
        assertTrue(RestTimerReceiver.isAppOwnedChannel(context, RestTimerReceiver.LEGACY_CHANNEL_ID))
        assertTrue(RestTimerReceiver.isAppOwnedChannel(context, english))
        assertFalse(RestTimerReceiver.isAppOwnedChannel(context, "another_apps_channel"))
    }

    @Test
    fun `a locale switch creates the new channel and retires only the previous app channel`() {
        val manager = context.getSystemService(NotificationManager::class.java) as NotificationManager
        val prefs = context.getSharedPreferences("fitpulse_notification_channels", Context.MODE_PRIVATE)
        val previousId = RestTimerReceiver.channelId(context, Locale.FRANCE)
        val foreignId = "another_apps_channel"

        manager.createNotificationChannel(
            NotificationChannel(previousId, "previous", NotificationManager.IMPORTANCE_DEFAULT)
        )
        manager.createNotificationChannel(
            NotificationChannel(foreignId, "foreign", NotificationManager.IMPORTANCE_DEFAULT)
        )
        prefs.edit().putString("rest_timer_channel_id", previousId).apply()

        val currentId = RestTimerReceiver.currentChannelId(context, manager, Locale.GERMANY)
        val channelIds = manager.notificationChannels.map { it.id }

        assertEquals(RestTimerReceiver.channelId(context, Locale.GERMANY), currentId)
        assertTrue(currentId in channelIds)
        assertFalse(previousId in channelIds)
        assertTrue("a channel owned by another app must never be deleted", foreignId in channelIds)

        val current = manager.getNotificationChannel(currentId)
        assertEquals("Workout Rest Timer", current.name.toString())
        assertEquals("Alerts when your rest timer finishes", current.description.toString())

        prefs.edit().clear().apply()
    }
}
