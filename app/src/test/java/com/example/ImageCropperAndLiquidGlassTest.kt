package com.example

import androidx.compose.ui.platform.testTag
import android.graphics.Bitmap
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.ui.components.detectLiquidGlassLensGesture
import com.example.ui.theme.MyApplicationTheme
import com.example.util.ImageCropper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * F5 additions for 34-008 (crop math) and the tap side of 34-007 (the lens
 * detector must not steal a quick tap). The long-hold consume/cancel paths
 * need a real gesture clock and are specified as blocked in the result.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-normal-long-notround-any-420dpi")
class ImageCropperAndLiquidGlassTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun bitmap(width: Int, height: Int): Bitmap =
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

    @Test
    fun cropCutsTheSquareCoveredByTheFraming() {
        val source = bitmap(400, 200)
        // At zoom 1 the 200px viewport shows the middle square of the picture:
        // cover scale is 1.0, so the crop side is the full height.
        val cropped = ImageCropper.crop(source, viewportSize = 200, zoom = 1f, offsetX = 0f, offsetY = 0f)
        assertEquals(200, cropped.width)
        assertEquals(200, cropped.height)
    }

    @Test
    fun cropZoomHalvesTheSide() {
        val source = bitmap(400, 200)
        val cropped = ImageCropper.crop(source, viewportSize = 200, zoom = 2f, offsetX = 0f, offsetY = 0f)
        assertEquals(100, cropped.width)
        assertEquals(100, cropped.height)
    }

    @Test
    fun cropOffsetStaysInsideThePicture() {
        val source = bitmap(400, 200)
        // Dragging far past the edge must clamp, never cut outside the bitmap.
        val cropped = ImageCropper.crop(
            source, viewportSize = 200, zoom = 1f, offsetX = 5000f, offsetY = -5000f
        )
        assertEquals(200, cropped.width)
        assertEquals(200, cropped.height)
    }

    @Test
    fun cropWithoutViewportReturnsSourceUntouched() {
        val source = bitmap(64, 48)
        assertSame(source, ImageCropper.crop(source, viewportSize = 0, zoom = 1f, offsetX = 0f, offsetY = 0f))
    }

    @Test
    fun cropOfTinyPictureStaysAtLeastOnePixel() {
        val source = bitmap(1, 1)
        val cropped = ImageCropper.crop(source, viewportSize = 100, zoom = 1f, offsetX = 0f, offsetY = 0f)
        assertEquals(1, cropped.width)
        assertEquals(1, cropped.height)
    }

    @Test
    fun quickTapReachesClickAndNeverStartsTheLens() {
        var clicks = 0
        var starts = 0
        var releases = 0
        composeTestRule.setContent {
            MyApplicationTheme {
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .pointerInput(Unit) {
                            detectLiquidGlassLensGesture(
                                onStart = { starts++ },
                                onMove = {},
                                onRelease = { releases++ },
                                onCancel = {}
                            )
                        }
                        .clickable { clicks++ }
                        .testTag("lens_gesture_box")
                )
            }
        }
        composeTestRule.onNodeWithTag("lens_gesture_box").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, clicks)
        assertEquals(0, starts)
        assertEquals(0, releases)
    }
}
