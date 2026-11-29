/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.data.locale

import java.util.Locale

/**
 * The languages IronPulse offers, and nothing else.
 *
 * [tag] is the stable BCP-47 value written to the preferences DataStore and handed to the
 * platform locale APIs. It is never an ordinal: adding a language in the future must not silently
 * change an existing athlete's choice. [nativeName] and [flagEmoji] are written in the language
 * itself so the selector stays recognizable whatever the app's current language is; they are
 * deliberately not string resources and must not be translated.
 *
 * English is the default. There is no "follow system" entry in the selector: the persisted tag is
 * the single source of truth, and an unset key resolves to English rather than to whatever locale
 * the device happens to have.
 */
enum class AppLanguage(
    val tag: String,
    val nativeName: String,
    val flagEmoji: String,
    val displayLocale: Locale
) {
    ENGLISH("en", "English", "🇺🇸", Locale.US),
    GERMAN("de", "Deutsch", "🇩🇪", Locale("de")),
    FRENCH("fr", "Français", "🇫🇷", Locale("fr")),
    ITALIAN("it", "Italiano", "🇮🇹", Locale("it")),
    SIMPLIFIED_CHINESE("zh-CN", "简体中文", "🇨🇳", Locale.SIMPLIFIED_CHINESE),
    JAPANESE("ja", "日本語", "🇯🇵", Locale.JAPANESE),
    PORTUGUESE_BRAZIL("pt-BR", "Português (Brasil)", "🇧🇷", Locale("pt", "BR")),
    SPANISH("es", "Español", "🇪🇸", Locale("es"));

    /** Flag plus native name, as shown in the selector. */
    val label: String get() = "$flagEmoji $nativeName"

    companion object {
        val DEFAULT: AppLanguage = ENGLISH
        const val DEFAULT_TAG = "en"

        /**
         * Turns a stored or platform tag into a supported language.
         *
         * Unknown, blank or malformed values fall back to English instead of throwing: a corrupt
         * preference must never stop the app from starting. Matching is done against the canonical
         * tag first and then against language/region, so common aliases such as `zh-Hans-CN` and
         * `pt` still resolve to the right choice.
         */
        fun fromTag(raw: String?): AppLanguage {
            if (raw.isNullOrBlank()) return DEFAULT
            val trimmed = raw.trim()
            val normalized = runCatching { Locale.forLanguageTag(trimmed).toLanguageTag() }
                .getOrDefault("")
            entries.firstOrNull { it.tag.equals(normalized, ignoreCase = true) }?.let { return it }
            val locale = runCatching { Locale.forLanguageTag(trimmed) }.getOrNull()
            return fromLocale(locale) ?: DEFAULT
        }

        /** Best-effort match for a locale reported by Android; null when the locale is unusable. */
        fun fromLocale(locale: Locale?): AppLanguage? {
            if (locale == null) return null
            val language = runCatching { locale.language.lowercase(Locale.ROOT) }.getOrNull()
                ?: return null
            val region = runCatching { locale.country.uppercase(Locale.ROOT) }.getOrNull().orEmpty()
            val script = runCatching { locale.script }.getOrNull().orEmpty()
            return when {
                language == "zh" && (region == "CN" || region.isEmpty() ||
                    script.equals("Hans", ignoreCase = true)) -> SIMPLIFIED_CHINESE
                language == "pt" && (region == "BR" || region.isEmpty()) -> PORTUGUESE_BRAZIL
                else -> entries.firstOrNull {
                    it.displayLocale.language.equals(language, ignoreCase = true)
                }
            }
        }
    }
}
