/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.data.locale.AppLanguage
import com.example.ui.screens.LanguageSettingsRow
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** State and callbacks of the native Compose language selector. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-normal-long-notround-any-420dpi")
class SettingsLanguageSelectorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `selector shows the current language and offers all eight choices`() {
        composeTestRule.setContent {
            MyApplicationTheme {
                LanguageSettingsRow(
                    selectedTag = AppLanguage.DEFAULT_TAG,
                    onSelect = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("settings_language_selector").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_language_selector").performClick()

        AppLanguage.entries.forEach { language ->
            composeTestRule.onNodeWithTag("settings_language_${language.tag}").assertIsDisplayed()
        }
        composeTestRule.onNodeWithTag("settings_language_en").assertIsSelected()
        composeTestRule.onNodeWithTag("settings_language_ja").assertIsNotSelected()
    }

    @Test
    fun `choosing a language calls the setter with its canonical tag`() {
        val selected = mutableListOf<String>()
        composeTestRule.setContent {
            MyApplicationTheme {
                LanguageSettingsRow(
                    selectedTag = AppLanguage.ENGLISH.tag,
                    onSelect = { selected += it }
                )
            }
        }

        composeTestRule.onNodeWithTag("settings_language_selector").performClick()
        composeTestRule.onNodeWithTag("settings_language_zh-CN").performClick()

        assertEquals(listOf(AppLanguage.SIMPLIFIED_CHINESE.tag), selected)
    }

    @Test
    fun `selection is reflected from the persisted tag`() {
        composeTestRule.setContent {
            MyApplicationTheme {
                LanguageSettingsRow(
                    selectedTag = AppLanguage.GERMAN.tag,
                    onSelect = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("settings_language_selector").performClick()
        composeTestRule.onNodeWithTag("settings_language_de").assertIsSelected()
        composeTestRule.onNodeWithTag("settings_language_en").assertIsNotSelected()
    }
}
