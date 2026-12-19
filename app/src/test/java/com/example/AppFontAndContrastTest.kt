package com.example

import com.example.ui.theme.rememberFontFamily
import android.content.res.Configuration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.ui.theme.AccentColors
import com.example.ui.theme.AppFont
import com.example.ui.theme.AppPalettes
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.contrastRatio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

/**
 * F5 additions for 35-006: AppFont storage-key stability and fallback rules,
 * the CJK rememberFontFamily seam, and contrast assertions at the full
 * production minimum with no tolerance fudge (40-021).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-normal-long-notround-any-420dpi")
class AppFontAndContrastTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun fontStorageKeysAreStableUniqueAndRoundTrip() {
        val expectedKeys = listOf(
            "default", "jetbrains_mono", "inter", "lato", "open_sans",
            "montserrat", "poppins", "nunito_sans", "source_sans_3",
            "work_sans", "playfair_display", "fira_code"
        )
        assertEquals(expectedKeys, AppFont.entries.map { it.storageKey })
        assertEquals("default", AppFont.DEFAULT_KEY)
        for (font in AppFont.entries) {
            assertEquals(font, AppFont.fromKey(font.storageKey))
        }
    }

    @Test
    fun unknownOrMissingFontKeyFallsBackToPlatformDefault() {
        assertEquals(AppFont.DEFAULT, AppFont.fromKey(null))
        assertEquals(AppFont.DEFAULT, AppFont.fromKey(""))
        assertEquals(AppFont.DEFAULT, AppFont.fromKey("comic_sans"))
        assertEquals(AppFont.DEFAULT, AppFont.fromKey("INTER"))
        for (font in AppFont.entries) {
            assertEquals(font === AppFont.DEFAULT, font.isSystemDefault)
        }
    }

    @Test
    fun everyBundledFontDeclaresRegularAndBoldFaces() {
        for (font in AppFont.entries) {
            if (font.isSystemDefault) {
                assertNull(font.regularRes)
                assertNull(font.boldRes)
            } else {
                assertNotNull("regular face for " + font.name, font.regularRes)
                assertNotNull("bold face for " + font.name, font.boldRes)
                assertTrue(font.regularRes != 0)
                assertTrue(font.boldRes != 0)
                assertTrue(font.displayName.isNullOrBlank().not())
            }
        }
    }

    @Test
    fun rememberFontFamilyIsNullForDefaultAndCjkLocales() {
        var capturedDefault: FontFamily? = FontFamily.Default
        var capturedLatin: FontFamily? = null
        var capturedCjk: FontFamily? = FontFamily.Default
        composeTestRule.setContent {
            capturedDefault = AppFont.DEFAULT.rememberFontFamily()
            capturedLatin = AppFont.INTER.rememberFontFamily()
            val base = LocalConfiguration.current
            val japanese = Configuration(base).apply { setLocale(Locale.JAPANESE) }
            CompositionLocalProvider(LocalConfiguration provides japanese) {
                capturedCjk = AppFont.INTER.rememberFontFamily()
            }
            androidx.compose.material3.Text("font probe")
        }
        composeTestRule.waitForIdle()
        assertNull("platform default has no bundled family", capturedDefault)
        assertNotNull("latin locale gets the bundled Inter family", capturedLatin)
        assertNull("CJK locales keep the platform CJK faces", capturedCjk)
        composeTestRule.onNodeWithText("font probe").assertExists()
    }

    @Test
    fun contrastRatioMathIsExactAtTheExtremes() {
        assertEquals(21f, contrastRatio(Color.White, Color.Black), 0.01f)
        assertEquals(21f, contrastRatio(Color.Black, Color.White), 0.01f)
        assertEquals(1f, contrastRatio(Color(0xFF58A6FF), Color(0xFF58A6FF)), 0.0001f)
        assertTrue(AccentColors.MIN_CONTRAST > 0f)
    }

    @Test
    fun adjustedAccentsMeetTheFullMinimumAgainstEverySurface() {
        // No fudge factor: the production adjustment loop only exits once every
        // target clears MIN_CONTRAST, so every pairing must clear it exactly.
        val candidates = AccentColors.presets.map { AccentColors.parseHex(it.hex)!! } +
            listOf(Color.White, Color.Black, Color(0xFF123456), Color(0xFF00FF00))
        for (mode in ThemeMode.entries) {
            val base = AppPalettes.forMode(mode)
            val targets = listOf(base.onAccent, base.background, base.surface, base.surfaceVariant)
            for (color in candidates) {
                val adjusted = AppPalettes.forMode(mode, color).accentPrimary
                for (target in targets) {
                    val ratio = contrastRatio(adjusted, target)
                    assertTrue(
                        mode.toString() + " " + AccentColors.toHex(color) +
                            " adjusted " + AccentColors.toHex(adjusted) +
                            " vs target was " + ratio,
                        ratio >= AccentColors.MIN_CONTRAST
                    )
                }
            }
        }
    }

    @Test
    fun adjustForThemeResultClearsAllTargetsDirectly() {
        for (mode in ThemeMode.entries) {
            val palette = AppPalettes.forMode(mode)
            val adjusted = AccentColors.adjustForTheme(Color(0xFFD6B43D), palette)
            assertTrue(contrastRatio(adjusted, palette.surface) >= AccentColors.MIN_CONTRAST)
            assertTrue(contrastRatio(adjusted, palette.onAccent) >= AccentColors.MIN_CONTRAST)
        }
    }
}
