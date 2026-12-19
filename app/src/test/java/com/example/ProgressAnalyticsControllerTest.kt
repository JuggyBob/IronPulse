/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.model.Exercise
import com.example.data.model.ExerciseType
import com.example.data.model.LoggedSet
import com.example.data.model.UserProfile
import com.example.data.model.WorkoutSession
import com.example.data.repository.FitnessRepository
import com.example.ui.viewmodel.ProgressAnalyticsController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 05-013/05-011: Progress history subscriptions must not run (and retain a full exercise
 * history) until the screen calls setProgressVisible(true); once visible, auto-selection
 * and history loading kick in.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProgressAnalyticsControllerTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: FitnessRepository
    private lateinit var scope: CoroutineScope

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = FitnessRepository(
            exerciseDao = db.exerciseDao(),
            workoutDao = db.workoutDao(),
            userProfileDao = db.userProfileDao(),
            savedRoutineDao = db.savedRoutineDao(),
            scheduleDao = db.scheduleDao(),
            bodyWeightDao = db.bodyWeightDao(),
            chatDao = db.chatDao(),
            geminiSummaryDao = db.geminiSummaryDao()
        )
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }

    @After
    fun tearDown() {
        scope.cancel()
        db.close()
    }

    @Test
    fun `history stays unloaded until progress becomes visible, then auto-selects`() = runBlocking {
        val exerciseId = db.exerciseDao().insert(
            Exercise(
                name = "Progress Press",
                category = "Chest",
                exerciseType = ExerciseType.STANDARD_WEIGHT,
                equipment = "Barbell"
            )
        )
        val sessionId = repository.insertSessionWithSets(
            WorkoutSession(title = "Progress Day", startTime = 1_700_000_000_000L, endTime = 1_700_000_060_000L),
            listOf(
                LoggedSet(
                    sessionId = 0L,
                    exerciseId = exerciseId,
                    exerciseName = "Progress Press",
                    exerciseType = ExerciseType.STANDARD_WEIGHT,
                    setNumber = 1,
                    weight = 60.0,
                    reps = 8,
                    timestamp = 1_700_000_010_000L,
                    isCompleted = true
                ),
                LoggedSet(
                    sessionId = 0L,
                    exerciseId = exerciseId,
                    exerciseName = "Progress Press",
                    exerciseType = ExerciseType.STANDARD_WEIGHT,
                    setNumber = 2,
                    weight = 60.0,
                    reps = 6,
                    timestamp = 1_700_000_020_000L,
                    isCompleted = true
                )
            )
        )
        assertTrue(sessionId > 0L)

        val controller = ProgressAnalyticsController(
            repository = repository,
            userProfile = MutableStateFlow(UserProfile(currentWeightKg = 80.0)),
            scope = scope
        )

        delay(500)
        assertTrue(
            "distinct exercises must stay unloaded while Progress is hidden",
            controller.distinctLoggedExercises.value.isEmpty()
        )
        assertEquals("", controller.selectedExerciseForProgress.value)
        assertTrue(controller.exerciseHistorySets.value.isEmpty())

        controller.setProgressVisible(true)

        val distinct = withTimeout(10_000) {
            controller.distinctLoggedExercises.first { it.contains("Progress Press") }
        }
        assertTrue(distinct.contains("Progress Press"))
        withTimeout(10_000) {
            controller.selectedExerciseForProgress.first { it == "Progress Press" }
        }
        val sets = withTimeout(10_000) {
            controller.exerciseHistorySets.first { it.size == 2 }
        }
        assertEquals(2, sets.size)

        controller.setProgressVisible(false)
    }
}
