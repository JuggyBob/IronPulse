/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * New standalone code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.NewRoutineProposal
import com.example.data.ai.ProposedExercise
import com.example.data.ai.ProposedRoutineDay
import com.example.data.ai.ProposedRoutineExercise
import com.example.data.ai.RoutineModificationService
import com.example.data.db.AppDatabase
import com.example.data.model.Exercise
import com.example.data.model.ExerciseType
import com.example.data.model.RoutineParser
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** AI Coach new-routine proposals are inert until approval and then saved atomically. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NewRoutineProposalTest {

    private lateinit var db: AppDatabase
    private lateinit var service: RoutineModificationService

    private val pushUp = Exercise(
        id = 1,
        name = "Push-up",
        category = "Chest",
        bodyPart = "chest",
        target = "pectorals",
        exerciseType = ExerciseType.PURE_BODYWEIGHT,
        equipment = "Bodyweight",
        instructions = "Keep a straight line."
    )
    private val pullUp = Exercise(
        id = 2,
        name = "Pull-up",
        category = "Back",
        bodyPart = "back",
        target = "lats",
        exerciseType = ExerciseType.PURE_BODYWEIGHT,
        equipment = "Pull-up Bar",
        instructions = "Pull your chest to the bar."
    )

    @Before
    fun setUp() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        db.exerciseDao().insert(pushUp)
        db.exerciseDao().insert(pullUp)
        service = RoutineModificationService(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun newExercise() = ProposedExercise(
        name = "Banded Front Squat",
        category = "Legs",
        bodyPart = "upper legs",
        target = "Quadriceps",
        equipment = "Band",
        exerciseType = ExerciseType.STANDARD_WEIGHT,
        instructions = "Stand on the band. | Squat down under control. | Drive up."
    )

    private fun proposal(includeGenerated: Boolean = true) = NewRoutineProposal(
        routineName = "Coach Strength",
        goal = "Strength",
        summary = "Two full-body days.",
        days = listOf(
            ProposedRoutineDay(
                weekday = 1,
                focus = "Full Body A",
                exercises = listOf(
                    ProposedRoutineExercise(
                        name = "Push-up",
                        exerciseId = 1,
                        category = "Chest",
                        equipment = "Bodyweight",
                        exerciseType = ExerciseType.PURE_BODYWEIGHT,
                        targetSets = 4,
                        targetReps = 10,
                        prescription = "4 sets x 10 reps"
                    )
                )
            ),
            ProposedRoutineDay(
                weekday = 3,
                focus = "Full Body B",
                exercises = listOfNotNull(
                    ProposedRoutineExercise(
                        name = "Pull-up",
                        exerciseId = 2,
                        category = "Back",
                        equipment = "Pull-up Bar",
                        exerciseType = ExerciseType.PURE_BODYWEIGHT,
                        targetSets = 3,
                        targetReps = 8,
                        prescription = "3 sets x 8 reps"
                    ),
                    if (includeGenerated) {
                        ProposedRoutineExercise(
                            name = "Banded Front Squat",
                            category = "Legs",
                            equipment = "Band",
                            exerciseType = ExerciseType.STANDARD_WEIGHT,
                            generatedExercise = newExercise(),
                            targetSets = 3,
                            targetReps = 12,
                            prescription = "3 sets x 12 reps"
                        )
                    } else {
                        null
                    }
                )
            )
        )
    )

    @Test
    fun `approval saves the routine and creates only the approved new exercise`() = runBlocking {
        val result = service.applyNewRoutine(proposal(), accessEnabled = true).getOrThrow()

        assertEquals("Coach Strength", result.routineName)
        assertEquals(2, result.trainingDays)
        assertEquals(3, result.exerciseCount)
        assertEquals(listOf("Banded Front Squat"), result.createdExercises)

        val stored = db.savedRoutineDao().getUserRoutinesOnce()
        assertEquals(2, stored.size)
        val schedules = db.schedulePlanDao().getAllSchedulesOnce()
        assertEquals(1, schedules.size)
        val slots = db.schedulePlanDao().getDaysForScheduleOnce(schedules.single().id)
        assertEquals(7, slots.size)
        val mondayRoutine = slots.first { it.weekday == 1 }.routineId?.let { id ->
            stored.first { it.id == id }
        }
        val wednesdayRoutine = slots.first { it.weekday == 3 }.routineId?.let { id ->
            stored.first { it.id == id }
        }
        assertNotNull(mondayRoutine)
        assertNotNull(wednesdayRoutine)
        assertEquals(
            listOf("Push-up"),
            RoutineParser.parseSingleWorkout(mondayRoutine!!.exercisesJson, db.exerciseDao().getAllExercisesList())
                .map { it.exerciseName }
        )
        assertEquals(
            listOf("Pull-up", "Banded Front Squat"),
            RoutineParser.parseSingleWorkout(wednesdayRoutine!!.exercisesJson, db.exerciseDao().getAllExercisesList())
                .map { it.exerciseName }
        )
        assertNotNull(db.exerciseDao().getExerciseByName("Banded Front Squat"))
    }

    @Test
    fun `a disabled permission writes nothing`() = runBlocking {
        val result = service.applyNewRoutine(proposal(), accessEnabled = false)

        assertTrue(result.isFailure)
        assertTrue(db.savedRoutineDao().getAllRoutinesOnce().isEmpty())
        assertNull(db.exerciseDao().getExerciseByName("Banded Front Squat"))
    }

    @Test
    fun `a missing catalog reference rolls back the whole routine`() = runBlocking {
        val broken = proposal(includeGenerated = false).copy(
            days = proposal(includeGenerated = false).days.map { day ->
                day.copy(
                    exercises = day.exercises.map { exercise ->
                        if (exercise.name == "Pull-up") exercise.copy(exerciseId = 999L) else exercise
                    }
                )
            }
        )

        val result = service.applyNewRoutine(broken, accessEnabled = true)

        assertTrue(result.isFailure)
        assertTrue(db.savedRoutineDao().getAllRoutinesOnce().isEmpty())
    }

    @Test
    fun `proposal JSON round-trips and merges duplicate weekdays`() = runBlocking {
        val json = proposal().toJson()
        val days = json.getJSONArray("days")
        // Duplicate the Monday entry with one extra exercise.
        val monday = org.json.JSONObject(days.getJSONObject(0).toString())
        monday.put(
            "exercises",
            org.json.JSONArray().put(
                org.json.JSONObject().put("name", "Extra").put("exerciseId", 2).put("sets", 3).put("reps", 5)
            )
        )
        days.put(monday)

        val parsed = NewRoutineProposal.fromJson(json.toString())
        assertNotNull(parsed)
        assertEquals(2, parsed!!.days.size)
        assertEquals(2, parsed.days.first { it.weekday == 1 }.exercises.size)
        assertEquals(2, parsed.trainingDays)
        assertEquals(4, parsed.exerciseCount)

        val emptyDays = proposal().toJson().put("days", org.json.JSONArray())
        assertNull(NewRoutineProposal.fromJson(emptyDays.toString()))
    }

    @Test
    fun `approved drop sets and target distance survive saving the new routine`() = runBlocking {
        val base = proposal(includeGenerated = false)
        val withDrops = base.copy(
            days = base.days.map { day ->
                if (day.weekday != 1) {
                    day
                } else {
                    day.copy(
                        exercises = day.exercises.map { exercise ->
                            exercise.copy(
                                targetDistanceKm = 5.0,
                                dropSets = listOf(
                                    com.example.data.model.RoutineDropSet(
                                        mainSetIndex = 1,
                                        dropIndex = 1,
                                        targetReps = 5,
                                        targetDistanceKm = 2.0,
                                        targetWeight = 20.0
                                    )
                                )
                            )
                        }
                    )
                }
            }
        )

        service.applyNewRoutine(withDrops, accessEnabled = true).getOrThrow()

        val schedules = db.schedulePlanDao().getAllSchedulesOnce()
        val slots = db.schedulePlanDao().getDaysForScheduleOnce(schedules.single().id)
        val stored = db.savedRoutineDao().getUserRoutinesOnce()
        val mondayRoutine = slots.first { it.weekday == 1 }.routineId?.let { id ->
            stored.first { it.id == id }
        }
        assertNotNull(mondayRoutine)
        val items = RoutineParser.parseSingleWorkout(
            mondayRoutine!!.exercisesJson,
            db.exerciseDao().getAllExercisesList()
        )
        val pushUp = items.single { it.exerciseName == "Push-up" }
        assertEquals(5.0, pushUp.targetDistanceKm, 0.001)
        assertEquals(1, pushUp.dropSets.size)
        assertEquals(5, pushUp.dropSets.single().targetReps)
        assertEquals(20.0, pushUp.dropSets.single().targetWeight, 0.001)
        assertEquals(2.0, pushUp.dropSets.single().targetDistanceKm, 0.001)
    }

    @Test
    fun `proposal numeric fields are clamped to finite bounds`() {
        val parsed = ProposedRoutineExercise.fromJson(
            org.json.JSONObject(
                """{"name":"Push-up","exerciseId":1,"sets":3,"reps":10,"weightKg":99999,"addedWeightKg":1e308,"distanceKm":99999,"dropSets":[{"mainSet":1,"drop":1,"reps":5,"weightKg":1e308,"distanceKm":-2,"addedWeightKg":99999}]}"""
            )
        )!!
        assertEquals(1000.0, parsed.targetWeightKg, 0.001)
        assertEquals(1000.0, parsed.targetAddedWeightKg, 0.001)
        assertEquals(1000.0, parsed.targetDistanceKm, 0.001)
        val drop = parsed.dropSets.single()
        assertEquals(1000.0, drop.targetWeight, 0.001)
        assertEquals(0.0, drop.targetDistanceKm, 0.001)
        assertEquals(1000.0, drop.targetAddedWeightKg, 0.001)
    }

    @Test
    fun `a distance-only proposal does not invent reps`() {
        val distanceOnly = ProposedRoutineExercise.fromJson(
            org.json.JSONObject(
                """{"name":"Sprint","exerciseId":1,"sets":3,"reps":0,"distanceKm":5}"""
            )
        )!!
        assertEquals(0, distanceOnly.targetReps)
        assertEquals("3 sets x 5 km", distanceOnly.prescription)

        val noWork = ProposedRoutineExercise.fromJson(
            org.json.JSONObject("""{"name":"Push-up","exerciseId":1,"reps":0}""")
        )!!
        assertEquals(8, noWork.targetReps)
    }

    @Test
    fun `an unknown proposal exercise type falls back to bodyweight`() {
        val parsed = ProposedRoutineExercise.fromJson(
            org.json.JSONObject(
                """{"name":"Push-up","exerciseId":1,"exerciseType":"banana"}"""
            )
        )!!
        assertEquals(ExerciseType.PURE_BODYWEIGHT, parsed.exerciseType)
    }
    @Test
    fun `a proposal with a generated exercise round-trips its metadata`() {
        val parsed = NewRoutineProposal.fromJson(proposal().toJson().toString())!!
        val generated = parsed.days.flatMap { it.exercises }
            .first { it.name == "Banded Front Squat" }
            .generatedExercise
        assertNotNull(generated)
        assertEquals("Band", generated!!.equipment)
        assertFalse(generated.instructions.isBlank())
    }
}
