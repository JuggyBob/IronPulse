package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.font.FontWeight
import com.example.data.model.LocalDateKey
import com.example.ui.screens.ChatBubble
import com.example.ui.components.MarkdownView
import com.example.ui.components.parseInlineMarkdown
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.ChatMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * F4b additions for 29-013: MarkdownView block rendering, inline link/emphasis
 * rules from the 29-009/29-010 fixes, and an AI ChatBubble carrying markdown.
 * Pure parser assertions call the production parser; nothing is re-implemented.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-normal-long-notround-any-420dpi")
class AiCoachMarkdownTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun linkShowsItsDestinationIncludingParenthesesInTheUrl() {
        val parsed = parseInlineMarkdown("See [the guide](https://example.com/a(b)) now")
        assertEquals("See the guide (https://example.com/a(b)) now", parsed.text)
    }

    @Test
    fun snakeCaseAndMultiplicationStayLiteral() {
        val snake = parseInlineMarkdown("call use_snake_case here")
        assertEquals("call use_snake_case here", snake.text)
        assertTrue("intra-word underscores must not italicize", snake.spanStyles.isEmpty())

        val times = parseInlineMarkdown("2 * 3 * 4")
        assertEquals("2 * 3 * 4", times.text)
        assertTrue(times.spanStyles.isEmpty())
    }

    @Test
    fun backslashOnlyEscapesPunctuation() {
        val escaped = parseInlineMarkdown("\\*not italic\\*")
        assertEquals("*not italic*", escaped.text)

        val literal = parseInlineMarkdown("a\\b")
        assertEquals("a\\b", literal.text)
    }

    @Test
    fun boldAndCodeSpansAreStyled() {
        val bold = parseInlineMarkdown("**three sets** done")
        assertEquals("three sets done", bold.text)
        assertTrue(
            bold.spanStyles.any { it.item.fontWeight == FontWeight.Bold }
        )

        val code = parseInlineMarkdown("run `bench` now")
        assertTrue(code.text.contains("bench"))
    }

    @Test
    fun markdownViewRendersHeadingBulletsAndCodeBlock() {
        val markdown = "# Coach Plan\n- first bullet\n- second bullet\n\n```\ncode line\n```"
        composeTestRule.setContent {
            MyApplicationTheme {
                MarkdownView(markdown = markdown)
            }
        }
        composeTestRule.onNodeWithText("Coach Plan").assertIsDisplayed()
        composeTestRule.onNodeWithText("first bullet").assertIsDisplayed()
        composeTestRule.onNodeWithText("second bullet").assertIsDisplayed()
        composeTestRule.onNodeWithText("code line").assertIsDisplayed()
    }

    @Test
    fun markdownTableRendersHeaderAndCells() {
        val markdown = "| Lift | Reps |\n| --- | --- |\n| Bench | 8 |"
        composeTestRule.setContent {
            MyApplicationTheme {
                MarkdownView(markdown = markdown)
            }
        }
        composeTestRule.onNodeWithText("Lift").assertIsDisplayed()
        composeTestRule.onNodeWithText("Bench").assertIsDisplayed()
    }

    @Test
    fun aiChatBubbleRendersMarkdownNotRawSyntax() {
        composeTestRule.setContent {
            MyApplicationTheme {
                ChatBubble(
                    ChatMessage(
                        id = "1",
                        sender = ChatMessage.Sender.AI,
                        text = "## Top set\nDo **three** heavy sets."
                    )
                )
            }
        }
        composeTestRule.onNodeWithText("Top set").assertIsDisplayed()
        composeTestRule.onNodeWithText("three", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("## Top set", substring = false).assertDoesNotExist()
    }

    @Test
    fun dateKeyIsStableAcrossThePinnedZoneBoundary() {
        // Guards the helper the calendar tests rely on: a midday instant keys
        // to its own local date, never the neighbouring one.
        val zone = java.util.TimeZone.getTimeZone("America/New_York")
        val cal = java.util.Calendar.getInstance(zone).apply {
            set(2025, java.util.Calendar.JANUARY, 31, 12, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val previous = java.util.TimeZone.getDefault()
        try {
            java.util.TimeZone.setDefault(zone)
            assertEquals(20250131L, LocalDateKey.keyOf(cal.timeInMillis))
        } finally {
            java.util.TimeZone.setDefault(previous)
        }
    }
}
