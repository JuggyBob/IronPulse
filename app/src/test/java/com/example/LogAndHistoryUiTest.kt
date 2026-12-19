/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.Exercise
import com.example.data.model.ExerciseType
import com.example.ui.components.WorkoutHistoryScreen
import com.example.ui.screens.LogWorkoutScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 28-013 (screen slice): the Log screen search actually filters by the visible localised
 * name (11-002 seam), and a finished session shows up in the history screen. Single test
 * method because the app database is a process-wide singleton (see suite comments).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-normal-long-notround-any-420dpi")
class LogAndHistoryUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val viewModel by lazy {
        MainViewModel(ApplicationProvider.getApplicationContext<Application>())
    }


    @Test
    fun logSearchFiltersAndHistoryShowsFinishedSession() {
        val seeded = Exercise(
            name = "Ui Test Bench",
            category = "Chest",
            exerciseType = ExerciseType.STANDARD_WEIGHT,
            equipment = "Barbell",
            description = "Seeded by LogAndHistoryUiTest"
        ).let { exercise -> runBlocking { exercise.copy(id = viewModel.insertCustomExercise(exercise)) } }

        viewModel.searchQuery.value = "Ui Test Bench"
        var showHistory by mutableStateOf(false)
        composeRule.setContent {
            MyApplicationTheme {
                if (showHistory) {
                    WorkoutHistoryScreen(viewModel = viewModel, onBack = {}, onOpenSession = {})
                } else {
                    LogWorkoutScreen(viewModel = viewModel)
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("Ui Test Bench")[0].assertIsDisplayed()

        viewModel.searchQuery.value = "zzz-no-such-exercise"
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Ui Test Bench").fetchSemanticsNodes().isEmpty()
        }

        // History half (28-013): seed a finished session straight into the database the
        // ViewModel reads (finish-save itself is covered by WorkoutLoggingAndHistoryTest)
        // and assert the history screen renders its exercise.
        val database = com.example.data.db.AppDatabase.getInstance(
            ApplicationProvider.getApplicationContext()
        )
        runBlocking {
        database.workoutDao().insertSessionWithSets(
            com.example.data.model.WorkoutSession(
                title = "Ui History Day",
                startTime = 1_700_000_000_000L,
                endTime = 1_700_000_060_000L
            ),
            listOf(
                com.example.data.model.LoggedSet(
                    sessionId = 0L,
                    exerciseId = seeded.id,
                    exerciseName = "Ui Test Bench",
                    exerciseType = ExerciseType.STANDARD_WEIGHT,
                    setNumber = 1,
                    weight = 60.0,
                    reps = 8,
                    timestamp = 1_700_000_010_000L,
                    isCompleted = true
                )
            )
        )
        }

        showHistory = true
        composeRule.waitUntil(timeoutMillis = 60_000) {
            composeRule.onAllNodesWithText("Ui History Day").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        assertTrue(
            composeRule.onAllNodesWithText("Ui History Day").fetchSemanticsNodes().isNotEmpty()
        )
    }
}
