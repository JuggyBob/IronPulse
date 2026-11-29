/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * New standalone code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.widget

import com.example.data.model.Weekday
import java.util.Locale

/**
 * The single locale seam for widget display text.
 *
 * Interim behaviour: [currentLocale] follows `Locale.getDefault()`. When the app persists a
 * per-app language, only this function needs to change to read that preference; every widget
 * weekday label and initial goes through here, so no English weekday name or first letter is
 * hardcoded in the widget code. [localizedWeekday] accepts an explicit locale so tests (and a
 * future injected locale) can verify non-English output without mutating the JVM default.
 */
internal object WidgetLocaleFormatting {

    fun currentLocale(): Locale = Locale.getDefault()

    /** A locale-aware weekday name, via the app's existing shared Weekday helper. */
    fun localizedWeekday(weekday: Int, locale: Locale = currentLocale()): String =
        Weekday.localisedName(weekday, locale)

    /**
     * The first user-perceivable character of a label.
     *
     * Code-point based rather than `take(1)`: a single UTF-16 char would split a supplementary
     * character. The label itself is already localized, so this never bakes in an English initial.
     */
    fun initial(label: String): String {
        val trimmed = label.trim()
        if (trimmed.isEmpty()) return ""
        return String(Character.toChars(trimmed.codePointAt(0)))
    }

    /** Locale-aware initial for a profile name (uppercase is a no-op for scripts without case). */
    fun upperInitial(name: String): String =
        initial(name).uppercase(currentLocale())
}
