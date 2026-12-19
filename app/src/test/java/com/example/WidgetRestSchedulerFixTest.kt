package com.example

import android.app.AlarmManager
import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.model.ActivityHeatmap
import com.example.data.model.ExerciseType
import com.example.data.model.LocalDateKey
import com.example.data.model.LoggedSet
import com.example.data.model.ScheduledWorkoutDay
import com.example.data.model.UserProfile
import com.example.data.model.WorkoutSession
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.preferences.userDataStore
import com.example.util.RestTimerScheduler
import com.example.widget.WidgetMidnightScheduler
import com.example.widget.WorkoutWidgetDataSource
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

/**
 * F5 additions for 37-008/37-012: widget data loading under a fully pinned
 * clock (no wall-clock today anywhere), the midnight refresh alarm, and the
 * rest-timer scheduler's persisted pending state plus alarm registration.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WidgetRestSchedulerFixTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var preferences: UserPreferencesRepository
    private lateinit var originalZone: TimeZone

    @Before
    fun setUp() = runBlocking {
        originalZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))
        context = ApplicationProvider.getApplicationContext()
        context.userDataStore.edit { it.clear() }
        context.getSharedPreferences("rest_timer_pending", Context.MODE_PRIVATE)
            .edit().clear().commit()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries().build()
        preferences = UserPreferencesRepository(context)
    }

    @After
    fun tearDown() = runBlocking {
        context.userDataStore.edit { it.clear() }
        db.close()
        TimeZone.setDefault(originalZone)
    }

    private fun fixedNow(): Long = Calendar.getInstance().apply {
        set(Calendar.YEAR, 2026)
        set(Calendar.MONTH, Calendar.JUNE)
        set(Calendar.DAY_OF_MONTH, 15)
        set(Calendar.HOUR_OF_DAY, 12)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    @Test
    fun widgetSnapshotIsDeterministicUnderPinnedNow() = runBlocking {
        val now = fixedNow()
        val todayStart = ActivityHeatmap.startOfDay(now)
        val todayKey = LocalDateKey.keyOf(now)

        preferences.saveUserProfile(
            UserProfile(
                name = "Pinned Athlete", heightCm = 180.0,
                currentWeightKg = 81.0, preferredUnit = "kg"
            )
        )
        db.scheduleDao().insertScheduleDays(
            listOf(
                ScheduledWorkoutDay(
                    dateStart = todayStart, dateKey = todayKey, routineId = 40L,
                    weekday = LocalDateKey.isoDayOfWeek(todayKey),
                    dayTitle = "Chest Day", exerciseCount = 2
                )
            )
        )
        val sessionId = db.workoutDao().insertSession(
            WorkoutSession(
                title = "Chest Day", startTime = now - 30L * 60L * 1000L,
                endTime = now, routineId = 40L,
                routineWeekday = LocalDateKey.isoDayOfWeek(todayKey),
                plannedDate = todayStart, plannedDateKey = todayKey
            )
        )
        db.workoutDao().insertSets(
            listOf(
                LoggedSet(
                    sessionId = sessionId, exerciseId = 1,
                    exerciseName = "Push-up",
                    exerciseType = ExerciseType.PURE_BODYWEIGHT,
                    setNumber = 1, reps = 12, isCompleted = true,
                    timestamp = now
                )
            )
        )

        val snapshot = WorkoutWidgetDataSource.load(context, db, preferences, now)

        assertTrue(snapshot.streak.current >= 1)
        assertEquals(7, snapshot.weekly.days.size)
        assertTrue(snapshot.weekly.days.last().isToday)
        assertTrue(snapshot.weekly.days.last().completed)
        assertTrue(snapshot.weekly.workoutDay)
        assertEquals("Chest Day", snapshot.weekly.workoutName)
        assertEquals("Pinned Athlete", snapshot.profile.name)
        assertEquals("81 kg", snapshot.profile.weight)
    }

    @Test
    fun widgetWeeklyWindowIgnoresSessionsOutsideTheRollingWeek() = runBlocking {
        val now = fixedNow()
        // A completed session a year ago must not light up the current week.
        val ancient = Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.YEAR, -1)
        }.timeInMillis
        val ancientId = db.workoutDao().insertSession(
            WorkoutSession(title = "Old", startTime = ancient, endTime = ancient + 600_000L)
        )
        db.workoutDao().insertSets(
            listOf(
                LoggedSet(
                    sessionId = ancientId, exerciseId = 1, exerciseName = "Push-up",
                    exerciseType = ExerciseType.PURE_BODYWEIGHT, setNumber = 1,
                    reps = 12, isCompleted = true, timestamp = ancient
                )
            )
        )
        val snapshot = WorkoutWidgetDataSource.load(context, db, preferences, now)
        assertEquals(7, snapshot.weekly.days.size)
        assertTrue(snapshot.weekly.days.none { it.completed })
        assertTrue(snapshot.weekly.days.last().isToday)
    }

    @Test
    fun midnightSchedulerRegistersNextDayAlarm() {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadow = shadowOf(alarmManager)
        val before = shadow.scheduledAlarms.size

        WidgetMidnightScheduler.schedule(context)

        assertTrue(
            "midnight refresh alarm must be registered",
            shadow.scheduledAlarms.size > before
        )
        val alarm = shadow.scheduledAlarms.last()
        val trigger = Calendar.getInstance().apply { timeInMillis = alarm.triggerAtMs }
        assertEquals(0, trigger.get(Calendar.HOUR_OF_DAY))
        assertEquals(1, trigger.get(Calendar.MINUTE))
        assertTrue(trigger.timeInMillis > System.currentTimeMillis())
    }

    @Test
    fun restTimerSchedulerPersistsPendingTimerAndCancelClearsIt() {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadow = shadowOf(alarmManager)
        val endTime = fixedNow() + 90_000L

        RestTimerScheduler.scheduleRestTimer(context, 90, "Between sets", endTime)

        assertEquals(endTime to "Between sets", RestTimerScheduler.pendingTimer(context))
        assertTrue("rest alarm must be registered", shadow.scheduledAlarms.isNotEmpty())

        RestTimerScheduler.cancelRestTimer(context)

        assertNull(RestTimerScheduler.pendingTimer(context))
        assertTrue(
            "rest alarm must be cancelled",
            shadow.scheduledAlarms.isEmpty()
        )
    }
}
