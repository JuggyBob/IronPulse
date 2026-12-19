/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * New standalone code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.widget

import android.content.Context
import com.example.data.locale.AppLanguage
import com.example.data.locale.AppLocale
import com.example.data.model.Weekday
import java.util.Locale

/**
 * The single locale seam for widget display text.
 *
 * The persisted per-app language is authoritative: [currentLocale] overloads taking a
 * [Context] and [localizedContext] read it (blocking, the pattern used at cold start), so a
 * widget/receiver process started cold does not fall back to the system locale on pre-33
 * devices. Only this seam reads the preference; every widget weekday label and initial goes
 * through here, so no English weekday name or first letter is hardcoded in the widget code.
 * [localizedWeekday] accepts an explicit locale so tests (and a future injected locale) can
 * verify non-English output without mutating the JVM default.
 */
internal object WidgetLocaleFormatting {

    fun currentLocale(): Locale = Locale.getDefault()

    /** The persisted app language, adopting a platform (API 33+) choice when none is stored. */
    fun persistedLanguage(context: Context): AppLanguage {
        val tag = AppLocale.persistedTagBlocking(context)
        return if (tag.isBlank()) {
            AppLocale.platformLanguage(context) ?: AppLanguage.DEFAULT
        } else {
            AppLanguage.fromTag(tag)
        }
    }

    fun currentLocale(context: Context): Locale = persistedLanguage(context).displayLocale

    /** A context whose resources use the persisted language, for cold widget/receiver processes. */
    fun localizedContext(context: Context): Context =
        AppLocale.wrap(context.applicationContext, persistedLanguage(context))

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
