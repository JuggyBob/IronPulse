package com.example.data.export

import java.io.BufferedWriter
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * CSV with spreadsheet formula-injection protection, written as UTF-8 with a byte-order mark so
 * desktop Excel opens localized text instead of guessing an ANSI code page.
 *
 * Null stays an empty cell, which is distinct from the literal string "0". Text beginning with a
 * spreadsheet formula marker is prefixed with an apostrophe so opening the file cannot execute it.
 *
 * The delimiter is a parameter because Excel in decimal-comma locales expects a semicolon as the
 * list separator; [delimiterFor] picks it from the display locale's decimal separator.
 */
object CsvWriter {

    fun write(document: ExportDocument, delimiter: Char = ','): String {
        val out = StringBuilder()
        appendDocument(out, document, delimiter)
        return out.toString()
    }

    /** Streaming form: rows are written as they are built instead of materializing the whole file. */
    fun writeTo(document: ExportDocument, output: OutputStream, delimiter: Char = ',') {
        BufferedWriter(OutputStreamWriter(output, Charsets.UTF_8)).use { writer ->
            appendDocument(writer, document, delimiter)
            writer.flush()
        }
    }

    /** Semicolon for decimal-comma locales (Excel's list separator there), comma otherwise. */
    fun delimiterFor(locale: Locale): Char =
        if (DecimalFormatSymbols.getInstance(locale).decimalSeparator == ',') ';' else ','

    private fun appendDocument(target: Appendable, document: ExportDocument, delimiter: Char) {
        // The BOM is written as U+FEFF so the UTF-8 bytes start with EF BB BF.
        target.append('\uFEFF')
        target.appendCell(document.title, delimiter)
        target.append("\r\n")
        if (document.subtitle.isNotBlank()) {
            target.appendCell(document.subtitle, delimiter)
            target.append("\r\n")
        }
        target.append("\r\n")

        document.tables.forEachIndexed { index, table ->
            if (index > 0) target.append("\r\n")
            target.appendCell(table.name, delimiter)
            target.append("\r\n")
            target.appendRow(table.columns, delimiter)
            table.rows.forEach { target.appendRow(it, delimiter) }
        }
    }

    private fun Appendable.appendRow(values: List<String?>, delimiter: Char) {
        values.forEachIndexed { index, value ->
            if (index > 0) append(delimiter)
            appendCell(value, delimiter)
        }
        append("\r\n")
    }

    private fun Appendable.appendCell(value: String?, delimiter: Char) {
        if (value == null) return
        val safe = formulaSafe(value)
        val needsQuoting = safe.any { it == delimiter || it == '"' || it == '\n' || it == '\r' } ||
            safe.startsWith(' ') || safe.endsWith(' ')
        if (!needsQuoting) {
            append(safe)
        } else {
            append('"')
            append(safe.replace("\"", "\"\""))
            append('"')
        }
    }

    private fun formulaSafe(value: String): String {
        val trimmed = value.trimStart { character ->
            character.isWhitespace() ||
                character.code in 0x00..0x1F ||
                character.code in 0x7F..0x9F
        }
        return if (trimmed.startsWith("=") || trimmed.startsWith("+") ||
            trimmed.startsWith("-") || trimmed.startsWith("@")
        ) {
            "'" + value
        } else {
            value
        }
    }
}