package com.example

import com.example.data.export.CsvWriter
import com.example.data.export.ExportDocument
import com.example.data.export.ExportTable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.Locale

/**
 * F6a additions for 20-008 (writer slice): UTF-8 BOM, locale delimiter choice
 * and delimiter-aware quoting. The controller-level hold/distance columns and
 * save-state flow need a repository-backed build and are specified as blocked
 * in the cluster result.
 */
class ExportWriterFixTest {

    private fun document() = ExportDocument(
        title = "Workouts",
        tables = listOf(
            ExportTable(
                name = "Rows",
                columns = listOf("Hold", "Distance"),
                rows = listOf(listOf("60s", "5 km"), listOf(null, "0"))
            )
        )
    )

    @Test
    fun csvStartsWithUtf8Bom() {
        val csv = CsvWriter.write(document())
        assertEquals("first char must be the BOM", '\uFEFF', csv.first())
    }

    @Test
    fun streamingWriteAlsoStartsWithBomBytes() {
        val out = ByteArrayOutputStream()
        CsvWriter.writeTo(document(), out)
        val bytes = out.toByteArray()
        assertEquals(0xEF.toByte(), bytes[0])
        assertEquals(0xBB.toByte(), bytes[1])
        assertEquals(0xBF.toByte(), bytes[2])
    }

    @Test
    fun delimiterFollowsDecimalSeparatorLocale() {
        assertEquals(',', CsvWriter.delimiterFor(Locale.US))
        assertEquals(';', CsvWriter.delimiterFor(Locale.GERMAN))
        assertEquals(';', CsvWriter.delimiterFor(Locale.FRANCE))
    }

    @Test
    fun semicolonActiveCsvQuotesSemicolonsButNotCommas() {
        val doc = ExportDocument(
            title = "T",
            tables = listOf(
                ExportTable(
                    name = "Rows",
                    columns = listOf("A", "B"),
                    rows = listOf(listOf("a;b", "a,b"))
                )
            )
        )
        val csv = CsvWriter.write(doc, delimiter = ';')
        assertTrue(csv.contains("\"a;b\";a,b"))
    }

    @Test
    fun nullCellIsEmptyAndZeroCellIsZero() {
        val csv = CsvWriter.write(document())
        assertTrue("null stays empty, zero stays text: " + csv, csv.contains("\r\n,0\r\n"))
        assertTrue(csv.contains("60s"))
        assertTrue(csv.contains("5 km"))
    }

    @Test
    fun holdAndDistanceTextPassesThroughUnchanged() {
        val csv = CsvWriter.write(document())
        assertTrue(csv.contains("Hold,Distance"))
        assertTrue(csv.contains("60s,5 km"))
    }
}
