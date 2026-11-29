package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle

/**
 * Material 3 typography with the selected app font applied to *every* style.
 *
 * MaterialTheme falls back to its own default styles for any style left out of [Typography], so the
 * fifteen styles below are copied explicitly from a fresh default instance and only their
 * `fontFamily` is changed. Sizes, weights, line heights and letter spacing stay untouched: the
 * platform's `sp` scaling (including an accessibility font scale of 2.0) keeps working exactly as
 * it did before, and [AppFont.DEFAULT] returns the stock typography unchanged.
 */
@Composable
fun appTypography(font: AppFont): Typography {
    // One composable call, always made, before the early return; safe across recompositions.
    val family = font.rememberFontFamily() ?: return Typography()
    val defaults = Typography()

    fun TextStyle.withAppFont(): TextStyle = copy(fontFamily = family)

    return Typography(
        displayLarge = defaults.displayLarge.withAppFont(),
        displayMedium = defaults.displayMedium.withAppFont(),
        displaySmall = defaults.displaySmall.withAppFont(),
        headlineLarge = defaults.headlineLarge.withAppFont(),
        headlineMedium = defaults.headlineMedium.withAppFont(),
        headlineSmall = defaults.headlineSmall.withAppFont(),
        titleLarge = defaults.titleLarge.withAppFont(),
        titleMedium = defaults.titleMedium.withAppFont(),
        titleSmall = defaults.titleSmall.withAppFont(),
        bodyLarge = defaults.bodyLarge.withAppFont(),
        bodyMedium = defaults.bodyMedium.withAppFont(),
        bodySmall = defaults.bodySmall.withAppFont(),
        labelLarge = defaults.labelLarge.withAppFont(),
        labelMedium = defaults.labelMedium.withAppFont(),
        labelSmall = defaults.labelSmall.withAppFont()
    )
}

/** Kept for callers that want the pure Material defaults without a font selection. */
val DefaultAppTypography: Typography = Typography()
