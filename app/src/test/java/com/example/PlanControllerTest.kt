/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.model.ActivityHeatmap
import com.example.data.model.Exercise
import com.example.data.model.ExerciseType
import com.example.data.model.LocalDateKey
import com.example.data.model.RoutineExerciseItem
import com.example.data.model.RoutineParser
import com.example.data.model.SavedRoutine
import com.example.data.model.ScheduleDaySlot
import com.example.data.model.SchedulePlan
import com.example.data.model.ScheduledWorkoutDay
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.preferences.userDataStore
import com.example.data.repository.FitnessRepository
import com.example.data.repository.PlanRepository
import com.example.ui.viewmodel.PlanController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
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
 * 05-013 + 05-008 + 08-001: schedule materialization is suppressed while a backup import
 * applies (and resumes afterwards), and deleting a routine clears its future materialized
 * rows while preserving past planned history.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PlanControllerTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repository: FitnessRepository
    private lateinit var planRepository: PlanRepository
    private lateinit var preferences: UserPreferencesRepository
    private lateinit var scope: CoroutineScope

    @Before
    fun setUp() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        context.userDataStore.edit { it.clear() }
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
        planRepository = PlanRepository(db)
        preferences = UserPreferencesRepository(context)
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }

    @After
    fun tearDown() {
        scope.cancel()
        db.close()
    }

    @Test
    fun `materialization waits out an import then resumes`() = runBlocking {
        val exerciseId = db.exerciseDao().insert(
            Exercise(
                name = "Plan Press",
                category = "Chest",
                exerciseType = ExerciseType.STANDARD_WEIGHT,
                equipment = "Barbell"
            )
        )
        val exercise = db.exerciseDao().getExerciseById(exerciseId)!!
        val routineId = planRepository.saveRoutine(
            SavedRoutine(
                name = "Plan Routine",
                description = "",
                exercisesJson = RoutineParser.serializeExercises(
                    listOf(
                        RoutineExerciseItem(
                            exerciseId = exerciseId,
                            exerciseName = exercise.name,
                            exerciseType = exercise.exerciseType,
                            targetSets = 1,
                            targetReps = 10,
                            weekday = 1,
                            dayTitle = "Day 1"
                        )
                    )
                )
            )
        )
        val scheduleId = db.schedulePlanDao().insertSchedule(SchedulePlan(name = "Plan Schedule"))
        db.schedulePlanDao().insertDays(
            (1..7).map { weekday ->
                ScheduleDaySlot(
                    scheduleId = scheduleId,
                    weekday = weekday,
                    routineId = if (weekday == 1) routineId else null
                )
            }
        )
        preferences.setActiveScheduleId(scheduleId)

        var importApplying = true
        val controller = PlanController(
            repository = repository,
            planRepository = planRepository,
            preferences = preferences,
            allExercises = MutableStateFlow(listOf(exercise)),
            weekStartsOnMonday = flowOf(true),
            scope = scope,
            onPlanChanged = {},
            isImportApplying = { importApplying }
        )

        delay(700)
        assertTrue(
            "materialization must not write while an import applies",
            db.scheduleDao().getAllScheduleDaysOnce().isEmpty()
        )

        importApplying = false
        db.schedulePlanDao().updateSchedule(SchedulePlan(id = scheduleId, name = "Plan Schedule Renamed"))

        withTimeout(10_000) {
            var days = db.scheduleDao().getAllScheduleDaysOnce()
            while (days.isEmpty()) {
                delay(25)
                days = db.scheduleDao().getAllScheduleDaysOnce()
            }
        }
        assertTrue(controller.activeSchedule.value?.id == scheduleId)
    }

    @Test
    fun `deleting a routine clears future materialized days but keeps past history`() = runBlocking {
        val routineId = planRepository.saveRoutine(
            SavedRoutine(name = "Doomed Routine", description = "", exercisesJson = "")
        )
        val scheduleId = db.schedulePlanDao().insertSchedule(SchedulePlan(name = "Owner Schedule"))
        val today = ActivityHeatmap.startOfDay(System.currentTimeMillis())
        val past = ScheduledWorkoutDay(
            dateStart = today - 86_400_000L,
            dateKey = LocalDateKey.keyOf(today - 86_400_000L),
            routineId = scheduleId,
            weekday = 1,
            dayTitle = "Past",
            exerciseCount = 1,
            capturedAt = today - 86_400_000L
        )
        val future = past.copy(
            dateStart = today + 86_400_000L,
            dateKey = LocalDateKey.keyOf(today + 86_400_000L),
            dayTitle = "Future"
        )
        db.scheduleDao().insertScheduleDays(listOf(past, future))
        db.schedulePlanDao().insertDays(
            listOf(ScheduleDaySlot(scheduleId = scheduleId, weekday = 1, routineId = routineId))
        )

        planRepository.deleteRoutine(routineId)

        val remaining = db.scheduleDao().getAllScheduleDaysOnce()
        assertEquals(1, remaining.size)
        assertEquals("Past", remaining.single().dayTitle)
    }
}
