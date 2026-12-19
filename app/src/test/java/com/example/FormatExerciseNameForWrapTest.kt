/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example

import com.example.ui.components.formatExerciseNameForWrap
import org.junit.Assert.assertEquals
import org.junit.Test

/** 33-008: soft-hyphen wrapping rules for long exercise names in narrow rows. */
class FormatExerciseNameForWrapTest {

    @Test
    fun blankAndShortAndHyphenatedNamesPassThrough() {
        assertEquals("", formatExerciseNameForWrap(""))
        assertEquals("Press", formatExerciseNameForWrap("Press"))
        assertEquals("Push-Up", formatExerciseNameForWrap("Push-Up"))
        assertEquals("Barbell", formatExerciseNameForWrap("Barbell"))
    }

    @Test
    fun knownPrefixesBreakAfterThePrefix() {
        assertEquals("Calis\u00ADthenics", formatExerciseNameForWrap("Calisthenics"))
        assertEquals("Dumb\u00ADbell", formatExerciseNameForWrap("Dumbbell"))
        assertEquals("Body\u00ADweight", formatExerciseNameForWrap("Bodyweight"))
    }

    @Test
    fun otherLongWordsBreakNearTheMiddle() {
        assertEquals("Dead\u00ADlift", formatExerciseNameForWrap("Deadlift"))
    }
}
