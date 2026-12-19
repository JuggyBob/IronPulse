/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example

import android.content.Context
import android.os.Looper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.model.Exercise
import com.example.data.model.ExerciseType
import com.example.data.model.RoutineExerciseItem
import com.example.data.model.RoutineParser
import com.example.data.model.SavedRoutine
import com.example.data.repository.FitnessRepository
import com.example.ui.viewmodel.RoutineWorkoutSessionController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoutineWorkoutSessionControllerTest {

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
    fun `routine workout resolves prescriptions and persists completed sets`() = runBlocking {
        val exercise = Exercise(
            id = 1L,
            name = "Barbell Squat",
            category = "Legs",
            exerciseType = ExerciseType.STANDARD_WEIGHT,
            equipment = "Barbell"
        )
        val routine = SavedRoutine(
            id = 42L,
            name = "Test Routine",
            description = "",
            exercisesJson = RoutineParser.serializeExercises(
                listOf(
                    RoutineExerciseItem(
                        exerciseId = 1L,
                        exerciseName = "Barbell Squat",
                        exerciseType = ExerciseType.STANDARD_WEIGHT,
                        targetSets = 2,
                        targetReps = 10,
                        targetWeight = 50.0,
                        weekday = 0,
                        dayTitle = ""
                    )
                )
            )
        )
        var quickCleared = false
        var draftCleared = false
        var widgetsChanged = false
        val controller = RoutineWorkoutSessionController(
            repository = repository,
            scope = scope,
            allExercises = { listOf(exercise) },
            weekStartsOnMonday = { true },
            currentBodyWeightKg = { 80.0 },
            resolveBodyWeightKg = { 80.0 },
            defaultRestForExercise = { 0 },
            stopRestTimer = {},
            clearQuickWorkout = { quickCleared = true },
            clearWorkoutDraft = { draftCleared = true },
            refreshWidgets = { widgetsChanged = true },
            onSessionSaved = {}
        )

        controller.start(routine, targetWeekday = 1, scheduleId = 7L, scheduleGoal = "Strength")
        val active = controller.activeRoutineWorkout.value
        assertNotNull(active)
        assertEquals(2, active!!.sets.size)
        assertEquals(10, active.sets.first().reps)
        assertEquals(50.0, active.sets.first().weight, 0.0)
        assertEquals("Test Routine", active.dayTitle)
        assertTrue(active.plannedDateKey > 0L)

        controller.updateSet(0, active.sets.first().copy(isCompleted = true))
        assertEquals(true, controller.activeRoutineWorkout.value!!.sets.first().isCompleted)
        controller.finish("done")
        val saved = withTimeout(5_000) {
            repository.getAllSessionsWithSets().first { sessions -> sessions.any { it.sets.isNotEmpty() } }
        }.single()
        assertEquals("Test Routine", saved.session.title)
        assertEquals(42L, saved.session.routineId)
        assertEquals(1, saved.sets.size)
        assertEquals(80.0, saved.sets.single().bodyWeightKg, 0.0)

        withTimeout(5_000) {
            while (controller.activeRoutineWorkout.value != null) {
                shadowOf(Looper.getMainLooper()).idle()
                kotlinx.coroutines.delay(10)
            }
        }
        assertNull(controller.activeRoutineWorkout.value)
        assertTrue(quickCleared)
        assertTrue(draftCleared)
        assertTrue(widgetsChanged)
    }

    @Test
    fun `routine rest wins over the exercise default and carries to added sets`() = runBlocking {
        val exercise = Exercise(
            id = 2L,
            name = "Romanian Deadlift",
            category = "Legs",
            exerciseType = ExerciseType.STANDARD_WEIGHT,
            equipment = "Barbell"
        )
        val routine = SavedRoutine(
            id = 43L,
            name = "Rest Test",
            description = "",
            exercisesJson = RoutineParser.serializeExercises(
                listOf(
                    RoutineExerciseItem(
                        exerciseId = 2L,
                        exerciseName = "Romanian Deadlift",
                        exerciseType = ExerciseType.STANDARD_WEIGHT,
                        targetSets = 1,
                        targetReps = 8,
                        restSeconds = 75,
                        weekday = 1,
                        dayTitle = "Monday"
                    )
                )
            )
        )
        val controller = RoutineWorkoutSessionController(
            repository = repository,
            scope = scope,
            allExercises = { listOf(exercise) },
            weekStartsOnMonday = { true },
            currentBodyWeightKg = { 80.0 },
            resolveBodyWeightKg = { 80.0 },
            defaultRestForExercise = { 120 },
            stopRestTimer = {},
            clearQuickWorkout = {},
            clearWorkoutDraft = {},
            refreshWidgets = {},
            onSessionSaved = {}
        )

        controller.start(routine, targetWeekday = 1, scheduleId = 0L, scheduleGoal = "")
        val first = controller.activeRoutineWorkout.value!!.sets.single()
        assertEquals(75, first.restSecondsOverride)

        controller.updateSet(0, first.copy(restSecondsOverride = 45))
        controller.addSet(exercise)
        assertEquals(45, controller.activeRoutineWorkout.value!!.sets.last().restSecondsOverride)

        val added = controller.activeRoutineWorkout.value!!.sets.last()
        controller.updateSet(1, added.copy(restSecondsOverride = null))
        controller.addSet(exercise)
        assertEquals(75, controller.activeRoutineWorkout.value!!.sets.last().restSecondsOverride)
    }
    private fun routineControllerFor(exercises: List<Exercise>) = RoutineWorkoutSessionController(
        repository = repository,
        scope = scope,
        allExercises = { exercises },
        weekStartsOnMonday = { true },
        currentBodyWeightKg = { 80.0 },
        resolveBodyWeightKg = { 80.0 },
        defaultRestForExercise = { 0 },
        stopRestTimer = {},
        clearQuickWorkout = {},
        clearWorkoutDraft = {},
        refreshWidgets = {},
        onSessionSaved = {}
    )

    @Test
    fun `duplicate prescription survives a reorder persist in the template`() = runBlocking {
        val pressId = db.exerciseDao().insert(
            Exercise(name = "Duplicate Press", category = "Chest", exerciseType = ExerciseType.STANDARD_WEIGHT, equipment = "Barbell")
        )
        val rowId = db.exerciseDao().insert(
            Exercise(name = "Duplicate Row", category = "Back", exerciseType = ExerciseType.STANDARD_WEIGHT, equipment = "Barbell")
        )
        val press = db.exerciseDao().getExerciseById(pressId)!!
        val row = db.exerciseDao().getExerciseById(rowId)!!
        fun item(exercise: Exercise, reps: Int) = RoutineExerciseItem(
            exerciseId = exercise.id,
            exerciseName = exercise.name,
            exerciseType = exercise.exerciseType,
            targetSets = 1,
            targetReps = reps,
            weekday = 0,
            dayTitle = ""
        )
        val routine = SavedRoutine(
            id = 42L,
            name = "Duplicate Routine",
            description = "",
            exercisesJson = RoutineParser.serializeExercises(
                listOf(item(press, 5), item(press, 9), item(row, 7))
            )
        )
        db.savedRoutineDao().insertRoutine(routine)

        val controller = routineControllerFor(listOf(press, row))
        controller.start(routine, targetWeekday = 1)

        assertEquals("Duplicate Press", controller.droppedDuplicateExercise.value)
        assertEquals(2, controller.activeRoutineWorkout.value!!.exercises.size)

        controller.moveExercise(1, 0)
        withTimeout(5_000) {
            var occurrences = 0
            while (occurrences < 2) {
                val saved = db.savedRoutineDao().getRoutineById(42L)
                occurrences = saved?.exercisesJson?.split("Duplicate Press")?.size?.minus(1) ?: 0
                if (occurrences < 2) kotlinx.coroutines.delay(25)
            }
        }
    }

    @Test
    fun `linked superset member removal and undo keep the template pair intact`() = runBlocking {
        val pressId = db.exerciseDao().insert(
            Exercise(name = "Pair Press", category = "Chest", exerciseType = ExerciseType.STANDARD_WEIGHT, equipment = "Barbell")
        )
        val rowId = db.exerciseDao().insert(
            Exercise(name = "Pair Row", category = "Back", exerciseType = ExerciseType.STANDARD_WEIGHT, equipment = "Barbell")
        )
        val press = db.exerciseDao().getExerciseById(pressId)!!
        val row = db.exerciseDao().getExerciseById(rowId)!!
        fun linkedItem(exercise: Exercise) = RoutineExerciseItem(
            exerciseId = exercise.id,
            exerciseName = exercise.name,
            exerciseType = exercise.exerciseType,
            targetSets = 1,
            targetReps = 8,
            weekday = 0,
            dayTitle = "",
            supersetGroupId = "pair-1"
        )
        val routine = SavedRoutine(
            id = 43L,
            name = "Pair Routine",
            description = "",
            exercisesJson = RoutineParser.serializeExercises(listOf(linkedItem(press), linkedItem(row)))
        )
        db.savedRoutineDao().insertRoutine(routine)

        val controller = routineControllerFor(listOf(press, row))
        controller.start(routine, targetWeekday = 1)
        assertEquals(2, controller.activeRoutineWorkout.value!!.exercises.size)

        val snapshot = controller.removeExercise(pressId)
        assertNotNull(snapshot)
        assertEquals(1, controller.activeRoutineWorkout.value!!.exercises.size)

        // While A is out of the session, a reorder persist must keep B's saved pair group
        // (04-002) and keep A's template prescription, so the pair survives intact.
        val extraId = db.exerciseDao().insert(
            Exercise(name = "Pair Extra", category = "Chest", exerciseType = ExerciseType.STANDARD_WEIGHT, equipment = "Barbell")
        )
        val extra = db.exerciseDao().getExerciseById(extraId)!!
        controller.addExercise(extra)
        controller.moveExercise(1, 0)
        withTimeout(5_000) {
            var preserved = false
            while (!preserved) {
                val saved = db.savedRoutineDao().getRoutineById(43L)
                val parsedNow = saved?.let {
                    RoutineParser.parseSingleWorkout(it.exercisesJson, listOf(press, row, extra))
                }.orEmpty()
                preserved = parsedNow.any { it.exerciseId == pressId } &&
                    parsedNow.firstOrNull { it.exerciseId == rowId }?.supersetGroupId == "pair-1"
                if (!preserved) kotlinx.coroutines.delay(25)
            }
        }

        controller.restoreExercise(snapshot!!)
        assertTrue(controller.activeRoutineWorkout.value!!.exercises.any { it.id == pressId })
    }

    @Test
    fun `finish refreshes benchmarks and a reorder right before finishing persists`() = runBlocking {
        val pressId = db.exerciseDao().insert(
            Exercise(name = "Persist Press", category = "Chest", exerciseType = ExerciseType.STANDARD_WEIGHT, equipment = "Barbell")
        )
        val rowId = db.exerciseDao().insert(
            Exercise(name = "Persist Row", category = "Back", exerciseType = ExerciseType.STANDARD_WEIGHT, equipment = "Barbell")
        )
        val press = db.exerciseDao().getExerciseById(pressId)!!
        val row = db.exerciseDao().getExerciseById(rowId)!!
        fun item(exercise: Exercise) = RoutineExerciseItem(
            exerciseId = exercise.id,
            exerciseName = exercise.name,
            exerciseType = exercise.exerciseType,
            targetSets = 1,
            targetReps = 8,
            weekday = 0,
            dayTitle = ""
        )
        val routine = SavedRoutine(
            id = 44L,
            name = "Persist Routine",
            description = "",
            exercisesJson = RoutineParser.serializeExercises(listOf(item(press), item(row)))
        )
        db.savedRoutineDao().insertRoutine(routine)

        var benchmarksRefreshed = false
        val controller = RoutineWorkoutSessionController(
            repository = repository,
            scope = scope,
            allExercises = { listOf(press, row) },
            weekStartsOnMonday = { true },
            currentBodyWeightKg = { 80.0 },
            resolveBodyWeightKg = { 80.0 },
            defaultRestForExercise = { 0 },
            stopRestTimer = {},
            clearQuickWorkout = {},
            clearWorkoutDraft = {},
            refreshBenchmarks = { benchmarksRefreshed = true },
            refreshWidgets = {},
            onSessionSaved = {}
        )
        controller.start(routine, targetWeekday = 1)
        controller.moveExercise(1, 0)
        val firstSet = controller.activeRoutineWorkout.value!!.sets.first()
        controller.updateSet(0, firstSet.copy(isCompleted = true))
        controller.finish("done")

        withTimeout(5_000) {
            while (controller.activeRoutineWorkout.value != null) {
                shadowOf(Looper.getMainLooper()).idle()
                kotlinx.coroutines.delay(10)
            }
        }
        assertTrue(benchmarksRefreshed)
        val saved = withTimeout(5_000) {
            repository.getAllSessionsWithSets().first { sessions -> sessions.any { it.sets.isNotEmpty() } }
        }.single()
        assertEquals("Persist Routine", saved.session.title)

        withTimeout(5_000) {
            var reordered = false
            while (!reordered) {
                val json = db.savedRoutineDao().getRoutineById(44L)?.exercisesJson.orEmpty()
                val rowIndex = json.indexOf("Persist Row")
                val pressIndex = json.indexOf("Persist Press")
                reordered = rowIndex >= 0 && pressIndex >= 0 && rowIndex < pressIndex
                if (!reordered) kotlinx.coroutines.delay(25)
            }
        }
    }

    @Test
    fun `moving a superset pair onto another pair is refused without splitting either`() = runBlocking {
        val ids = listOf("Pair A", "Pair B", "Pair C", "Pair D").map { name ->
            db.exerciseDao().insert(
                Exercise(name = name, category = "Chest", exerciseType = ExerciseType.STANDARD_WEIGHT, equipment = "Barbell")
            )
        }
        val exercises = ids.map { db.exerciseDao().getExerciseById(it)!! }
        fun linked(exercise: Exercise, group: String) = RoutineExerciseItem(
            exerciseId = exercise.id,
            exerciseName = exercise.name,
            exerciseType = exercise.exerciseType,
            targetSets = 1,
            targetReps = 8,
            weekday = 0,
            dayTitle = "",
            supersetGroupId = group
        )
        val routine = SavedRoutine(
            id = 45L,
            name = "Two Pairs Routine",
            description = "",
            exercisesJson = RoutineParser.serializeExercises(
                listOf(
                    linked(exercises[0], "pair-1"), linked(exercises[1], "pair-1"),
                    linked(exercises[2], "pair-2"), linked(exercises[3], "pair-2")
                )
            )
        )
        db.savedRoutineDao().insertRoutine(routine)
        val controller = routineControllerFor(exercises)
        controller.start(routine, targetWeekday = 1)

        controller.moveExercise(0, 3)

        val active = controller.activeRoutineWorkout.value!!
        assertEquals(listOf("Pair A", "Pair B", "Pair C", "Pair D"), active.exercises.map { it.name })
        assertEquals("pair-1", active.routineItems[0].supersetGroupId)
        assertEquals("pair-2", active.routineItems[2].supersetGroupId)
    }

}
