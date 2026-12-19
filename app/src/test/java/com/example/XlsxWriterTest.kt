package com.example

import com.example.data.export.ExportDocument
import com.example.data.export.ExportTable
import com.example.data.export.XlsxWriter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

class XlsxWriterTest {

    @Test
    fun `xlsx is a valid zip with workbook and inline cells`() {
        val doc = ExportDocument(
            title = "Test",
            tables = listOf(
                ExportTable(
                    name = "Routine",
                    columns = listOf("Exercise", "Sets"),
                    rows = listOf(listOf("Push-ups", "3"), listOf("Rows & Pulls", "4"))
                )
            )
        )
        val bytes = ByteArrayOutputStream().use { out ->
            XlsxWriter.write(doc, out)
            out.toByteArray()
        }
        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                entries[entry.name] = zip.readBytes().toString(Charsets.UTF_8)
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        assertTrue(entries.containsKey("[Content_Types].xml"))
        assertTrue(entries.containsKey("xl/workbook.xml"))
        assertTrue(entries.containsKey("xl/worksheets/sheet1.xml"))
        val sheet = entries.getValue("xl/worksheets/sheet1.xml")
        assertTrue(sheet.contains("Push-ups"))
        assertTrue(sheet.contains("Rows &amp; Pulls"))
        assertTrue(sheet.contains("<v>3</v>"))
    }

    @Test
    fun `xlsx replaces xml-illegal control characters`() {
        val doc = ExportDocument(
            title = "Test",
            tables = listOf(
                ExportTable(
                    name = "Rows",
                    columns = listOf("Name"),
                    rows = listOf(listOf("Bench\u0000Press"), listOf("\u0001"))
                )
            )
        )
        val bytes = ByteArrayOutputStream().use { out ->
            XlsxWriter.write(doc, out)
            out.toByteArray()
        }
        val xmlParts = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (entry.name.endsWith(".xml") || entry.name.endsWith(".rels")) {
                    xmlParts[entry.name] = zip.readBytes().toString(Charsets.UTF_8)
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        assertTrue(xmlParts.isNotEmpty())
        xmlParts.forEach { (name, xml) ->
            assertTrue("$name contains a raw NUL", !xml.contains('\u0000'))
            assertTrue("$name contains a raw SOH", !xml.contains('\u0001'))
            // Every XML part must still be well-formed after sanitising.
            javax.xml.parsers.DocumentBuilderFactory.newInstance()
                .newDocumentBuilder()
                .parse(org.xml.sax.InputSource(java.io.StringReader(xml)))
        }
    }

    private fun entriesOf(document: ExportDocument): Map<String, String> {
        val bytes = ByteArrayOutputStream().use { out ->
            XlsxWriter.write(document, out)
            out.toByteArray()
        }
        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                entries[entry.name] = zip.readBytes().toString(Charsets.UTF_8)
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        return entries
    }

    private fun assertWellFormedXml(xml: String) {
        javax.xml.parsers.DocumentBuilderFactory.newInstance()
            .newDocumentBuilder()
            .parse(org.xml.sax.InputSource(java.io.StringReader(xml)))
    }

    @Test
    fun `xlsx sanitises illegal sheet name characters and truncates to 31`() {
        val entries = entriesOf(
            ExportDocument(
                title = "Test",
                tables = listOf(
                    ExportTable(name = "A/B:C*D?E[F]G\\H", columns = listOf("V"), rows = emptyList()),
                    ExportTable(
                        name = "1234567890123456789012345678901234567890",
                        columns = listOf("V"),
                        rows = emptyList()
                    )
                )
            )
        )
        val workbook = entries.getValue("xl/workbook.xml")
        assertWellFormedXml(workbook)
        // Every Excel-illegal character ([ ] / \ ? * :) becomes a space.
        assertTrue(workbook.contains("name=\"A B C D E F G H\""))
        // Excel caps sheet names at 31 characters; the 40-character name is truncated.
        assertTrue(workbook.contains("name=\"1234567890123456789012345678901\""))
        assertTrue(!workbook.contains("12345678901234567890123456789012"))
    }

    @Test
    fun `xlsx falls back to a default sheet name when the name is all illegal characters`() {
        val entries = entriesOf(
            ExportDocument(
                title = "Test",
                tables = listOf(ExportTable(name = "///", columns = listOf("V"), rows = emptyList()))
            )
        )
        val workbook = entries.getValue("xl/workbook.xml")
        assertWellFormedXml(workbook)
        // DisplayText.ForExportTests supplies the fallback text; truncation to 31 applies.
        assertTrue(workbook.contains("name=\"The export could not be prepare\""))
    }

    @Test
    fun `xlsx writes one sheet per table`() {
        val entries = entriesOf(
            ExportDocument(
                title = "Test",
                tables = listOf(
                    ExportTable(name = "One", columns = listOf("V"), rows = listOf(listOf("a"))),
                    ExportTable(name = "Two", columns = listOf("V"), rows = listOf(listOf("b")))
                )
            )
        )
        val workbook = entries.getValue("xl/workbook.xml")
        assertEquals(2, workbook.split("<sheet ").size - 1)
        assertTrue(workbook.contains("name=\"One\""))
        assertTrue(workbook.contains("name=\"Two\""))
        assertTrue(entries.containsKey("xl/worksheets/sheet1.xml"))
        assertTrue(entries.containsKey("xl/worksheets/sheet2.xml"))
        assertTrue(entries.getValue("[Content_Types].xml").contains("worksheets/sheet2.xml"))
        assertTrue(entries.getValue("xl/worksheets/sheet2.xml").contains(">b</t>"))
    }

    @Test
    fun `xlsx numeric coercion follows the plain number pattern only`() {
        val entries = entriesOf(
            ExportDocument(
                title = "Test",
                tables = listOf(
                    ExportTable(
                        name = "Nums",
                        columns = listOf("V"),
                        rows = listOf(
                            listOf("007"), listOf("+5"), listOf("1e5"), listOf(" 5"),
                            listOf("-3.5"), listOf("5."), listOf(".5"), listOf("=1+1")
                        )
                    )
                )
            )
        )
        val sheet = entries.getValue("xl/worksheets/sheet1.xml")
        // matches -?\d+(\.\d+)? -> numeric cells, leading zeros and all.
        assertTrue(sheet.contains("<v>007</v>"))
        assertTrue(sheet.contains("<v>-3.5</v>"))
        // Everything else stays an inline string, formulas included: no <f> element is
        // ever emitted, so a cell can never become an executable spreadsheet formula.
        listOf("+5", "1e5", " 5", "5.", ".5", "=1+1").forEach { value ->
            assertTrue(
                "$value must be an inline string",
                sheet.contains("t=\"inlineStr\"><is><t xml:space=\"preserve\">$value</t>")
            )
        }
        assertTrue(!sheet.contains("<f>"))
        assertWellFormedXml(sheet)
    }

    @Test
    fun `xlsx keeps DEL characters that are valid in xml`() {
        // Production xml() only replaces the XML-1.0-illegal control range; 0x7F is valid
        // XML and must survive untouched, with the part still well-formed.
        val entries = entriesOf(
            ExportDocument(
                title = "Test",
                tables = listOf(
                    ExportTable(name = "Rows", columns = listOf("V"), rows = listOf(listOf("A\u007FB")))
                )
            )
        )
        val sheet = entries.getValue("xl/worksheets/sheet1.xml")
        assertTrue(sheet.contains("A\u007FB"))
        assertWellFormedXml(sheet)
    }
}
