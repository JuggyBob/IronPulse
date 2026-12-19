package com.example

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.Density
import androidx.compose.runtime.CompositionLocalProvider
import com.example.data.model.Exercise
import com.example.data.model.ExerciseType
import com.example.data.model.LoggedSet
import com.example.data.model.RemovedActiveExercise
import com.example.data.model.WeightUnit
import com.example.ui.screens.ActiveWorkoutInterface
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration
import java.util.Locale

/**
 * F4a additions for 27-022: the risky ActiveWorkout paths that had no UI-level
 * coverage. Follows ActiveWorkoutInterfaceTest patterns and test tags.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-normal-long-notround-any-420dpi")
class ActiveWorkoutFixesTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val exercise = Exercise(
        id = 1L, name = "Barbell Front Squat", category = "Legs",
        exerciseType = ExerciseType.STANDARD_WEIGHT, equipment = "Barbell"
    )
    private val secondExercise = Exercise(
        id = 5L, name = "Barbell Row", category = "Back",
        exerciseType = ExerciseType.STANDARD_WEIGHT, equipment = "Barbell"
    )

    private fun sampleSet() = LoggedSet(
        sessionId = 0L, exerciseId = 1L, exerciseName = "Barbell Front Squat",
        exerciseType = ExerciseType.STANDARD_WEIGHT, setNumber = 1,
        weight = 80.0, reps = 6, isCompleted = false
    )

    @Test
    fun removingTheOnlyExerciseKeepsUndoAliveInEmptyState() {
        val main = sampleSet().copy(setUid = "sole-1")
        val snapshot = RemovedActiveExercise(
            exercise = exercise, routineItem = null, sets = listOf(main),
            index = 0, wasSessionOnly = false
        )
        var exercises by mutableStateOf(listOf(exercise))
        var sets by mutableStateOf(listOf(main))
        var restored: RemovedActiveExercise? = null
        composeTestRule.setContent {
            MyApplicationTheme {
                ActiveWorkoutInterface(
                    exercises = exercises,
                    sets = sets,
                    unit = WeightUnit.KG,
                    workoutKey = 41L,
                    onAddSet = {},
                    onUpdateSet = { _, _ -> },
                    onDeleteSet = {},
                    onShowDetails = {},
                    onRemoveExercise = {
                        exercises = emptyList()
                        sets = emptyList()
                        snapshot
                    },
                    onRestoreExercise = { restored = it }
                )
            }
        }

        composeTestRule.onNodeWithTag("active_workout_delete_exercise_1").performClick()
        composeTestRule.waitForIdle()
        // The empty state must still host the snackbar, or Undo dies with the row.
        composeTestRule.onNodeWithText("Undo").assertIsDisplayed()
        composeTestRule.onNodeWithText("Undo").performClick()
        composeTestRule.waitForIdle()
        assertEquals(snapshot, restored)
    }

    @Test
    fun clearingAFieldDoesNotPublishZero() {
        var sets by mutableStateOf(listOf(sampleSet()))
        val published = mutableListOf<LoggedSet>()
        composeTestRule.setContent {
            MyApplicationTheme {
                ActiveWorkoutInterface(
                    exercises = listOf(exercise),
                    sets = sets,
                    unit = WeightUnit.KG,
                    workoutKey = 42L,
                    onAddSet = {},
                    onUpdateSet = { _, updated ->
                        published.add(updated)
                        sets = sets.map { if (it.setNumber == updated.setNumber) updated else it }
                    },
                    onDeleteSet = {},
                    onShowDetails = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("active_set_weight_1:1")
            .performTextReplacement("")
        composeTestRule.onNodeWithTag("active_set_weight_1:1")
            .performTextReplacement("abc")
        composeTestRule.waitForIdle()

        assertTrue(
            "blank/invalid intermediate text must never publish: " + published,
            published.isEmpty()
        )
        assertEquals(80.0, sets.single().weight, 0.0001)
    }

    @Test
    fun restFieldClampsWhileTyping() {
        var sets by mutableStateOf(listOf(sampleSet()))
        composeTestRule.setContent {
            MyApplicationTheme {
                ActiveWorkoutInterface(
                    exercises = listOf(exercise),
                    sets = sets,
                    unit = WeightUnit.KG,
                    workoutKey = 43L,
                    onAddSet = {},
                    onUpdateSet = { old, updated ->
                        sets = sets.map { if (it.setNumber == old.setNumber) updated else it }
                    },
                    onDeleteSet = {},
                    onShowDetails = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("active_set_number_1:1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("active_set_rest_input")
            .performTextReplacement("9999")
        composeTestRule.waitForIdle()

        // Displayed and stored values agree at the clamp (27-008).
        assertEquals(3600, sets.single().restSecondsOverride)
        composeTestRule.onNodeWithText("3600").assertExists()
    }

    @Test
    fun commaDecimalTimeFieldPublishesSeconds() {
        val treadmill = Exercise(
            id = 9L, name = "Treadmill Run", category = "Cardio",
            exerciseType = ExerciseType.CARDIO, equipment = "Treadmill",
            supportedFields = "timeSeconds,distanceKm"
        )
        val cardioSet = LoggedSet(
            sessionId = 0L, exerciseId = 9L, exerciseName = "Treadmill Run",
            exerciseType = ExerciseType.CARDIO, setNumber = 1,
            holdDurationSeconds = 90, isCompleted = false
        )
        var sets by mutableStateOf(listOf(cardioSet))
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMAN)
            composeTestRule.setContent {
                MyApplicationTheme {
                    ActiveWorkoutInterface(
                        exercises = listOf(treadmill),
                        sets = sets,
                        unit = WeightUnit.KG,
                        workoutKey = 44L,
                        onAddSet = {},
                        onUpdateSet = { _, updated ->
                            sets = sets.map { if (it.setNumber == updated.setNumber) updated else it }
                        },
                        onDeleteSet = {},
                        onShowDetails = {}
                    )
                }
            }
            // A comma-decimal locale types 2,5 minutes; that must publish 150 seconds,
            // not fall back to 0 (27-006).
            composeTestRule.onNodeWithTag("active_set_cardio_time_9:1")
                .performTextReplacement("2,5")
            composeTestRule.waitForIdle()
            assertEquals(150, sets.single().holdDurationSeconds)
        } finally {
            Locale.setDefault(previous)
        }
    }

    @Test
    fun hostRejectedEditRollsBackWorkingCopy() {
        var sets by mutableStateOf(listOf(sampleSet()))
        val publishedWeights = mutableListOf<Double>()
        composeTestRule.setContent {
            MyApplicationTheme {
                ActiveWorkoutInterface(
                    exercises = listOf(exercise),
                    sets = sets,
                    unit = WeightUnit.KG,
                    workoutKey = 45L,
                    onAddSet = {},
                    // Host rejects every update: it never echoes the publish back.
                    onUpdateSet = { _, updated -> publishedWeights.add(updated.weight) },
                    onDeleteSet = {},
                    onShowDetails = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("active_set_weight_1:1")
            .performTextReplacement("90")
        composeTestRule.waitForIdle()
        assertEquals(listOf(90.0), publishedWeights)

        // Let the rollback delay elapse, then step from the rolled-back value:
        // a phantom 90 would step to 92.5, the host value 80 steps to 82.5.
        composeTestRule.mainClock.advanceTimeBy(600L)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(600))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("active_set_weight_1:1_plus").performClick()
        composeTestRule.waitForIdle()
        assertEquals(82.5, publishedWeights.last(), 0.0001)
        assertEquals(80.0, sets.single().weight, 0.0001)
    }

    @Test
    fun supersetActionHiddenForSoleExerciseAndLinksFirstExerciseImmediately() {
        var exercises = listOf(exercise)
        composeTestRule.setContent {
            MyApplicationTheme {
                ActiveWorkoutInterface(
                    exercises = exercises,
                    sets = listOf(sampleSet()),
                    unit = WeightUnit.KG,
                    workoutKey = 46L,
                    onAddSet = {},
                    onUpdateSet = { _, _ -> },
                    onDeleteSet = {},
                    onShowDetails = {}
                )
            }
        }
        composeTestRule.onAllNodesWithTag("active_superset_1").assertCountEquals(0)

    }

    @Test
    fun supersetLinksFirstExerciseImmediately() {
        val linkCalls = mutableListOf<Pair<Long, Int>>()
        val secondSet = sampleSet().copy(exerciseId = 5L, exerciseName = "Barbell Row", setUid = "row-1")
        composeTestRule.setContent {
            MyApplicationTheme {
                ActiveWorkoutInterface(
                    exercises = listOf(exercise, secondExercise),
                    sets = listOf(sampleSet(), secondSet),
                    unit = WeightUnit.KG,
                    workoutKey = 47L,
                    onAddSet = {},
                    onUpdateSet = { _, _ -> },
                    onDeleteSet = {},
                    onShowDetails = {},
                    onLinkSuperset = { id, direction ->
                        linkCalls.add(id to direction)
                        true
                    }
                )
            }
        }
        composeTestRule.onAllNodesWithTag("active_superset_1")[0].performClick()
        composeTestRule.waitForIdle()
        // The first exercise has exactly one valid direction, so it acts at once
        // instead of opening a one-option dialog (27-010).
        assertEquals(listOf(1L to 1), linkCalls)
    }

    @Test
    fun disposingMidDeleteAnimationFlushesPendingDeletionOnce() {
        val main = sampleSet().copy(setUid = "delete-me")
        var exercises by mutableStateOf(listOf(exercise, secondExercise))
        var sets by mutableStateOf(listOf(main))
        val deleted = mutableListOf<LoggedSet>()
        composeTestRule.setContent {
            MyApplicationTheme {
                ActiveWorkoutInterface(
                    exercises = exercises,
                    sets = sets,
                    unit = WeightUnit.KG,
                    workoutKey = 48L,
                    onAddSet = {},
                    onUpdateSet = { _, _ -> },
                    onDeleteSet = { deleted.add(it) },
                    onShowDetails = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("active_set_delete_1:1").performClick()
        composeTestRule.waitForIdle()
        // Leave the exercise before the exit animation commits: disposal must
        // flush the tapped deletion so recreation cannot resurrect the row.
        exercises = listOf(secondExercise)
        composeTestRule.waitForIdle()
        assertEquals(1, deleted.size)
        assertEquals("delete-me", deleted.single().setUid)
    }

    @Test
    fun stepperButtonsCarryFieldSpecificLabels() {
        composeTestRule.setContent {
            MyApplicationTheme {
                ActiveWorkoutInterface(
                    exercises = listOf(exercise),
                    sets = listOf(sampleSet()),
                    unit = WeightUnit.KG,
                    workoutKey = 49L,
                    onAddSet = {},
                    onUpdateSet = { _, _ -> },
                    onDeleteSet = {},
                    onShowDetails = {}
                )
            }
        }
        assertTrue(
            composeTestRule.onAllNodesWithContentDescription("Increase value", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
        assertTrue(
            composeTestRule.onAllNodesWithContentDescription("Decrease value", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
    }

    @Test
    fun largeFontScaleStillRendersSetRows() {
        composeTestRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalDensity provides Density(density = 2f, fontScale = 2f)) {
                    ActiveWorkoutInterface(
                        exercises = listOf(exercise),
                        sets = listOf(sampleSet()),
                        unit = WeightUnit.KG,
                        workoutKey = 50L,
                        onAddSet = {},
                        onUpdateSet = { _, _ -> },
                        onDeleteSet = {},
                        onShowDetails = {}
                    )
                }
            }
        }
        composeTestRule.onNodeWithTag("active_set_card_1:1").assertIsDisplayed()
        composeTestRule.onNodeWithText("Barbell Front Squat").assertIsDisplayed()
    }
}
