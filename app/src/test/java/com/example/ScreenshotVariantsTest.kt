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
import com.example.ui.screens.ChatBubble
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.ChatMessage
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * F6a additions for 40-004: the screenshot suites were en-US/dark-only. These
 * are semantic (not golden) variant renders - German locale, Light theme and
 * large font scale - so truncation and wrapping regressions in shipped
 * locales fail as assertions instead of needing per-locale PNG goldens.
 * German weekday names come from the app's own de resources.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    qualifiers = "de-rUS-" + RobolectricDeviceQualifiers.Pixel8,
    sdk = [36]
)
class ScreenshotVariantsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun germanLocaleRendersGermanWeekdayNames() {
        var selected by mutableStateOf(Weekday.MONDAY)
        composeTestRule.setContent {
            MyApplicationTheme {
                DayDropdown(selectedDay = selected, onSelect = { selected = it })
            }
        }
        // Monday in German; the closed dropdown shows the selected day's name.
        composeTestRule.onNodeWithText("Montag").assertIsDisplayed()
        composeTestRule.onNodeWithTag("assign_day_dropdown").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Mittwoch").assertIsDisplayed()
        composeTestRule.onNodeWithTag("assign_day_menu_item_3").performClick()
        composeTestRule.waitForIdle()
        assertEquals(Weekday.WEDNESDAY, selected)
    }

    @Test
    fun lightThemeRendersChatBubbleWithMarkdown() {
        composeTestRule.setContent {
            MyApplicationTheme(themeMode = ThemeMode.LIGHT) {
                ChatBubble(
                    ChatMessage(
                        id = "1",
                        sender = ChatMessage.Sender.AI,
                        text = "## Light theme **heading**\nBody copy in light mode."
                    )
                )
            }
        }
        composeTestRule.onNodeWithText("Light theme heading").assertIsDisplayed()
        composeTestRule.onNodeWithText("Body copy in light mode.").assertIsDisplayed()
    }

    @Test
    fun largeFontScaleGermanDropdownStaysUsable() {
        var selected by mutableStateOf(Weekday.MONDAY)
        composeTestRule.setContent {
            MyApplicationTheme(themeMode = ThemeMode.LIGHT) {
                CompositionLocalProvider(
                    LocalDensity provides Density(density = 2.625f, fontScale = 1.6f)
                ) {
                    DayDropdown(selectedDay = selected, onSelect = { selected = it })
                }
            }
        }
        composeTestRule.onNodeWithText("Montag").assertIsDisplayed()
        composeTestRule.onNodeWithTag("assign_day_dropdown").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("assign_day_menu_item_7").assertExists()
        composeTestRule.onNodeWithText("Sonntag").assertIsDisplayed()
    }
}
