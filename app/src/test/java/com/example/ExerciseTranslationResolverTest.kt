package com.example

import com.example.data.model.Exercise
import com.example.data.model.ExerciseDisplay
import com.example.data.model.ExerciseTranslation
import com.example.data.model.ExerciseType
import com.example.data.model.display
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Field-level fallback of the display resolver. This is a pure JVM test: no Android runtime, no
 * database and no shipped translation asset are involved.
 */
class ExerciseTranslationResolverTest {

    private val exercise = Exercise(
        id = 7L,
        name = "Bench Press",
        category = "Chest",
        exerciseType = ExerciseType.STANDARD_WEIGHT,
        instructions = "Lie on the bench and lower the bar.",
        equipment = "Barbell",
        target = "Pectorals",
        secondaryMuscles = "[\"Triceps\",\"Shoulders\"]",
        sourceId = "0001"
    )

    private fun translation(
        locale: String = "de",
        name: String = "Bankdrücken",
        category: String = "Brust",
        equipment: String = "Langhantel",
        target: String = "Brustmuskeln",
        secondary: String = "[\"Trizeps\",\"Schultern\"]",
        instructions: String = "Lege dich auf die Bank."
    ) = ExerciseTranslation(
        sourceId = "0001",
        locale = locale,
        name = name,
        category = category,
        equipment = equipment,
        target = target,
        secondaryMuscles = secondary,
        instructions = instructions,
        translationVersion = 1
    )

    @Test
    fun `a complete translation localizes every display field`() {
        val display = ExerciseDisplay.from(exercise, translation())

        assertEquals("Bankdrücken", display.name)
        assertEquals("Brust", display.category)
        assertEquals("Langhantel", display.equipment)
        assertEquals("Brustmuskeln", display.target)
        assertEquals(listOf("Trizeps", "Schultern"), display.secondaryMuscles)
        assertEquals("Lege dich auf die Bank.", display.instructions)
        assertEquals("Langhantel • Brust", display.subtitle)
        assertEquals("de", display.locale)
        assertTrue(display.isTranslated)
    }

    @Test
    fun `canonical English name survives alongside the translated name`() {
        val display = exercise.display(translation())

        assertEquals("Bankdrücken", display.name)
        assertEquals("Bench Press", display.canonicalName)
        assertEquals("Bench Press", exercise.name)
        assertEquals("Lie on the bench and lower the bar.", exercise.instructions)
    }

    @Test
    fun `a partial translation falls back field by field`() {
        val display = ExerciseDisplay.from(
            exercise,
            translation(
                name = "Bankdrücken",
                category = "",
                equipment = "  ",
                target = "",
                secondary = "",
                instructions = "Nur die Anleitung ist übersetzt."
            )
        )

        assertEquals("Bankdrücken", display.name)
        assertEquals("Chest", display.category)
        assertEquals("Barbell", display.equipment)
        assertEquals("Pectorals", display.target)
        assertEquals(listOf("Triceps", "Shoulders"), display.secondaryMuscles)
        assertEquals("Nur die Anleitung ist übersetzt.", display.instructions)
        assertTrue(display.isTranslated)
    }

    @Test
    fun `a missing translation uses English everywhere`() {
        val display = ExerciseDisplay.from(exercise, null)

        assertEquals("Bench Press", display.name)
        assertEquals("Chest", display.category)
        assertEquals("Barbell", display.equipment)
        assertEquals("Pectorals", display.target)
        assertEquals(listOf("Triceps", "Shoulders"), display.secondaryMuscles)
        assertEquals("Lie on the bench and lower the bar.", display.instructions)
        assertEquals("Bench Press", display.canonicalName)
        assertEquals("en", display.locale)
        assertFalse(display.isTranslated)
    }

    @Test
    fun `malformed or empty secondary muscles fall back to the English list`() {
        for (raw in listOf("not json", "[]", "[null, \"\", \"  \"]", "", "{ \"bad\": true }")) {
            val display = ExerciseDisplay.from(exercise, translation(secondary = raw))
            assertEquals(
                "Unexpected fallback for raw value: $raw",
                listOf("Triceps", "Shoulders"),
                display.secondaryMuscles
            )
        }
    }

    @Test
    fun `a usable translated muscle list is used as-is`() {
        val display = ExerciseDisplay.from(
            exercise,
            translation(secondary = "[\"Trizeps\"]")
        )
        assertEquals(listOf("Trizeps"), display.secondaryMuscles)
    }

    @Test
    fun `a translation for another locale is ignored when a locale is requested`() {
        val display = ExerciseDisplay.from(exercise, translation(locale = "fr"), "de")

        assertEquals("Bench Press", display.name)
        assertEquals("Barbell", display.equipment)
        assertEquals("de", display.locale)
        assertFalse(display.isTranslated)
    }

    @Test
    fun `the translation locale is used when no explicit locale is given`() {
        val display = ExerciseDisplay.from(exercise, translation(locale = "ja"))
        assertEquals("ja", display.locale)
        assertEquals("Bankdrücken", display.name)
    }
}
