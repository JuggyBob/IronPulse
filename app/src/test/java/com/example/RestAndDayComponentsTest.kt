package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import com.example.data.model.Weekday
import com.example.ui.components.DayDropdown
import com.example.ui.components.WorkoutSummaryDialog
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * F5 additions for 33-008: DayDropdown menu behaviour, WorkoutSummaryDialog
 * states, and large-font rendering of both. RestTimerDialog itself needs a
 * MainViewModel seam and is specified as blocked in the cluster result.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-normal-long-notround-any-420dpi")
class RestAndDayComponentsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun dayDropdownOpensListsWholeWeekAndSelects() {
        var selected by mutableStateOf(Weekday.TUESDAY)
        composeTestRule.setContent {
            MyApplicationTheme {
                DayDropdown(selectedDay = selected, onSelect = { selected = it })
            }
        }
        composeTestRule.onNodeWithTag("assign_day_dropdown").assertIsDisplayed()
        composeTestRule.onNodeWithTag("assign_day_menu_item_3").assertDoesNotExist()

        composeTestRule.onNodeWithTag("assign_day_dropdown").performClick()
        composeTestRule.waitForIdle()
        for (day in 1..7) {
            composeTestRule.onNodeWithTag("assign_day_menu_item_" + day).assertExists()
        }

        composeTestRule.onNodeWithTag("assign_day_menu_item_5").performClick()
        composeTestRule.waitForIdle()
        assertEquals(5, selected)
        composeTestRule.onNodeWithTag("assign_day_menu_item_5").assertDoesNotExist()
    }

    @Test
    fun dayDropdownSundayFirstOrderStillSelectsByWeekday() {
        var selected by mutableStateOf(Weekday.MONDAY)
        composeTestRule.setContent {
            MyApplicationTheme {
                DayDropdown(
                    selectedDay = selected,
                    onSelect = { selected = it },
                    weekStartsOnMonday = false
                )
            }
        }
        composeTestRule.onNodeWithTag("assign_day_dropdown").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("assign_day_menu_item_7").performClick()
        composeTestRule.waitForIdle()
        assertEquals(Weekday.SUNDAY, selected)
    }

    @Test
    fun summaryDialogMarkdownStateRendersAndDismisses() {
        var dismissed = false
        composeTestRule.setContent {
            MyApplicationTheme {
                WorkoutSummaryDialog(
                    workoutTitle = "Push Day",
                    workoutDate = "15 June 2026",
                    markdown = "# Summary headline\nVolume rose this week.",
                    loading = false,
                    error = null,
                    onRetry = null,
                    onDismiss = { dismissed = true }
                )
            }
        }
        composeTestRule.onNodeWithTag("workout_summary_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("Summary headline").assertIsDisplayed()
        composeTestRule.onNodeWithText("Volume rose this week.").assertIsDisplayed()

        composeTestRule.onNodeWithTag("dismiss_workout_summary").performClick()
        composeTestRule.waitForIdle()
        assertTrue(dismissed)
    }

    @Test
    fun summaryDialogErrorStateOffersRetry() {
        var retries = 0
        composeTestRule.setContent {
            MyApplicationTheme {
                WorkoutSummaryDialog(
                    workoutTitle = "Push Day",
                    workoutDate = "15 June 2026",
                    markdown = null,
                    loading = false,
                    error = "network went away",
                    onRetry = { retries++ },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.onNodeWithText("network went away").assertIsDisplayed()
        composeTestRule.onNodeWithTag("retry_workout_summary").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, retries)
    }

    @Test
    fun summaryDialogLoadingStateShowsProgress() {
        composeTestRule.setContent {
            MyApplicationTheme {
                WorkoutSummaryDialog(
                    workoutTitle = "Push Day",
                    workoutDate = "15 June 2026",
                    markdown = null,
                    loading = true,
                    error = null,
                    onRetry = null,
                    onDismiss = {}
                )
            }
        }
        composeTestRule.onNodeWithTag("workout_summary_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("retry_workout_summary").assertDoesNotExist()
    }

    @Test
    fun largeFontScaleKeepsDayDropdownAndSummaryUsable() {
        var selected by mutableStateOf(Weekday.MONDAY)
        composeTestRule.setContent {
            MyApplicationTheme {
                CompositionLocalProvider(
                    LocalDensity provides Density(density = 2f, fontScale = 1.6f)
                ) {
                    DayDropdown(selectedDay = selected, onSelect = { selected = it })
                    WorkoutSummaryDialog(
                        workoutTitle = "Push Day",
                        workoutDate = "15 June 2026",
                        markdown = "Big font body text.",
                        loading = false,
                        error = null,
                        onRetry = null,
                        onDismiss = {}
                    )
                }
            }
        }
        composeTestRule.onNodeWithTag("assign_day_dropdown").assertIsDisplayed()
        composeTestRule.onNodeWithText("Big font body text.").assertIsDisplayed()
        composeTestRule.onNodeWithTag("assign_day_dropdown").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("assign_day_menu_item_2").assertExists()
    }
}
