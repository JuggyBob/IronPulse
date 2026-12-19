package com.example

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.data.model.Exercise
import com.example.data.model.ExerciseType
import com.example.ui.components.ExerciseEditorDialog
import com.example.ui.theme.MyApplicationTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 32-014: behavioral coverage for the exercise editor dialog on a real activity.
 * The Robolectric copy (ExerciseEditorFixTest) stays @Ignore'd because the dialog's
 * composition never idles under Robolectric shadows; on a device it settles normally.
 */
@RunWith(AndroidJUnit4::class)
class ExerciseEditorInstrumentedTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun nameFieldEditsCurrentExerciseName() {
        composeRule.setContent {
            MyApplicationTheme {
                ExerciseEditorDialog(
                    exercise = Exercise(
                        id = 7L,
                        name = "Bench Press",
                        category = "Chest",
                        exerciseType = ExerciseType.STANDARD_WEIGHT,
                        equipment = "Barbell"
                    ),
                    onSave = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.onNode(hasText("Bench Press") and hasSetTextAction())
            .assertIsDisplayed()
            .performTextReplacement("Incline Bench Press")
        composeRule.onNode(hasText("Incline Bench Press") and hasSetTextAction())
            .assertIsDisplayed()
    }
}
