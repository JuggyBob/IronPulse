package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.example.ui.components.LiquidGlassLens
import com.example.ui.components.detectLiquidGlassLensGesture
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
 * 34-007: pointer-event-level coverage for the lens gesture detector (hold activates,
 * release consumes, tap does nothing, drift beyond slop abandons). Scripted events run
 * on the compose test clock; event uptimes drive the activation threshold.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-normal-long-notround-any-420dpi")
class LiquidGlassGestureTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun renderProbe(events: MutableList<String>) {
        composeRule.setContent {
            MyApplicationTheme {
                Box(
                    modifier = Modifier
                        .size(200.dp)
                        .testTag("lens_probe")
                        .pointerInput(Unit) {
                            detectLiquidGlassLensGesture(
                                onStart = { events += "start" },
                                onMove = { events += "move" },
                                onRelease = { events += "release" },
                                onCancel = { events += "cancel" }
                            )
                        }
                )
            }
        }
    }

    @Test
    fun longPressActivatesThenReleaseFires() {
        val events = mutableListOf<String>()
        renderProbe(events)
        composeRule.onNodeWithTag("lens_probe").performTouchInput {
            longClick(center)
        }
        assertTrue("expected activation, got $events", events.contains("start"))
        assertTrue("expected release, got $events", events.contains("release"))
        assertTrue("no cancellation expected, got $events", "cancel" !in events)
    }

    @Test
    fun quickTapNeverActivates() {
        val events = mutableListOf<String>()
        renderProbe(events)
        composeRule.onNodeWithTag("lens_probe").performTouchInput {
            down(center)
            up()
        }
        assertEquals("tap must not start/move/release/cancel the lens: $events", emptyList<String>(), events)
    }

    @Test
    fun driftBeyondSlopAbandonsHold() {
        val events = mutableListOf<String>()
        renderProbe(events)
        composeRule.onNodeWithTag("lens_probe").performTouchInput {
            down(center)
            moveBy(Offset(160f, 0f))
            up()
        }
        assertTrue("drift must abandon activation, got $events", "start" !in events)
    }
}
