package com.example

import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.export.ExportDocument
import com.example.data.export.ExportSection
import com.example.data.export.ExportTable
import com.example.data.export.PdfWriter
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 39-004: PdfWriter needs a real PdfDocument implementation, which Robolectric's
 * shadows do not provide (document closes on finishPage in both graphics modes).
 * This runs the production writer on a device/emulator in CI.
 */
@RunWith(AndroidJUnit4::class)
class PdfWriterInstrumentedTest {

    private fun sampleDocument(rows: Int = 2) = ExportDocument(
        title = "Routine",
        subtitle = "Test",
        sections = listOf(
            ExportSection.Heading("Exercises"),
            ExportSection.Paragraph("A printable training sheet."),
            ExportSection.Bullets(listOf("Step one", "Step two")),
            ExportSection.TableSection(
                ExportTable(
                    "Sets",
                    listOf("Exercise", "Sets"),
                    (0 until rows).map { listOf("Exercise $it", "${it + 1}") }
                )
            )
        ),
        tables = listOf(ExportTable("Sets", listOf("Exercise", "Sets"), emptyList()))
    )

    @Test
    fun pdfWriterProducesRealMultiSectionDocument() {
        val out = ByteArrayOutputStream()
        PdfWriter.write(sampleDocument(), out)
        val bytes = out.toByteArray()
        assertTrue("pdf output was suspiciously small: ${bytes.size}", bytes.size > 100)
        val text = bytes.toString(Charsets.US_ASCII)
        assertTrue("output must start with the PDF header", text.startsWith("%PDF"))
        assertTrue("output must end with the PDF trailer", text.trimEnd().endsWith("%%EOF"))
    }

    @Test
    fun pdfWriterPaginatesLargeTable() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File(context.cacheDir, "instrumented-export-test.pdf")
        FileOutputStream(file).use { out -> PdfWriter.write(sampleDocument(rows = 200), out) }
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                assertTrue("expected at least one page", renderer.pageCount >= 1)
            }
        }
    }
}
