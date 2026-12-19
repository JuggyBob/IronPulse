package com.example.data.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure-JVM regression tests for the table row's vertical advance. */
class PdfTableLayoutTest {
    private val lineHeight = 11.5f
    private val rowPadding = 3f
    private val startY = 100f
    private val lineCount = 6

    @Test
    fun `cell baselines advance exactly one line height`() {
        // Concrete expected baselines for the production tableCellBaseline: the caller adds
        // the top padding once, then advances y by one lineHeight per line.
        val baselines = mutableListOf<Float>()
        var y = startY + rowPadding
        repeat(lineCount) {
            baselines += tableCellBaseline(y, lineHeight)
            y += lineHeight
        }
        assertEquals(
            listOf(113.5f, 125f, 136.5f, 148f, 159.5f, 171f),
            baselines
        )
        for (i in 1 until baselines.size) {
            assertEquals(lineHeight, baselines[i] - baselines[i - 1], 0.0001f)
        }
    }

    @Test
    fun `last baseline stays inside the row height`() {
        // The row is exactly lineCount lines plus top and bottom padding.
        val rowHeight = lineCount * lineHeight + rowPadding * 2
        assertEquals(175f, startY + rowHeight, 0.0001f)
        var y = startY + rowPadding
        var lastBaseline = 0f
        repeat(lineCount) {
            lastBaseline = tableCellBaseline(y, lineHeight)
            y += lineHeight
        }
        y += rowPadding
        assertEquals(startY + rowHeight, y, 0.0001f)
        // Exact production value, inside the reserved row: 171 < 175. (The previous version
        // additionally asserted a property of a hardcoded "buggy" formula written in the
        // test itself, which no production change could ever break.)
        assertEquals(171f, lastBaseline, 0.0001f)
        assertTrue(lastBaseline < startY + rowHeight)
    }

    @Test
    fun `page reset uses the same constant baseline offset`() {
        val resetY = 60f
        assertEquals(
            tableCellBaseline(startY, lineHeight) - startY,
            tableCellBaseline(resetY, lineHeight) - resetY,
            0.0001f
        )
        // After a mid-row page break the top gap is restored before the continued line is drawn.
        assertEquals(
            resetY + rowPadding + lineHeight - 1f,
            tableCellBaseline(resetY + rowPadding, lineHeight),
            0.0001f
        )
        assertEquals(73.5f, tableCellBaseline(resetY + rowPadding, lineHeight), 0.0001f)
    }
}