/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import kotlinx.coroutines.flow.first
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.advanceEventTime
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.preferences.UserPreferencesRepository
import com.example.ui.components.HomeWidget
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 24-009: HomeScreen itself renders against a real ViewModel - the all-hidden
 * configuration shows the empty state with a way back, and restoring the widgets
 * brings Home back with working settings routing.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-normal-long-notround-any-420dpi")
class HomeScreenUiTest {

    @get:Rule
    val composeRule = createComposeRule()


    @Test
    fun allWidgetsHiddenShowsEmptyStateAndSettingsRoutesBack() = runBlocking {
        val context: Application = ApplicationProvider.getApplicationContext()
        val viewModel = MainViewModel(context)
        val preferences = UserPreferencesRepository(context)
        preferences.setHomeWidgetConfig(
            order = emptyList(),
            hiddenIds = HomeWidget.entries.map { it.id }.toSet()
        )

        var settingsOpened = false
        composeRule.setContent {
            MyApplicationTheme {
                HomeScreen(
                    viewModel = viewModel,
                    onOpenSavedRoutines = {},
                    onOpenProgress = {},
                    onOpenLogWorkout = {},
                    onOpenSettings = { settingsOpened = true }
                )
            }
        }
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("home_widgets_empty_state")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("home_widgets_empty_state").assertIsDisplayed()

        preferences.setHomeWidgetConfig(order = emptyList(), hiddenIds = emptySet())
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("home_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("home_greeting").assertIsDisplayed()
        composeRule.onNodeWithTag("home_settings_button").performClick()
        assertTrue(settingsOpened)
    }
    @Test
    fun longPressDragReordersWidgets() = runBlocking {
        val context: Application = ApplicationProvider.getApplicationContext()
        val viewModel = MainViewModel(context)
        val preferences = UserPreferencesRepository(context)
        preferences.setHomeWidgetConfig(order = emptyList(), hiddenIds = emptySet())

        composeRule.setContent {
            MyApplicationTheme {
                HomeScreen(
                    viewModel = viewModel,
                    onOpenSavedRoutines = {},
                    onOpenProgress = {},
                    onOpenLogWorkout = {},
                    onOpenSettings = {}
                )
            }
        }
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithTag("home_widget_streak").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithTag("home_widget_today").fetchSemanticsNodes().isNotEmpty()
        }

        fun centreOf(tag: String): androidx.compose.ui.geometry.Offset {
            val node = composeRule.onNodeWithTag(tag).fetchSemanticsNode()
            val pos = node.positionInRoot
            return androidx.compose.ui.geometry.Offset(
                pos.x + node.size.width / 2f,
                pos.y + node.size.height / 2f
            )
        }

        // performTouchInput coordinates are node-local, so the long press must start at the
        // scope's own centre — feeding it root coordinates (centreOf) lands the touch below
        // the card. The drag target is today's bottom edge (root coords converted to a delta,
        // which is frame-independent): exactly-at-centre is a sub-pixel coin flip for the
        // insertion index, the bottom edge is unambiguously past today.
        fun bottomOf(tag: String): Float {
            val node = composeRule.onNodeWithTag(tag).fetchSemanticsNode()
            return node.positionInRoot.y + node.size.height - 1f
        }
        val streakCentre = centreOf("home_widget_streak")
        val todayCentre = centreOf("home_widget_today")
        val todayBottomY = bottomOf("home_widget_today")
        composeRule.onNodeWithTag("home_widget_streak").performTouchInput {
            down(center)
            advanceEventTime(600L)
            moveBy(androidx.compose.ui.geometry.Offset(todayCentre.x - streakCentre.x, todayBottomY - streakCentre.y))
            up()
        }
        composeRule.waitForIdle()

        var order = preferences.homeWidgetConfigFlow.first().order
        var polls = 0
        while (order.isEmpty() && polls < 50) {
            kotlinx.coroutines.delay(100)
            order = preferences.homeWidgetConfigFlow.first().order
            polls++
        }
        assertTrue(
            "drag must persist the new order (streak after today), was $order",
            order.indexOf("today") >= 0 && order.indexOf("streak") > order.indexOf("today")
        )

        // Ticker rollover (rememberCurrentTimeMillis) is not asserted here: under Robolectric
        // the shadow system clock and the compose main clock advance independently, so a
        // deterministic midnight crossing cannot be scripted without a production clock seam.
    }

}
