package com.example

import com.example.data.export.CsvWriter
import com.example.data.export.ExportDocument
import com.example.data.export.ExportTable
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvWriterTest {

    @Test
    fun `csv escapes commas quotes and newlines and blocks formulas`() {
        val doc = ExportDocument(
            title = "Test",
            tables = listOf(
                ExportTable(
                    name = "Rows",
                    columns = listOf("Name", "Note", "Value"),
                    rows = listOf(
                        listOf("Bench, Press", "He said \"go\"", "0"),
                        listOf("=cmd()", "line\nbreak", "")
                    )
                )
            )
        )
        val csv = CsvWriter.write(doc)
        assertTrue(csv.contains("\"Bench, Press\""))
        assertTrue(csv.contains("\"He said \"\"go\"\"\""))
        assertTrue(csv.contains("'=cmd()"))
        assertTrue(csv.contains("\"line\nbreak\""))
    }

    @Test
    fun `csv blocks formulas hidden behind control characters`() {
        val doc = ExportDocument(
            title = "Test",
            tables = listOf(
                ExportTable(
                    name = "Rows",
                    columns = listOf("A", "B", "C"),
                    rows = listOf(
                        listOf("\u0000=1+1", "\u001B@SUM(A1)", "\t=1+1")
                    )
                )
            )
        )
        val csv = CsvWriter.write(doc)
        assertTrue(csv.contains("'\u0000=1+1"))
        assertTrue(csv.contains("'\u001B@SUM(A1)"))
        assertTrue(csv.contains("'\t=1+1"))
    }

    @Test
    fun `csv prefixes every formula marker branch in data cells`() {
        // Production formulaSafe trims whitespace/control prefixes, then apostrophe-prefixes
        // any cell whose remainder starts with =, +, - or @. Each branch is asserted on its
        // own row so a dropped branch fails exactly one expectation.
        val doc = ExportDocument(
            title = "Test",
            tables = listOf(
                ExportTable(
                    name = "Rows",
                    columns = listOf("A", "B", "C", "D", "E"),
                    rows = listOf(listOf("+cmd", "-code", "@SUM(A1)", " =cmd", "\u007F=cmd"))
                )
            )
        )
        val csv = CsvWriter.write(doc)
        assertTrue(csv.contains("'+cmd"))
        assertTrue(csv.contains("'-code"))
        assertTrue(csv.contains("'@SUM(A1)"))
        assertTrue(csv.contains("' =cmd"))
        assertTrue(csv.contains("'\u007F=cmd"))
    }

    @Test
    fun `csv protects title subtitle table name and header cells too`() {
        val doc = ExportDocument(
            title = "=Title",
            subtitle = "@Subtitle",
            tables = listOf(
                ExportTable(
                    name = "+Sheet",
                    columns = listOf("-H1", "=H2"),
                    rows = listOf(listOf("x", "y"))
                )
            )
        )
        val csv = CsvWriter.write(doc)
        assertTrue(csv.contains("'=Title\r\n"))
        assertTrue(csv.contains("'@Subtitle\r\n"))
        assertTrue(csv.contains("'+Sheet\r\n"))
        assertTrue(csv.contains("'-H1,'=H2\r\n"))
    }

    @Test
    fun `csv output is exact for a minimal document`() {
        val doc = ExportDocument(
            title = "T",
            tables = listOf(
                ExportTable(
                    name = "Rows",
                    columns = listOf("A", "B"),
                    rows = listOf(listOf("=1+1", "x"))
                )
            )
        )
        // BOM, title line, blank separator line (no subtitle), table name, header, row.
        org.junit.Assert.assertEquals("\uFEFFT\r\n\r\nRows\r\nA,B\r\n'=1+1,x\r\n", CsvWriter.write(doc))
    }

    @Test
    fun `csv empty document is just the bom and title lines`() {
        val doc = ExportDocument(title = "Empty")
        org.junit.Assert.assertEquals("\uFEFFEmpty\r\n\r\n", CsvWriter.write(doc))
    }

    @Test
    fun `csv quoting covers carriage returns and edge spaces`() {
        val doc = ExportDocument(
            title = "Test",
            subtitle = " Sub",
            tables = listOf(
                ExportTable(
                    name = "Rows",
                    columns = listOf("A"),
                    rows = listOf(listOf("a\rb"), listOf("trail "))
                )
            )
        )
        val csv = CsvWriter.write(doc)
        assertTrue(csv.contains("\" Sub\"\r\n"))
        assertTrue(csv.contains("\"a\rb\"\r\n"))
        assertTrue(csv.contains("\"trail \"\r\n"))
    }

    @Test
    fun `csv distinguishes null from zero and honours the delimiter`() {
        val doc = ExportDocument(
            title = "Test",
            tables = listOf(
                ExportTable(
                    name = "Rows",
                    columns = listOf("A", "B", "C"),
                    rows = listOf(listOf(null, "0", ""))
                )
            )
        )
        assertTrue(CsvWriter.write(doc).contains("A,B,C\r\n,0,\r\n"))

        val semicolon = ExportDocument(
            title = "Test",
            tables = listOf(
                ExportTable(
                    name = "Rows",
                    columns = listOf("A", "B"),
                    rows = listOf(listOf("a;b", "a,b"))
                )
            )
        )
        assertTrue(CsvWriter.write(semicolon, ';').contains("\"a;b\";a,b\r\n"))
    }
}
