/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example

import com.example.data.locale.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/** The language model itself: exactly eight choices, stable tags, English default. */
class AppLanguageTest {

    @Test
    fun `there are exactly the eight mission languages`() {
        assertEquals(8, AppLanguage.entries.size)
        assertEquals(
            listOf("en", "de", "fr", "it", "zh-CN", "ja", "pt-BR", "es"),
            AppLanguage.entries.map { it.tag }
        )
    }

    @Test
    fun `every tag parses back to its own language`() {
        AppLanguage.entries.forEach { language ->
            assertEquals(language, AppLanguage.fromTag(language.tag))
            assertEquals(language.tag, AppLanguage.fromTag(language.tag).tag)
        }
    }

    @Test
    fun `missing unknown and malformed tags resolve to English`() {
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag(null))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag(""))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("   "))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("klingon"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("not a tag!!"))
        assertEquals(AppLanguage.DEFAULT_TAG, AppLanguage.ENGLISH.tag)
        assertEquals(AppLanguage.ENGLISH, AppLanguage.DEFAULT)
    }

    @Test
    fun `common locale aliases still resolve to the intended language`() {
        assertEquals(AppLanguage.SIMPLIFIED_CHINESE, AppLanguage.fromTag("zh-Hans-CN"))
        assertEquals(AppLanguage.SIMPLIFIED_CHINESE, AppLanguage.fromTag("zh"))
        assertEquals(AppLanguage.PORTUGUESE_BRAZIL, AppLanguage.fromTag("pt"))
        assertEquals(AppLanguage.GERMAN, AppLanguage.fromTag("de-DE"))
        assertEquals(AppLanguage.SPANISH, AppLanguage.fromTag("es-ES"))
    }

    @Test
    fun `native names and flags are present and unique`() {
        assertTrue(AppLanguage.entries.all { it.nativeName.isNotBlank() })
        assertTrue(AppLanguage.entries.all { it.flagEmoji.isNotBlank() })
        assertEquals(
            AppLanguage.entries.size,
            AppLanguage.entries.map { it.nativeName }.distinct().size
        )
        assertEquals("简体中文", AppLanguage.SIMPLIFIED_CHINESE.nativeName)
        assertEquals("日本語", AppLanguage.JAPANESE.nativeName)
        assertEquals("Português (Brasil)", AppLanguage.PORTUGUESE_BRAZIL.nativeName)
    }

    @Test
    fun `parsing does not depend on the process default locale`() {
        val original = Locale.getDefault()
        try {
            Locale.setDefault(Locale("tr", "TR"))
            assertEquals(AppLanguage.ITALIAN, AppLanguage.fromTag("it"))
            assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("en"))
            assertEquals(AppLanguage.SIMPLIFIED_CHINESE, AppLanguage.fromTag("zh-CN"))
        } finally {
            Locale.setDefault(original)
        }
    }
}
