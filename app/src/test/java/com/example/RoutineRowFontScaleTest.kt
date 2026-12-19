/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import com.example.data.model.Exercise
import com.example.data.model.ExerciseType
import com.example.data.model.RoutineExerciseItem
import com.example.ui.components.RoutineExerciseItemRow
import com.example.ui.theme.MyApplicationTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 33-008: the routine row stays readable at double font scale. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-normal-long-notround-any-420dpi")
class RoutineRowFontScaleTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun routineRowRendersAtDoubleFontScale() {
        val exercise = Exercise(
            id = 1L,
            name = "Barbell Bench Press",
            category = "Chest",
            exerciseType = ExerciseType.STANDARD_WEIGHT,
            equipment = "Barbell"
        )
        val item = RoutineExerciseItem(
            exerciseId = 1L,
            exerciseName = "Barbell Bench Press",
            exerciseType = ExerciseType.STANDARD_WEIGHT,
            targetSets = 3,
            targetReps = 10,
            weekday = 1,
            dayTitle = "Day 1"
        )
        composeRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalDensity provides Density(density = 1f, fontScale = 2f)) {
                    RoutineExerciseItemRow(index = 0, item = item, allExercises = listOf(exercise))
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Barbell Bench Press", substring = true).assertIsDisplayed()
    }
}
