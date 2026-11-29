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
        val baselines = mutableListOf<Float>()
        var y = startY + rowPadding
        repeat(lineCount) {
            baselines += tableCellBaseline(y, lineHeight)
            y += lineHeight
        }
        assertEquals(startY + rowPadding + lineHeight - 1f, baselines.first(), 0.0001f)
        for (i in 1 until baselines.size) {
            assertEquals(lineHeight, baselines[i] - baselines[i - 1], 0.0001f)
        }
    }

    @Test
    fun `last baseline stays inside the row height`() {
        val rowHeight = lineCount * lineHeight + rowPadding * 2
        var y = startY + rowPadding
        var lastBaseline = 0f
        repeat(lineCount) {
            lastBaseline = tableCellBaseline(y, lineHeight)
            y += lineHeight
        }
        y += rowPadding
        assertEquals(startY + rowHeight, y, 0.0001f)
        assertTrue(lastBaseline < startY + rowHeight)

        // The old index-multiplied formula advanced y AND multiplied the offset, pushing the
        // last line far below the row and into the following row.
        var buggyY = startY + rowPadding
        var buggyLastBaseline = 0f
        repeat(lineCount) { index ->
            buggyLastBaseline = buggyY + lineHeight * (index + 1) - 1f
            buggyY += lineHeight
        }
        assertTrue(buggyLastBaseline > startY + rowHeight)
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
    }
}
