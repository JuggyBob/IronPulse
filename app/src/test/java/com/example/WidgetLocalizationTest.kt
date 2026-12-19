/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 */
package com.example

import com.example.data.locale.AppLanguage
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.datastore.preferences.core.edit
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.model.HomeDashboard
import com.example.data.model.Weekday
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.preferences.userDataStore
import com.example.widget.WidgetLocaleFormatting
import com.example.widget.WorkoutWidgetDataSource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

/**
 * Focused localisation checks for the three launcher widgets.
 *
 * Widget text lives in RemoteViews, which has no test tags, so the preview layouts are inflated
 * and their TextView content is compared with the feature-owned resources. Count wording is
 * asserted through Android plurals, and weekday initials through the shared locale seam.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WidgetLocalizationTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun text(view: View, id: Int): String =
        (view.findViewById(id) as TextView).text.toString()

    @Test
    fun `every widget preview label resolves to a resource instead of a hardcoded literal`() {
        val streak = LayoutInflater.from(context).inflate(R.layout.widget_streak, null, false)
        assertEquals(context.getString(R.string.widget_streak_title), text(streak, R.id.widget_streak_title))
        assertEquals(
            context.getString(R.string.widget_streak_count_placeholder),
            text(streak, R.id.widget_streak_current_a)
        )
        assertEquals(
            context.getString(R.string.widget_streak_count_placeholder),
            text(streak, R.id.widget_streak_current_b)
        )
        assertEquals(
            context.getString(R.string.widget_streak_days_preview),
            text(streak, R.id.widget_streak_label)
        )
        assertEquals(
            context.getString(R.string.widget_streak_best_preview),
            text(streak, R.id.widget_streak_best)
        )
        assertEquals(
            context.getString(R.string.widget_streak_flame_description),
            (streak.findViewById(R.id.widget_streak_flame) as ImageView).contentDescription.toString()
        )

        val weekly = LayoutInflater.from(context).inflate(R.layout.widget_weekly, null, false)
        assertEquals(context.getString(R.string.widget_today_rest), text(weekly, R.id.widget_weekly_today))
        assertEquals(context.getString(R.string.widget_action_start), text(weekly, R.id.widget_weekly_action))

        val profile = LayoutInflater.from(context).inflate(R.layout.widget_profile, null, false)
        assertEquals(
            context.getString(R.string.widget_profile_initial_placeholder),
            text(profile, R.id.widget_profile_initial)
        )
        assertEquals(context.getString(R.string.widget_profile_title), text(profile, R.id.widget_profile_name))
        assertEquals(
            context.getString(R.string.widget_profile_subtitle_label),
            text(profile, R.id.widget_profile_subtitle)
        )
        assertEquals(
            context.getString(R.string.widget_profile_weight_label),
            text(profile, R.id.widget_profile_weight_label)
        )
        assertEquals(
            context.getString(R.string.widget_profile_height_label),
            text(profile, R.id.widget_profile_height_label)
        )
        assertEquals(
            context.getString(R.string.widget_profile_bmi_label),
            text(profile, R.id.widget_profile_bmi_label)
        )
    }

    @Test
    fun `streak counts use Android plurals and keep the number placeholder`() {
        assertEquals(
            "workout day",
            context.resources.getQuantityString(R.plurals.widget_streak_days, 1)
        )
        assertEquals(
            "workout days",
            context.resources.getQuantityString(R.plurals.widget_streak_days, 4)
        )
        assertEquals(
            "Best: 1 workout day",
            context.resources.getQuantityString(R.plurals.widget_streak_best, 1, 1)
        )
        assertEquals(
            "Best: 12 workout days",
            context.resources.getQuantityString(R.plurals.widget_streak_best, 12, 12)
        )
    }

    @Test
    fun `profile fallback copy and height placeholder come from resources`() {
        assertEquals("Athlete", context.getString(R.string.widget_profile_name_fallback))
        assertEquals("No profile yet", context.getString(R.string.widget_profile_missing))
        assertEquals("—", context.getString(R.string.widget_value_unavailable))
        assertEquals("180 cm", context.getString(R.string.widget_profile_height_value, 180))
    }

    @Test
    fun `weekday initials are derived from a localized name, not an English constant`() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMANY)
            val germanMonday = WidgetLocaleFormatting.localizedWeekday(Weekday.MONDAY, Locale.GERMANY)
            assertNotEquals("Monday", germanMonday)
            assertEquals("M", WidgetLocaleFormatting.initial(germanMonday))

            val japaneseMonday = WidgetLocaleFormatting.localizedWeekday(Weekday.MONDAY, Locale.JAPAN)
            assertNotEquals("Monday", japaneseMonday)
            assertEquals(
                japaneseMonday.first().toString(),
                WidgetLocaleFormatting.initial(japaneseMonday)
            )
        } finally {
            Locale.setDefault(previous)
        }
    }

    @Test
    fun `widget weekday labels follow the persisted German app language`() = runBlocking {
        val previous = Locale.getDefault()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            Locale.setDefault(Locale.GERMANY)
            context.userDataStore.edit { it.clear() }
            val prefs = UserPreferencesRepository(context)
            // Widget labels follow the persisted app language (37-006), not the process default.
            prefs.setLanguageTag(AppLanguage.GERMAN.tag)
            val now = System.currentTimeMillis()
            val snapshot = WorkoutWidgetDataSource.load(context, db, prefs, now)

            val expected = HomeDashboard.rollingWindow(now).map { dayStart ->
                WidgetLocaleFormatting.localizedWeekday(Weekday.of(dayStart), Locale.GERMANY)
            }
            assertEquals(7, snapshot.weekly.days.size)
            assertEquals(expected, snapshot.weekly.days.map { it.label })
            assertTrue(snapshot.weekly.days.all { it.label.isNotBlank() })
        } finally {
            db.close()
            Locale.setDefault(previous)
        }
    }
}
