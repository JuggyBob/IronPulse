package com.example

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.model.LocalDateKey
import com.example.ui.components.dialogs.CalendarPickerDialog
import com.example.ui.theme.MyApplicationTheme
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
import java.util.Calendar
import java.util.TimeZone

/**
 * F4a additions for 28-013 (calendar slice): the picked date must survive
 * browsing other months (28-008), and a six-row month must stay fully visible
 * (28-009). Timezone is pinned; every date is a fixed historical date.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-normal-long-notround-any-420dpi")
class LogHistoryCalendarTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var originalZone: TimeZone

    @Before
    fun setUp() {
        originalZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))
    }

    @After
    fun tearDown() {
        TimeZone.setDefault(originalZone)
    }

    private fun millisAtMidday(year: Int, monthZeroBased: Int, day: Int): Long =
        Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Test
    fun browsingFebruaryDoesNotRewriteJanuary31() {
        var selected: Long? = null
        composeTestRule.setContent {
            MyApplicationTheme {
                CalendarPickerDialog(
                    initialDateMillis = millisAtMidday(2025, Calendar.JANUARY, 31),
                    onDateSelected = { selected = it },
                    onDismiss = {}
                )
            }
        }

        // Browse into February (28 days in 2025), then confirm without picking.
        // The old viewed-month clamp silently rewrote the 31st to the 28th.
        composeTestRule.onNodeWithContentDescription("Next Month").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("28").assertIsDisplayed()
        composeTestRule.onAllNodes(hasText("Select Date") and hasClickAction())[0].performClick()
        composeTestRule.waitForIdle()

        assertTrue("confirm must deliver a date", selected != null)
        val key = LocalDateKey.keyOf(selected!!)
        assertEquals(20250131L, key)
    }

    @Test
    fun pickingADayInTheViewedMonthUsesThatDay() {
        var selected: Long? = null
        composeTestRule.setContent {
            MyApplicationTheme {
                CalendarPickerDialog(
                    initialDateMillis = millisAtMidday(2025, Calendar.JANUARY, 31),
                    onDateSelected = { selected = it },
                    onDismiss = {}
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Next Month").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("15").performClick()
        composeTestRule.onAllNodes(hasText("Select Date") and hasClickAction())[0].performClick()
        composeTestRule.waitForIdle()

        assertTrue(selected != null)
        assertEquals(20250215L, LocalDateKey.keyOf(selected!!))
    }

    @Test
    fun sixRowMonthKeepsItsLastDaysVisible() {
        // August 2025 starts on a Friday and has 31 days: six grid rows.
        // A fixed-height grid clipped the final row (28-009).
        composeTestRule.setContent {
            MyApplicationTheme {
                CalendarPickerDialog(
                    initialDateMillis = millisAtMidday(2025, Calendar.AUGUST, 1),
                    onDateSelected = {},
                    onDismiss = {}
                )
            }
        }
        composeTestRule.onNodeWithText("31").assertIsDisplayed()
        composeTestRule.onNodeWithText("30").assertIsDisplayed()
    }

    @Test
    fun previousMonthNavigationReturnsToJanuary() {
        var selected: Long? = null
        composeTestRule.setContent {
            MyApplicationTheme {
                CalendarPickerDialog(
                    initialDateMillis = millisAtMidday(2025, Calendar.FEBRUARY, 28),
                    onDateSelected = { selected = it },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.onNodeWithContentDescription("Previous Month").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodes(hasText("Select Date") and hasClickAction())[0].performClick()
        composeTestRule.waitForIdle()
        assertTrue(selected != null)
        assertEquals(20250228L, LocalDateKey.keyOf(selected!!))
    }
}
