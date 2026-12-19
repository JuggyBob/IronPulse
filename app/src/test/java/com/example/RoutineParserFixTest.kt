package com.example

import com.example.data.model.Exercise
import com.example.data.model.ExerciseField
import com.example.data.model.ExerciseType
import com.example.data.model.RoutineExerciseItem
import com.example.data.model.RoutineParser
import com.example.data.model.WeightUnit
import com.example.data.model.sanitizedFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Pins the riskiest RoutineParser behaviours fixed in F2 (09-015): timed/distance
 * targets, non-finite clamps, lb drop-set conversion, sanitizedFor preservation,
 * malformed-JSON handling, superset normalization and stored-id resolution.
 * Every assertion drives a production entry point; nothing is re-implemented here.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoutineParserFixTest {

    private val bench = Exercise(
        id = 1L, name = "Barbell Bench Press", category = "Chest",
        exerciseType = ExerciseType.STANDARD_WEIGHT, equipment = "Barbell"
    )
    private val row = Exercise(
        id = 3L, name = "Barbell Row", category = "Back",
        exerciseType = ExerciseType.STANDARD_WEIGHT, equipment = "Barbell"
    )
    private val plank = Exercise(
        id = 2L, name = "Front Plank with Twist", category = "Core",
        exerciseType = ExerciseType.PURE_BODYWEIGHT, equipment = "Bodyweight",
        supportedFields = "holdSeconds"
    )
    private val treadmill = Exercise(
        id = 4L, name = "Treadmill Run", category = "Cardio",
        exerciseType = ExerciseType.CARDIO, equipment = "Treadmill",
        supportedFields = "timeSeconds,distanceKm"
    )
    private val catalog = listOf(bench, row, plank, treadmill)

    private fun parseJsonItems(body: String): List<RoutineExerciseItem> =
        RoutineParser.parseExercises("[" + body + "]", catalog)

    @Test
    fun timedJsonReadsHoldNotReps() {
        val items = parseJsonItems(
            """{"name":"Front Plank with Twist","sets":3,"holdSeconds":60}"""
        )
        assertEquals(1, items.size)
        val item = items.single()
        assertEquals(60, item.targetHoldSeconds)
        // No reps key on hold work means no rep target, not the old default of 8.
        assertEquals(0, item.targetReps)
        assertTrue(item.prescription.contains("60s"))
    }

    @Test
    fun timedTextReadsHoldNotReps() {
        val items = RoutineParser.parseExercises(
            "EXERCISE: Front Plank with Twist | 3 sets x 60s", catalog
        )
        val item = items.singleOrNull { it.exerciseName == "Front Plank with Twist" }
        assertTrue("timed text must parse the plank", item != null)
        assertEquals(60, item!!.targetHoldSeconds)
    }

    @Test
    fun distanceJsonKeepsDistanceAndZeroReps() {
        val items = parseJsonItems(
            """{"name":"Treadmill Run","sets":2,"distanceKm":5.0}"""
        )
        val item = items.single()
        assertEquals(5.0, item.targetDistanceKm, 0.0001)
        assertEquals(0, item.targetReps)
        assertTrue(item.prescription.contains("km"))
    }

    @Test
    fun restFieldIsRestNotHold() {
        val items = parseJsonItems(
            """{"name":"Barbell Bench Press","sets":3,"reps":8,"restSeconds":90}"""
        )
        val item = items.single()
        assertEquals(90, item.restSeconds)
        assertEquals(0, item.targetHoldSeconds)
    }

    @Test
    fun oversizedAndNegativeLoadsAreClampedOnLoad() {
        val huge = parseJsonItems(
            """{"name":"Barbell Bench Press","sets":3,"reps":8,"weight":1000000.0}"""
        ).single()
        assertEquals(1000.0, huge.targetWeight, 0.0001)

        val negative = parseJsonItems(
            """{"name":"Barbell Bench Press","sets":3,"reps":8,"weight":-25.0}"""
        ).single()
        assertEquals(0.0, negative.targetWeight, 0.0001)
    }

    @Test
    fun nonFiniteLoadSerializesToBoundedFiniteValue() {
        // A NaN/Infinity weight must never be written back into stored JSON,
        // where every later load would carry it again (09-001).
        val corrupt = RoutineExerciseItem(
            exerciseId = 1L, exerciseName = "Barbell Bench Press",
            exerciseType = ExerciseType.STANDARD_WEIGHT, category = "Chest",
            equipment = "Barbell", targetSets = 3, targetReps = 8,
            targetWeight = Double.NaN, prescription = "3 sets x 8 reps"
        )
        val infinite = corrupt.copy(targetWeight = Double.POSITIVE_INFINITY)
        for (bad in listOf(corrupt, infinite)) {
            val roundTripped = RoutineParser.parseExercises(
                RoutineParser.serializeExercises(listOf(bad)), catalog
            ).single()
            assertTrue(roundTripped.targetWeight.isFinite())
            assertEquals(0.0, roundTripped.targetWeight, 0.0001)
        }
    }

    @Test
    fun poundLoadInPrescriptionConvertsToKilograms() {
        val items = parseJsonItems(
            """{"name":"Barbell Bench Press","sets":3,"reps":8,"prescription":"3 sets x 8 reps @ 225 lb"}"""
        )
        val item = items.single()
        val expectedKg = 225.0 / WeightUnit.POUNDS_PER_KILOGRAM
        assertEquals(expectedKg, item.targetWeight, 0.01)
    }

    @Test
    fun standaloneDropLineConvertsPoundsToKilograms() {
        val text = "EXERCISE: Barbell Bench Press | 3 sets x 8 reps @ 80kg\n" +
            "Drop set: 50 lb x 12"
        val items = RoutineParser.parseExercises(text, catalog)
        val item = items.singleOrNull { it.exerciseName == "Barbell Bench Press" }
        assertTrue("bench press must parse", item != null)
        assertEquals(1, item!!.dropSets.size)
        val expectedKg = 50.0 / WeightUnit.POUNDS_PER_KILOGRAM
        assertEquals(expectedKg, item.dropSets.single().targetWeight, 0.01)
        assertEquals(12, item.dropSets.single().targetReps)
    }

    @Test
    fun sanitizedForPreservesRepRangeAndHandWrittenPrescription() {
        val range = RoutineExerciseItem(
            exerciseId = 1L, exerciseName = "Barbell Bench Press",
            exerciseType = ExerciseType.STANDARD_WEIGHT,
            targetSets = 3, targetReps = 8, targetWeight = 80.0,
            prescription = "3 sets x 8-12 reps"
        )
        val kept = range.sanitizedFor(listOf(ExerciseField.REPS, ExerciseField.WEIGHT))
        assertEquals("3 sets x 8-12 reps", kept.prescription)
        assertEquals(8, kept.targetReps)

        val handwritten = range.copy(prescription = "Pause 2s at the chest, then drive")
        val keptHandwritten = handwritten.sanitizedFor(
            listOf(ExerciseField.REPS, ExerciseField.WEIGHT)
        )
        assertEquals("Pause 2s at the chest, then drive", keptHandwritten.prescription)
    }

    @Test
    fun sanitizedForClearsUnsupportedRepsAndRebuildsPrescription() {
        val item = RoutineExerciseItem(
            exerciseId = 2L, exerciseName = "Front Plank with Twist",
            exerciseType = ExerciseType.PURE_BODYWEIGHT,
            targetSets = 3, targetReps = 8, targetHoldSeconds = 60,
            prescription = "3 sets x 8 reps / 60s"
        )
        val sanitized = item.sanitizedFor(listOf(ExerciseField.HOLD_SECONDS))
        assertEquals(0, sanitized.targetReps)
        assertEquals(60, sanitized.targetHoldSeconds)
        assertFalse(sanitized.prescription.contains("8 reps"))
        assertTrue(sanitized.prescription.contains("60s"))
    }

    @Test
    fun malformedJsonYieldsNoExercisesInsteadOfGarbage() {
        assertTrue(RoutineParser.parseExercises("{not json bench 3x8", catalog).isEmpty())
        assertTrue(
            RoutineParser.parseExercises("""[{"name":"Barbell Bench Press","sets":3,""", catalog).isEmpty()
        )
        assertTrue(RoutineParser.parseWeek("{broken", catalog).isEmpty())
    }

    @Test
    fun parseSingleWorkoutKeepsValidSupersetPair() {
        val json = """[{"name":"Barbell Bench Press","sets":3,"reps":8,"supersetGroupId":"g1"},""" +
            """{"name":"Barbell Row","sets":3,"reps":8,"supersetGroupId":"g1"}]"""
        val items = RoutineParser.parseSingleWorkout(json, catalog)
        assertEquals(2, items.size)
        assertEquals("g1", items[0].supersetGroupId)
        assertEquals("g1", items[1].supersetGroupId)
    }

    @Test
    fun parseSingleWorkoutClearsOversizedSupersetGroup() {
        val json = """[{"name":"Barbell Bench Press","sets":3,"reps":8,"supersetGroupId":"g1"},""" +
            """{"name":"Barbell Row","sets":3,"reps":8,"supersetGroupId":"g1"},""" +
            """{"name":"Treadmill Run","sets":2,"distanceKm":5.0,"supersetGroupId":"g1"}]"""
        val items = RoutineParser.parseSingleWorkout(json, catalog)
        assertEquals(3, items.size)
        assertTrue(items.all { it.supersetGroupId.isNullOrBlank() })
    }

    @Test
    fun storedIdWinsOverFuzzyNameMatch() {
        // The stored exerciseId is the identity; the name is only a label.
        // A payload carrying bench's name with row's id must resolve to row.
        val items = parseJsonItems(
            """{"id":3,"name":"Barbell Bench Press","sets":3,"reps":8}"""
        )
        assertEquals(1, items.size)
        assertEquals(3L, items.single().exerciseId)
    }

    @Test
    fun roundTripPreservesHoldAndDistanceTargets() {
        val timed = RoutineExerciseItem(
            exerciseId = 2L, exerciseName = "Front Plank with Twist",
            exerciseType = ExerciseType.PURE_BODYWEIGHT, targetSets = 3,
            targetReps = 0, targetHoldSeconds = 45, prescription = "3 sets x 45s"
        )
        val distance = RoutineExerciseItem(
            exerciseId = 4L, exerciseName = "Treadmill Run",
            exerciseType = ExerciseType.CARDIO, targetSets = 2,
            targetReps = 0, targetDistanceKm = 5.0, prescription = "2 sets x 5 km"
        )
        val parsed = RoutineParser.parseExercises(
            RoutineParser.serializeExercises(listOf(timed, distance)), catalog
        )
        assertEquals(45, parsed[0].targetHoldSeconds)
        assertEquals(5.0, parsed[1].targetDistanceKm, 0.0001)
    }
}
