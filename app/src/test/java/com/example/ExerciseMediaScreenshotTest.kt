package com.example

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.data.model.Exercise
import com.example.data.model.ExerciseType
import com.example.data.model.MuscleCategory
import com.example.ui.components.ExerciseGif
import com.example.ui.components.ExerciseGifThumbnail
import com.example.ui.theme.DarkBg
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * How an exercise with media and one without it render. Robolectric cannot fetch the real GIF, so
 * the images stay blank here; what these renders verify is the layout contract: the animation
 * block reserves its space, the attribution is rendered, and an exercise with no media falls back
 * to the placeholder instead of collapsing the row.
 *
 * Every screenshot is paired with semantic assertions on the production test tags and
 * strings (39-007) so the contract does not depend on golden-rendering mode alone: in
 * record mode the pixels cannot fail, so attribution visibility, the placeholder, and the
 * paused play affordance are pinned here directly. The suite is pinned to en-US, so the
 * asserted strings are the English resource values.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = ScreenshotLocale.QUALIFIER_PREFIX + RobolectricDeviceQualifiers.Pixel7)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ExerciseMediaScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // Keeps the committed English goldens stable. Per-locale goldens are recorded explicitly in a
    // later task under a pinned locale, never automatically by this suite.
    @get:Rule
    val enUsLocale = EnUsLocaleRule()

    private val withMedia = Exercise(
        name = "Barbell Bench Press",
        category = MuscleCategory.CHEST,
        bodyPart = "chest",
        target = "Pectorals",
        secondaryMuscles = "[\"Triceps\",\"Shoulders\"]",
        exerciseType = ExerciseType.STANDARD_WEIGHT,
        instructions = "Lie on a flat bench and grip the bar just outside shoulder width.",
        equipment = "Barbell",
        mediaPath = "videos/0025-EIeI8Vf.gif",
        sourceId = "0025"
    )

    private val withoutMedia = Exercise(
        name = "Pelican Curl",
        category = MuscleCategory.ARMS,
        exerciseType = ExerciseType.PURE_BODYWEIGHT,
        equipment = "Rings",
        description = "The user's own exercise.",
        isCustom = true,
        isAiGenerated = true
    )

    @Test
    fun detail_animation_with_and_without_media() {
        composeTestRule.setContent {
            MyApplicationTheme {
                Column(
                    modifier = Modifier
                        .background(DarkBg)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Dataset exercise, autoplay on", style = MaterialTheme.typography.titleSmall)
                    // Fixed height, as the detail dialog and the expanded log row both use, so the
                    // block reserves its space instead of collapsing to the loaded image.
                    ExerciseGif(
                        localUri = withMedia.customMediaUri,
                        localIsVideo = withMedia.customMediaIsVideo,
                        mediaPath = withMedia.mediaPath,
                        autoplay = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        showAttribution = true
                    )
                    Text("Custom exercise, no media", style = MaterialTheme.typography.titleSmall)
                    ExerciseGif(
                        localUri = withoutMedia.customMediaUri,
                        localIsVideo = withoutMedia.customMediaIsVideo,
                        mediaPath = withoutMedia.mediaPath,
                        autoplay = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        showAttribution = true
                    )
                }
            }
        }
        // Semantic contract: two media blocks, attribution on the dataset block only, and
        // the no-animation placeholder on the custom block.
        composeTestRule.onAllNodesWithTag("exercise_gif").assertCountEquals(2)
        composeTestRule.onAllNodesWithTag("exercise_gif_attribution").assertCountEquals(1)
        composeTestRule.onNodeWithTag("exercise_gif_attribution").assertIsDisplayed()
        composeTestRule.onNodeWithText("No animation").assertIsDisplayed()
        composeTestRule.onRoot().captureRoboImage("src/test/screenshots/exercise_media_detail.png")
    }

    @Test
    fun detail_animation_paused_when_autoplay_is_off() {
        // The setting has to produce a real affordance, not just a hidden animation: with autoplay
        // off the athlete has to be able to see there is something to tap.
        composeTestRule.setContent {
            MyApplicationTheme {
                Column(
                    modifier = Modifier
                        .background(DarkBg)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Autoplay off", style = MaterialTheme.typography.titleSmall)
                    ExerciseGif(
                        localUri = withMedia.customMediaUri,
                        localIsVideo = withMedia.customMediaIsVideo,
                        mediaPath = withMedia.mediaPath,
                        autoplay = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        showAttribution = true
                    )
                }
            }
        }
        // Semantic contract: paused media shows a real, tappable play affordance (clicking
        // it starts playback, which removes the overlay), and attribution stays visible.
        composeTestRule.onNodeWithTag("exercise_gif_attribution").assertIsDisplayed()
        composeTestRule.onNodeWithText("Play").assertIsDisplayed()
        composeTestRule.onNode(hasClickAction()).assertIsDisplayed()
        composeTestRule.onRoot().captureRoboImage("src/test/screenshots/exercise_media_paused.png")
        // After the golden is captured, prove the affordance is a real tap target: clicking
        // it starts playback and the overlay leaves the tree.
        composeTestRule.onNode(hasClickAction()).performClick()
        composeTestRule.onNodeWithText("Play").assertDoesNotExist()
    }

    @Test
    fun list_row_thumbnails() {
        composeTestRule.setContent {
            MyApplicationTheme {
                Row(
                    modifier = Modifier
                        .background(DarkBg)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ExerciseGifThumbnail(
                        localUri = withMedia.customMediaUri,
                        localIsVideo = withMedia.customMediaIsVideo,
                        mediaPath = withMedia.mediaPath,
                        modifier = Modifier.size(96.dp)
                    )
                    ExerciseGifThumbnail(
                        localUri = withoutMedia.customMediaUri,
                        localIsVideo = withoutMedia.customMediaIsVideo,
                        mediaPath = withoutMedia.mediaPath,
                        modifier = Modifier.size(96.dp)
                    )
                }
            }
        }
        // Semantic contract: exactly two thumbnail slots (media and no-media rows keep the
        // same footprint), and thumbnails never carry attribution.
        composeTestRule.onAllNodesWithTag("exercise_gif_thumbnail").assertCountEquals(2)
        composeTestRule.onAllNodesWithTag("exercise_gif_attribution").assertCountEquals(0)
        composeTestRule.onRoot().captureRoboImage("src/test/screenshots/exercise_media_thumbnails.png")
    }
}
