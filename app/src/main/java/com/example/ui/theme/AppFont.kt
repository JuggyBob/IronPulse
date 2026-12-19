package com.example.ui.theme

import androidx.annotation.FontRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import com.example.R

/**
 * The app typefaces offered under Settings > Appearance.
 *
 * [storageKey] is deliberately independent of the enum name and of the display name: renaming a
 * family or reordering the list must never change the font an existing athlete sees. [DEFAULT] is a
 * sentinel for the platform's own font behaviour, so an install that never touches Settings keeps
 * exactly the typography it had before this feature existed.
 *
 * Each bundled family has a real static Regular (400) and Bold (700) TTF under `res/font`. The
 * source masters and their OFL texts are indexed in `docs/i18n/FONT_LICENSES.md`; family names are
 * brand names and are intentionally left untranslated in every locale.
 */
enum class AppFont(
    val storageKey: String,
    val displayName: String?,
    @FontRes val regularRes: Int?,
    @FontRes val boldRes: Int?
) {
    DEFAULT(storageKey = "default", displayName = null, regularRes = null, boldRes = null),

    JETBRAINS_MONO(
        storageKey = "jetbrains_mono",
        displayName = "JetBrains Mono",
        regularRes = R.font.jetbrains_mono_regular,
        boldRes = R.font.jetbrains_mono_bold
    ),
    INTER(
        storageKey = "inter",
        displayName = "Inter",
        regularRes = R.font.inter_regular,
        boldRes = R.font.inter_bold
    ),
    LATO(
        storageKey = "lato",
        displayName = "Lato",
        regularRes = R.font.lato_regular,
        boldRes = R.font.lato_bold
    ),
    OPEN_SANS(
        storageKey = "open_sans",
        displayName = "Open Sans",
        regularRes = R.font.open_sans_regular,
        boldRes = R.font.open_sans_bold
    ),
    MONTSERRAT(
        storageKey = "montserrat",
        displayName = "Montserrat",
        regularRes = R.font.montserrat_regular,
        boldRes = R.font.montserrat_bold
    ),
    POPPINS(
        storageKey = "poppins",
        displayName = "Poppins",
        regularRes = R.font.poppins_regular,
        boldRes = R.font.poppins_bold
    ),
    NUNITO_SANS(
        storageKey = "nunito_sans",
        displayName = "Nunito Sans",
        regularRes = R.font.nunito_sans_regular,
        boldRes = R.font.nunito_sans_bold
    ),
    SOURCE_SANS_3(
        storageKey = "source_sans_3",
        displayName = "Source Sans 3",
        regularRes = R.font.source_sans_3_regular,
        boldRes = R.font.source_sans_3_bold
    ),
    WORK_SANS(
        storageKey = "work_sans",
        displayName = "Work Sans",
        regularRes = R.font.work_sans_regular,
        boldRes = R.font.work_sans_bold
    ),
    PLAYFAIR_DISPLAY(
        storageKey = "playfair_display",
        displayName = "Playfair Display",
        regularRes = R.font.playfair_display_regular,
        boldRes = R.font.playfair_display_bold
    ),
    FIRA_CODE(
        storageKey = "fira_code",
        displayName = "Fira Code",
        regularRes = R.font.fira_code_regular,
        boldRes = R.font.fira_code_bold
    );

    /** True when this entry uses the platform font instead of a bundled family. */
    val isSystemDefault: Boolean
        get() = this === DEFAULT

    companion object {
        const val DEFAULT_KEY = "default"

        /** Unknown or missing values fall back to the original platform font. */
        fun fromKey(raw: String?): AppFont =
            values().firstOrNull { it.storageKey == raw } ?: DEFAULT
    }
}

/**
 * Languages whose script no bundled family covers (35-001): the platform font, with its
 * matching CJK faces, must render the UI there instead of a Latin-only bundled face.
 */
private val CJK_FALLBACK_LANGUAGES = setOf("ja", "zh", "ko")

/**
 * Resolves the bundled family for a selection, or null for [AppFont.DEFAULT].
 *
 * Constructed in a composable and remembered so font resources are only loaded once per selection.
 * Returning null for the sentinel - and for the CJK locales above (35-001) - keeps
 * FontFamily.Default (and therefore the platform's own scaling and fallback behaviour) in
 * charge, so Japanese/Chinese/Korean text gets a system CJK-capable face rather than missing
 * glyphs in a bundled Latin face.
 */
@Composable
fun AppFont.rememberFontFamily(): FontFamily? {
    val language = LocalConfiguration.current.locales.get(0)?.language
    return remember(this, language) {
        val regular = regularRes
        val bold = boldRes
        if (regular == null || bold == null ||
            (language != null && language in CJK_FALLBACK_LANGUAGES)
        ) {
            null
        } else {
            // 35-004 (partial): only Regular/Bold files exist, so intermediate weights are
            // registered against the nearest real face. This makes Medium/SemiBold/ExtraBold
            // resolution deterministic instead of resolver-dependent; true faces would
            // need additional bundled files.
            FontFamily(
                Font(regular, FontWeight.Normal),
                Font(regular, FontWeight.Medium),
                Font(bold, FontWeight.SemiBold),
                Font(bold, FontWeight.Bold),
                Font(bold, FontWeight.ExtraBold)
            )
        }
    }
}
