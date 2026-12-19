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
import com.example.ui.viewmodel.HomeDashboardController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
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

/** 05-013: Home dashboard projections over seeded history. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HomeDashboardControllerTest {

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
    fun dashboardProjectionsReflectSeededHistory() = runBlocking {
        val exerciseId = db.exerciseDao().insert(
            Exercise(
                name = "Dash Press",
                category = "Chest",
                exerciseType = ExerciseType.STANDARD_WEIGHT,
                equipment = "Barbell"
            )
        )
        suspend fun session(title: String, start: Long) = repository.insertSessionWithSets(
            WorkoutSession(title = title, startTime = start, endTime = start + 3_600_000L),
            (1..6).map { setNumber ->
                LoggedSet(
                    sessionId = 0L,
                    exerciseId = exerciseId,
                    exerciseName = "Dash Press",
                    exerciseType = ExerciseType.STANDARD_WEIGHT,
                    setNumber = setNumber,
                    weight = 40.0,
                    reps = 10,
                    timestamp = start + setNumber * 60_000L,
                    isCompleted = true
                )
            }
        )
        val now = System.currentTimeMillis()
        session("Dash Older", now - 86_400_000L)
        session("Dash Latest", now)

        val controller = HomeDashboardController(
            repository = repository,
            scope = scope,
            userProfile = MutableStateFlow(UserProfile(currentWeightKg = 80.0)),
            weekStartFlow = MutableStateFlow(true)
        )

        assertEquals(
            2,
            withTimeout(10_000) { controller.lifetimeTrainingDays.first { it == 2 } }
        )
        val recent = withTimeout(10_000) {
            controller.recentWorkout.first { it != null }
        }
        assertEquals("Dash Latest", recent!!.session.title)
        assertTrue(
            withTimeout(10_000) { controller.historyReady.first { it } }
        )
        assertEquals(
            2,
            withTimeout(10_000) { controller.workoutHistory.first { it.size == 2 } }.size
        )
    }
}
