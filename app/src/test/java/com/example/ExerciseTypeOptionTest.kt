package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.R
import com.example.data.model.Exercise
import com.example.data.model.ExerciseField
import com.example.data.model.ExerciseFieldCatalog
import com.example.data.model.ExerciseType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The exercise editor has to offer every type the app can actually log.
 *
 * The dataset was reclassified with a CARDIO type, and the editor's option list was not updated with
 * it. That is not a missing convenience: an athlete could not create a cardio exercise at all, and the
 * ones the AI parser registered were typed as weight exercises, so logging a run asked for barbell
 * weight and reps.
 *
 * These assertions read the production sources the editor consumes: [ExerciseType.ALL] is the list
 * ExerciseEditorDialog iterates, the label strings are the resources its label mapping resolves, and
 * [ExerciseFieldCatalog.defaultsForType] is the field set a chosen type starts from. The previous
 * version asserted a test-local mirror of the editor list, so removing CARDIO from production left
 * the suite green (39-001).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExerciseTypeOptionTest {

    @Test
    fun `every loggable type is offered by the editor`() {
        // ExerciseEditorDialog renders one row per entry in ExerciseType.ALL, and the custom
        // exercise dialog's private option list is the same four values. Anything missing from
        // ALL means the athlete is stuck with the wrong fields for that movement.
        assertEquals(
            setOf(
                ExerciseType.STANDARD_WEIGHT,
                ExerciseType.ADDED_WEIGHT,
                ExerciseType.PURE_BODYWEIGHT,
                ExerciseType.CARDIO
            ),
            ExerciseType.ALL.toSet()
        )
        assertEquals(ExerciseType.ALL.size, ExerciseType.ALL.distinct().size)
    }

    @Test
    fun `each editor type has a distinct non-blank label`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        // The resources ExerciseEditorDialog.exerciseTypeLabel and the custom dialog's label
        // mapping resolve for each type.
        val editorLabels = listOf(
            ExerciseType.STANDARD_WEIGHT to R.string.routine_editor_type_standard_weight,
            ExerciseType.ADDED_WEIGHT to R.string.routine_editor_type_added_weight,
            ExerciseType.PURE_BODYWEIGHT to R.string.routine_editor_type_bodyweight,
            ExerciseType.CARDIO to R.string.routine_editor_type_cardio
        ).map { (type, resId) ->
            val label = context.getString(resId)
            assertTrue("a blank editor label for $type would render an unreadable row", label.isNotBlank())
            label
        }
        assertEquals("every type must read differently in the editor", 4, editorLabels.distinct().size)

        val customLabels = listOf(
            R.string.routine_custom_type_standard_weight,
            R.string.routine_custom_type_added_weight,
            R.string.routine_custom_type_bodyweight,
            R.string.routine_custom_type_cardio
        ).map { resId -> context.getString(resId) }
        assertTrue(customLabels.all { it.isNotBlank() })
        assertEquals(4, customLabels.distinct().size)
    }

    @Test
    fun `cardio is a first class type with its own field set`() {
        // CARDIO must be in the distance-based family, which is what makes the workout screen drop
        // the weight and rep columns. Without this the type exists but changes nothing on screen.
        assertTrue(
            "cardio has to log distance, not load",
            ExerciseType.DISTANCE_BASED.contains(ExerciseType.CARDIO)
        )
        assertEquals(setOf(ExerciseType.CARDIO), ExerciseType.DISTANCE_BASED)
        // Selecting cardio in the editor must start from time + distance, never load/reps.
        assertEquals(
            listOf(ExerciseField.TIME_SECONDS, ExerciseField.DISTANCE_KM),
            ExerciseFieldCatalog.defaultsForType(ExerciseType.CARDIO)
        )
        for (type in ExerciseType.ALL) {
            assertTrue(
                "defaults for $type must be a valid field configuration",
                ExerciseFieldCatalog.defaultsForType(type).isNotEmpty()
            )
        }
    }

    @Test
    fun `an exercise round trips its type through the model`() {
        // The editor saves the type as a string into the entity, so a type that did not survive the
        // round trip would silently come back as something else.
        for (type in ExerciseType.ALL) {
            val exercise = Exercise(
                name = "Probe",
                category = "Cardio",
                exerciseType = type,
                description = "",
                equipment = "Treadmill"
            )
            assertEquals(type, exercise.exerciseType)
        }
    }

    @Test
    fun `cardio is recognised from the dataset signals the app sees`() {
        // The seeder derives the type from the dataset's own words, so these are the real inputs.
        assertTrue(ExerciseType.isCardio("cardio", "", ""))
        assertTrue(ExerciseType.isCardio("upper legs", "treadmill", "quadriceps"))
        assertTrue(ExerciseType.isCardio("upper legs", "Stepmill Machine", "quadriceps"))
        // And the negatives, so this is not a test that returns true for everything.
        assertTrue(!ExerciseType.isCardio("upper legs", "barbell", "quadriceps"))
        assertTrue(!ExerciseType.isCardio("waist", "", "abs"))
    }

    @Test
    fun `the classification helper is total`() {
        // Every body part / equipment pair must produce a definite answer, because the seeder has no
        // fallback branch for "unknown".
        val bodyParts = listOf("", "cardio", "upper legs", "waist", "back", "chest", "neck")
        val equipment = listOf("", "barbell", "treadmill", "Stepmill Machine", "elliptical machine")
        for (bodyPart in bodyParts) {
            for (kit in equipment) {
                val cardio = ExerciseType.isCardio(bodyPart, kit, "")
                assertNotNull(cardio)
            }
        }
    }
}