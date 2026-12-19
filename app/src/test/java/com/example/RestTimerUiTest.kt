/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.ui.components.DayDropdown
import com.example.ui.components.OperationStatusCard
import com.example.ui.components.RestTimerDialog
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 33-008: behavioral compose coverage for the rest-timer dialog states, the day
 * dropdown menu and the operation status card (dismiss + large-font rendering).
 */
private const val StrongSessionText = "Strong session"

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-normal-long-notround-any-420dpi")
class RestTimerUiTest {

    @get:Rule
    val composeRule = createComposeRule()


    @Test
    fun restTimerDialogPauseButtonBecomesResume() {
        val viewModel = MainViewModel(ApplicationProvider.getApplicationContext<Application>())
        viewModel.startRestTimer(120, "Rest")
        composeRule.setContent {
            MyApplicationTheme {
                RestTimerDialog(viewModel = viewModel, onDismiss = {})
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Pause").assertIsDisplayed()
        composeRule.onNodeWithText("Pause").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Resume").assertIsDisplayed()
        viewModel.stopRestTimer()
    }

    @Test
    fun dayDropdownMenuSelectsWednesday() {
        val selected = intArrayOf(1)
        composeRule.setContent {
            MyApplicationTheme {
                DayDropdown(selectedDay = 1, onSelect = { selected[0] = it })
            }
        }
        composeRule.onNodeWithTag("assign_day_dropdown").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Wednesday").performClick()
        composeRule.waitForIdle()
        assertEquals(3, selected[0])
    }

    @Test
    fun operationStatusCardDismissesAndRendersAtLargeFontScale() {
        var dismissed = false
        composeRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalDensity provides Density(density = 1f, fontScale = 2f)) {
                    Column {
                        OperationStatusCard(
                            title = "Sync failed",
                            detail = "Check your connection",
                            isError = true,
                            onDismiss = { dismissed = true }
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Sync failed").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Dismiss").performClick()
        assertTrue(dismissed)
    }
    @Test
    fun workoutSummaryDialogRendersLoadingState() {
        composeRule.setContent {
            MyApplicationTheme {
                com.example.ui.components.WorkoutSummaryDialog(
                    workoutTitle = "Leg Day",
                    workoutDate = "Mon 1 Jan",
                    markdown = null,
                    loading = true,
                    error = null,
                    onRetry = null,
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Leg Day", substring = true).assertIsDisplayed()
    }

    @Test
    fun workoutSummaryDialogErrorRetries() {
        var retried = false
        composeRule.setContent {
            MyApplicationTheme {
                com.example.ui.components.WorkoutSummaryDialog(
                    workoutTitle = "Leg Day",
                    workoutDate = "Mon 1 Jan",
                    markdown = null,
                    loading = false,
                    error = "Generation failed",
                    onRetry = { retried = true },
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Generation failed").assertIsDisplayed()
        composeRule.onNodeWithTag("retry_workout_summary").performClick()
        assertTrue(retried)
    }

    @Test
    fun workoutSummaryDialogRendersMarkdown() {
        composeRule.setContent {
            MyApplicationTheme {
                com.example.ui.components.WorkoutSummaryDialog(
                    workoutTitle = "Leg Day",
                    workoutDate = "Mon 1 Jan",
                    markdown = StrongSessionText,
                    loading = false,
                    error = null,
                    onRetry = null,
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(StrongSessionText, substring = true).assertIsDisplayed()
    }

    @Test
    fun dockedButtonShowsPausedTimerAndOpensDialog() {
        val viewModel = MainViewModel(ApplicationProvider.getApplicationContext<Application>())
        viewModel.startRestTimer(120, "Rest")
        viewModel.pauseRestTimer()
        var opened = false
        composeRule.setContent {
            MyApplicationTheme {
                com.example.ui.components.RestTimerDockedButton(
                    viewModel = viewModel,
                    onOpenDialog = { opened = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rest_timer_docked_button").assertIsDisplayed()
        composeRule.onNodeWithTag("rest_timer_docked_button").performClick()
        assertTrue(opened)
        viewModel.stopRestTimer()
    }

    @Test
    fun autoSaveCloudIconRendersNullAndSavedStates() {
        composeRule.setContent {
            MyApplicationTheme {
                Column {
                    com.example.ui.components.AutoSaveCloudIcon(lastAutoSaveAt = null)
                    com.example.ui.components.AutoSaveCloudIcon(lastAutoSaveAt = 1_700_000_000_000L)
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().assertExists()
    }

    @Test
    fun bottomDockStateDefaultsAndProvidedValues() {
        composeRule.setContent {
            MyApplicationTheme {
                val defaultDock = com.example.ui.components.LocalBottomDockState.current
                androidx.compose.material3.Text(
                    "dock:${defaultDock.visible}:${defaultDock.attached}:${defaultDock.topInset.value}"
                )
                CompositionLocalProvider(
                    com.example.ui.components.LocalBottomDockState provides
                        com.example.ui.components.BottomDockState(
                            visible = false,
                            attached = true,
                            topInset = 40.dp
                        )
                ) {
                    val providedDock = com.example.ui.components.LocalBottomDockState.current
                    androidx.compose.material3.Text(
                        "provided:${providedDock.visible}:${providedDock.attached}:${providedDock.topInset.value}"
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("dock:true:false:92.0", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("provided:false:true:40.0", substring = true).assertIsDisplayed()
    }

}
