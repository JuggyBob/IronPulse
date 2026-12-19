package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.model.BodyWeightTimeline
import com.example.data.model.ExerciseType
import com.example.data.model.LoggedSet
import com.example.data.model.UserProfile
import com.example.data.model.WeightConversion
import com.example.data.model.WeightUnit
import com.example.data.model.WorkoutSession
import com.example.data.repository.FitnessRepository
import com.example.ui.viewmodel.ProgressAnalyticsController
import com.example.ui.viewmodel.ProgressMetric
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

/**
 * F4b additions for 30-012: lb MAX_REPS must stay a rep count, the isolated
 * weight filter must survive a kg-to-lb-to-kg round trip, and non-finite
 * weigh-in text must never parse. Drives the production controller and the
 * production timeline/filter helpers against a real in-memory database.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProgressFixTest {

    private fun localMiddayMillis(year: Int, monthZeroBased: Int, day: Int): Long =
        Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    private fun setOn(
        sessionId: Long, number: Int, timestamp: Long,
        weight: Double = 100.0, reps: Int = 8,
        type: String = ExerciseType.STANDARD_WEIGHT,
        addedWeight: Double = 0.0, bodyWeightKg: Double = 0.0
    ) = LoggedSet(
        sessionId = sessionId, exerciseId = 1L,
        exerciseName = "Barbell Bench Press", exerciseType = type,
        setNumber = number, weight = weight, addedWeight = addedWeight,
        reps = reps, timestamp = timestamp, bodyWeightKg = bodyWeightKg
    )

    @Test
    fun maxRepsChartValueIsNeverPoundConverted() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val previousZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries().build()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val repository = FitnessRepository(
                exerciseDao = db.exerciseDao(),
                workoutDao = db.workoutDao(),
                userProfileDao = db.userProfileDao(),
                savedRoutineDao = db.savedRoutineDao(),
                scheduleDao = db.scheduleDao(),
                bodyWeightDao = db.bodyWeightDao(),
                chatDao = db.chatDao(),
                geminiSummaryDao = db.geminiSummaryDao()
            )
            val day = localMiddayMillis(2026, Calendar.JUNE, 15)
            val sessionId = db.workoutDao().insertSession(
                WorkoutSession(title = "Bench day", startTime = day, endTime = day + 3_600_000L)
            )
            db.workoutDao().insertSets(
                listOf(setOn(sessionId, 1, day, reps = 8), setOn(sessionId, 2, day, reps = 12))
            )

            // An lb athlete: the rep count must come back as 12, not 12 lb-converted.
            val profile = MutableStateFlow(
                UserProfile(
                    name = "Lb Athlete", currentWeightKg = 80.0,
                    preferredUnit = WeightUnit.LB.suffix
                )
            )
            val controller = ProgressAnalyticsController(repository, profile, scope)
            controller.selectedExerciseForProgress.value = "Barbell Bench Press"
            controller.selectedMetric.value = ProgressMetric.MAX_REPS

            val points = withTimeout(15_000L) {
                controller.progressChartPoints.first { it.isNotEmpty() }
            }
            assertEquals(1, points.size)
            assertEquals(12.0, points.single().value.toDouble(), 0.0001)

            // The isolated-weight filter survives the display round trip: the tag
            // an lb user taps is stored in kg after a lossy conversion cycle.
            val roundTrippedTag = WeightConversion.toKg(
                WeightConversion.fromKg(100.0, WeightUnit.LB), WeightUnit.LB
            )
            controller.selectedAddedWeightFilter.value = roundTrippedTag
            val filtered = withTimeout(15_000L) {
                controller.progressChartPoints.first { it.isNotEmpty() && it.single().value > 0.0 }
            }
            assertEquals(12.0, filtered.single().value.toDouble(), 0.0001)

            // Estimated 1RM for the same day stays in the sane band for 100 kg x 12.
            controller.selectedAddedWeightFilter.value = null
            controller.selectedMetric.value = ProgressMetric.ESTIMATED_1RM
            val oneRm = withTimeout(15_000L) {
                controller.progressChartPoints.first { it.isNotEmpty() }
            }
            val value = oneRm.single().value.toDouble()
            assertTrue("1RM estimate out of band: " + value, value in 120.0..160.0)
        } finally {
            scope.cancel()
            db.close()
            TimeZone.setDefault(previousZone)
        }
    }

    @Test
    fun isolatedWeightMatchingUsesToleranceNotExactEquality() {
        val day = localMiddayMillis(2026, Calendar.JUNE, 15)
        val loaded = setOn(1L, 1, day, weight = 100.0)
        assertTrue(BodyWeightTimeline.matchesIsolatedWeight(loaded, 100.04, null))
        assertFalse(BodyWeightTimeline.matchesIsolatedWeight(loaded, 100.06, null))

        // Bodyweight work matches its snapshot body weight, not today's profile.
        val bodyweight = setOn(
            1L, 1, day, weight = 0.0, type = ExerciseType.PURE_BODYWEIGHT, bodyWeightKg = 75.0
        )
        val snapshot = BodyWeightTimeline.bodyWeightForSet(bodyweight, 90.0)
        assertEquals(75.0, snapshot ?: -1.0, 0.0001)
        assertTrue(BodyWeightTimeline.matchesIsolatedWeight(bodyweight, 75.02, snapshot))

        // A zero-load barbell set is an empty bar, never a bodyweight tag.
        val emptyBar = setOn(1L, 1, day, weight = 0.0, reps = 8)
        assertFalse(BodyWeightTimeline.isBodyweightTagCandidate(emptyBar))
        assertFalse(BodyWeightTimeline.matchesIsolatedWeight(emptyBar, 75.0, 75.0))
    }

    @Test
    fun nonFiniteWeighInTextNeverParses() {
        assertNull(WeightConversion.parseToKg("NaN", WeightUnit.KG))
        assertNull(WeightConversion.parseToKg("Infinity", WeightUnit.KG))
        assertNull(WeightConversion.parseToKg("-Infinity", WeightUnit.LB))
        assertNull(WeightConversion.parseToKg("", WeightUnit.KG))
        assertNull(WeightConversion.parseToKg("not-a-weight", WeightUnit.KG))

        val parsed = WeightConversion.parseToKg("80", WeightUnit.KG)
        assertEquals(80.0, parsed ?: -1.0, 0.0001)
        assertTrue((parsed ?: Double.NaN).isFinite())
    }

    @Test
    fun bodyWeightForSetFallsBackOnlyToProfile() {
        val day = localMiddayMillis(2026, Calendar.JUNE, 15)
        val unstamped = setOn(1L, 1, day, weight = 0.0, type = ExerciseType.PURE_BODYWEIGHT)
        assertEquals(
            82.5,
            BodyWeightTimeline.bodyWeightForSet(unstamped, 82.5) ?: -1.0, 0.0001
        )
        assertNull(BodyWeightTimeline.bodyWeightForSet(unstamped, 0.0))
    }
}
