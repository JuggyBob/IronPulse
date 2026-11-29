package com.example

import org.junit.rules.ExternalResource
import java.util.Locale

/**
 * Locale pin for the Roborazzi screenshot suites.
 *
 * The committed PNGs are the English baseline. While app strings are externalized and translated,
 * both the JVM default locale and Robolectric's resource configuration are forced to `en-US` so
 * those goldens stay stable. Per-locale goldens are recorded explicitly in a later task (Roborazzi
 * record mode under a deliberately pinned locale); they are never regenerated automatically here.
 */
object ScreenshotLocale {
    /**
     * Robolectric requires the locale qualifier to come first in `@Config(qualifiers = ...)`.
     * Concatenate this prefix with a device qualifier, e.g.
     * `ScreenshotLocale.QUALIFIER_PREFIX + RobolectricDeviceQualifiers.Pixel8`.
     */
    const val QUALIFIER_PREFIX = "en-rUS-"

    val locale: Locale = Locale.US
}

/**
 * Shared `@Rule` for the screenshot suites: pins [ScreenshotLocale.locale] before each test and
 * restores the previous default afterwards, following the try/finally precedent in
 * [WeightConversionTest]. Using a rule keeps every suite on one line of setup.
 */
class EnUsLocaleRule : ExternalResource() {
    private var previous: Locale = ScreenshotLocale.locale

    override fun before() {
        previous = Locale.getDefault()
        Locale.setDefault(ScreenshotLocale.locale)
    }

    override fun after() {
        Locale.setDefault(previous)
    }
}
