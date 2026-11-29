package com.example.data.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-JVM tests for the PDF layout helper: text width is simulated by [measure], so these run
 * without Robolectric or any device font and never depend on platform font metrics.
 */
class PdfTextWrappingTest {

    /** BMP character = 10 units, whitespace = 5, supplementary (surrogate pair) = 20. */
    private val measure: (String) -> Float = { text ->
        var sum = 0f
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            sum += when {
                Character.isWhitespace(cp) -> 5f
                cp > 0xFFFF -> 20f
                else -> 10f
            }
            i += Character.charCount(cp)
        }
        sum
    }

    private fun assertFits(lines: List<String>, width: Float) {
        lines.forEach { assertTrue("'$it' measures more than $width", measure(it) <= width) }
    }

    @Test
    fun `long single token is split at character boundaries`() {
        val text = "A".repeat(10)
        val lines = wrapText(text, 30f, measure)
        assertEquals(listOf("AAA", "AAA", "AAA", "A"), lines)
        assertFits(lines, 30f)
        assertEquals(text, lines.joinToString(""))
    }

    @Test
    fun `CJK sentence without spaces is wrapped and fully preserved`() {
        val text = "筋力トレーニングの説明文を日本語で折り返す確認"
        val lines = wrapText(text, 50f, measure)
        assertTrue(lines.size > 1)
        assertFits(lines, 50f)
        assertEquals(text, lines.joinToString(""))
    }

    @Test
    fun `surrogate pairs are never split across lines`() {
        val text = "AB\uD83D\uDE00CD"
        val lines = wrapText(text, 30f, measure)
        assertEquals(listOf("AB", "\uD83D\uDE00C", "D"), lines)
        assertEquals(text, lines.joinToString(""))
        assertFits(lines, 30f)
        lines.forEach { line ->
            assertTrue(line.isNotEmpty())
            assertTrue(!Character.isHighSurrogate(line.last()))
            assertTrue(!Character.isLowSurrogate(line.first()))
        }
    }

    @Test
    fun `word wrapping is preferred when words fit`() {
        val lines = wrapText("one two three four", 70f, measure)
        assertEquals("one two", lines.first())
        assertEquals("one two three four", lines.joinToString(" "))
        assertFits(lines, 70f)
    }

    @Test
    fun `long word flushes current line before being split`() {
        val lines = wrapText("hi " + "A".repeat(10), 30f, measure)
        assertEquals(listOf("hi", "AAA", "AAA", "AAA", "A"), lines)
        assertFits(lines, 30f)
    }

    @Test
    fun `ideographic space acts as a word separator`() {
        assertEquals(listOf("短い", "説明"), wrapText("短い\u3000説明", 30f, measure))
    }

    @Test
    fun `non-breaking space is breakable when the column is narrow`() {
        assertEquals(listOf("AB", "CD"), wrapText("AB\u00A0CD", 30f, measure))
    }

    @Test
    fun `blank text yields one empty line`() {
        assertEquals(listOf(""), wrapText("  \u3000 ", 30f, measure))
    }

    @Test
    fun `single glyph wider than the column still makes progress`() {
        val lines = wrapText("\uD83D\uDE00A", 15f, measure)
        assertEquals(listOf("\uD83D\uDE00", "A"), lines)
        assertEquals("\uD83D\uDE00A", lines.joinToString(""))
    }
}
