package com.example.data.export

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.R
import com.example.data.DisplayText
import java.io.OutputStream
import kotlin.math.max

/**
 * Print-friendly PDF writer built on the platform PdfDocument (API 19+, no dependency).
 *
 * The same [ExportDocument] is used by the on-screen preview, so pagination and content cannot
 * diverge between the preview and the saved file.
 */
object PdfWriter {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 42f
    private const val FOOTER = 28f
    private const val BODY_BOTTOM = PAGE_HEIGHT - MARGIN - FOOTER

    fun write(document: ExportDocument, output: OutputStream, display: DisplayText = DisplayText.ForExportTests) {
        val pdf = PdfDocument()
        try {
        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        var y = MARGIN

        val titlePaint = textPaint(20f, Color.rgb(24, 28, 34), bold = true)
        val subtitlePaint = textPaint(10f, Color.rgb(90, 98, 108))
        val headingPaint = textPaint(14f, Color.rgb(24, 28, 34), bold = true)
        val bodyPaint = textPaint(9.5f, Color.rgb(36, 42, 50))
        val mutedPaint = textPaint(8f, Color.rgb(110, 118, 128))
        val linePaint = Paint().apply {
            color = Color.rgb(205, 212, 220)
            strokeWidth = 0.6f
        }
        val accent = Color.rgb(18, 112, 190)

        fun footer() {
            val footerPaint = textPaint(8f, Color.rgb(125, 132, 142))
            canvas.drawText(display(R.string.export_data_brand), MARGIN, PAGE_HEIGHT - 20f, footerPaint)
            val label = pageNumber.toString()
            canvas.drawText(
                label,
                PAGE_WIDTH - MARGIN - footerPaint.measureText(label),
                PAGE_HEIGHT - 20f,
                footerPaint
            )
        }

        fun newPage() {
            footer()
            pdf.finishPage(page)
            pageNumber++
            page = pdf.startPage(
                PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            )
            canvas = page.canvas
            y = MARGIN
        }

        fun ensure(height: Float) {
            if (y + height > BODY_BOTTOM) newPage()
        }

        fun wrappedLines(text: String, paint: Paint, width: Float): List<String> =
            wrapText(text, width) { paint.measureText(it) }

        fun drawParagraph(
            text: String,
            paint: Paint,
            width: Float = PAGE_WIDTH - MARGIN * 2,
            leading: Float = 4f
        ) {
            val lineHeight = paint.textSize + leading
            wrappedLines(text, paint, width).forEach { line ->
                ensure(lineHeight)
                canvas.drawText(line, MARGIN, y + paint.textSize, paint)
                y += lineHeight
            }
        }

        fun drawBullets(items: List<String>) {
            items.forEach { item ->
                val bulletPaint = bodyPaint
                val indent = 12f
                val width = PAGE_WIDTH - MARGIN * 2 - indent
                val lines = wrappedLines(item, bulletPaint, width)
                val lineHeight = bulletPaint.textSize + 4f
                ensure(lineHeight * lines.size)
                canvas.drawCircle(MARGIN + 3f, y + bulletPaint.textSize * 0.55f, 1.7f, bulletPaint)
                lines.forEachIndexed { index, line ->
                    canvas.drawText(line, MARGIN + indent, y + bulletPaint.textSize, bulletPaint)
                    if (index < lines.lastIndex) y += lineHeight
                }
                y += lineHeight
            }
        }

        fun drawTable(table: ExportTable) {
            if (table.columns.isEmpty()) return
            val usable = PAGE_WIDTH - MARGIN * 2
            // Equal widths keep the existing visual rhythm; every cell (header included) is now
            // wrapped to its column, so no column needs to be dropped or given a special width.
            val columnWidth = usable / table.columns.size
            val rowPadding = 3f
            val headerPaint = textPaint(8f, Color.rgb(30, 38, 48), bold = true)
            val headerLineHeight = headerPaint.textSize + 2f
            val lineHeight = bodyPaint.textSize + 2f

            fun drawHeader() {
                val headerLines = table.columns.map { column ->
                    wrapText(column, columnWidth - rowPadding * 2) { headerPaint.measureText(it) }
                }
                val headerHeight = max(1, headerLines.maxOf { it.size }) * headerLineHeight + rowPadding * 2
                ensure(headerHeight)
                canvas.drawRect(
                    RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + headerHeight),
                    Paint().apply { color = Color.rgb(236, 241, 246) }
                )
                headerLines.forEachIndexed { index, lines ->
                    lines.forEachIndexed { lineIndex, line ->
                        canvas.drawText(
                            line,
                            MARGIN + index * columnWidth + rowPadding,
                            y + rowPadding + headerLineHeight * (lineIndex + 1) - 1f,
                            headerPaint
                        )
                    }
                }
                y += headerHeight
            }

            drawHeader()
            table.rows.forEach { row ->
                val cells = table.columns.indices.map { index ->
                    wrappedLines(row.getOrNull(index).orEmpty(), bodyPaint, columnWidth - rowPadding * 2)
                }
                val maxLines = max(1, cells.maxOf { it.size })
                val rowHeight = maxLines * lineHeight + rowPadding * 2
                if (y + rowHeight > BODY_BOTTOM) {
                    newPage()
                    drawHeader()
                }
                // Reserve the row exactly: top padding + one lineHeight per line + bottom padding.
                y += rowPadding
                // Draw a row line by line (across all columns) so an exceptionally tall localized
                // cell continues on the next page instead of being clipped off the bottom.
                // y advances by lineHeight after each line, so the baseline offset from y is
                // constant: multiplying by the line index would space lines 1x, 2x, 3x... and
                // push the following rows into the previous row's last line.
                for (lineIndex in 0 until maxLines) {
                    if (y + lineHeight + rowPadding > BODY_BOTTOM) {
                        newPage()
                        drawHeader()
                        y += rowPadding
                    }
                    cells.forEachIndexed { index, lines ->
                        val line = lines.getOrNull(lineIndex).orEmpty()
                        if (line.isNotEmpty()) {
                            canvas.drawText(
                                line,
                                MARGIN + index * columnWidth + rowPadding,
                                tableCellBaseline(y, lineHeight),
                                bodyPaint
                            )
                        }
                    }
                    y += lineHeight
                }
                y += rowPadding
                canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
            }
            y += 8f
        }

        fun drawImage(image: ExportImage) {
            val size = 70f
            ensure(size + 22f)
            val bitmap: Bitmap? = image.bitmap
            if (bitmap != null) {
                val ratio = bitmap.width.toFloat() / bitmap.height.toFloat().coerceAtLeast(1f)
                val drawWidth = if (ratio >= 1f) size else size * ratio
                val drawHeight = if (ratio >= 1f) size / ratio else size
                canvas.drawBitmap(
                    bitmap,
                    null,
                    RectF(MARGIN, y, MARGIN + drawWidth, y + drawHeight),
                    Paint().apply { isFilterBitmap = true }
                )
                y += drawHeight + 3f
            } else {
                canvas.drawRect(
                    RectF(MARGIN, y, MARGIN + size, y + size),
                    Paint().apply {
                        color = Color.rgb(241, 244, 247)
                        style = Paint.Style.FILL
                    }
                )
                canvas.drawText(display(R.string.export_data_no_image), MARGIN + 10f, y + size / 2f, mutedPaint)
                y += size + 3f
            }
            image.attribution?.takeIf { it.isNotBlank() }?.let { attribution ->
                val attributionLineHeight = mutedPaint.textSize + 3f
                wrappedLines(attribution, mutedPaint, PAGE_WIDTH - MARGIN * 2).forEach { line ->
                    ensure(attributionLineHeight)
                    canvas.drawText(line, MARGIN, y + 8f, mutedPaint)
                    y += attributionLineHeight
                }
            }
        }

        val columnGap = 14f
        val columnWidth = (PAGE_WIDTH - 2f * MARGIN - columnGap) / 2f
        var column = 0
        var columnTop = MARGIN
        val cardNamePaint = textPaint(11f, Color.rgb(24, 28, 34), bold = true)
        val cardBodyPaint = textPaint(8.2f, Color.rgb(36, 42, 50))
        val cardMutedPaint = textPaint(7.6f, Color.rgb(110, 118, 128))
        val cardAccentPaint = textPaint(7.4f, accent, bold = true)
        val imageSize = 54f
        val lineHeight = 9.8f

        fun ensureColumn(height: Float) {
            if (y + height <= BODY_BOTTOM) return
            if (column == 0) {
                column = 1
                y = columnTop
            } else {
                column = 0
                newPage()
                columnTop = MARGIN
                y = MARGIN
            }
        }

        fun blockHeight(block: ExportExerciseBlock, width: Float): Float {
            val hasImage = block.image?.bitmap != null
            val nameWidth = width - if (hasImage) imageSize + 8f else 0f
            val nameLines = wrappedLines(block.name, cardNamePaint, nameWidth).size
            var height = maxOf(if (hasImage) imageSize else 0f, nameLines * 12f) + 4f
            if (block.supersetLabel != null) height += 11f
            if (block.instructions.isNotEmpty()) {
                height += 13f
                block.instructions.forEach {
                    height += wrappedLines(it, cardBodyPaint, width - 12f).size * lineHeight + 2f
                }
            }
            if (block.sets.isNotEmpty()) {
                height += 13f
                block.sets.forEach {
                    height += wrappedLines(it.text, cardBodyPaint, width - if (it.isDrop) 12f else 0f)
                        .size * lineHeight + 2f
                }
            }
            return height + 14f
        }

        fun drawExerciseBlock(block: ExportExerciseBlock) {
                val height = blockHeight(block, columnWidth)
                val x = MARGIN + column * (columnWidth + columnGap)
                var localY = y
                val hasImage = block.image?.bitmap != null
                if (hasImage) {
                    val bitmap = block.image?.bitmap!!
                    val ratio = bitmap.width.toFloat() / bitmap.height.toFloat().coerceAtLeast(1f)
                    val drawWidth = if (ratio >= 1f) imageSize else imageSize * ratio
                    val drawHeight = if (ratio >= 1f) imageSize / ratio else imageSize
                    canvas.drawBitmap(
                        bitmap,
                        null,
                        RectF(x, localY, x + drawWidth, localY + drawHeight),
                        Paint().apply { isFilterBitmap = true }
                    )
                }
                val nameX = x + if (hasImage) imageSize + 8f else 0f
                val nameWidth = columnWidth - if (hasImage) imageSize + 8f else 0f
                wrappedLines(block.name, cardNamePaint, nameWidth).forEach { line ->
                    canvas.drawText(line, nameX, localY + 10f, cardNamePaint)
                    localY += 12f
                }
                localY = maxOf(localY, y + if (hasImage) imageSize else 0f) + 2f
                block.supersetLabel?.let { label ->
                    canvas.drawText(label, x, localY + 8f, cardAccentPaint)
                    localY += 11f
                }
                if (block.instructions.isNotEmpty()) {
                    canvas.drawText(display(R.string.export_data_instructions_heading), x, localY + 8f, cardAccentPaint)
                    localY += 12f
                    block.instructions.forEach { instruction ->
                        val lines = wrappedLines(instruction, cardBodyPaint, columnWidth - 12f)
                        lines.forEachIndexed { index, line ->
                            if (index == 0) {
                                canvas.drawText("•", x + 1f, localY + 7f, cardMutedPaint)
                            }
                            canvas.drawText(line, x + 11f, localY + 7f, cardBodyPaint)
                            localY += lineHeight
                        }
                        localY += 2f
                    }
                }
                if (block.sets.isNotEmpty()) {
                    localY += 2f
                    canvas.drawText(display(R.string.export_data_sets_heading), x, localY + 8f, cardAccentPaint)
                    localY += 12f
                    block.sets.forEach { set ->
                        val indent = if (set.isDrop) 11f else 0f
                        val prefix = if (set.isDrop) "↳ " else "• "
                        val lines = wrappedLines(prefix + set.text, cardBodyPaint, columnWidth - indent)
                        lines.forEachIndexed { index, line ->
                            canvas.drawText(
                                line,
                                x + indent + if (index == 0) 0f else 7f,
                                localY + 7f,
                                if (set.isDrop) cardMutedPaint else cardBodyPaint
                            )
                            localY += lineHeight
                        }
                        localY += 2f
                    }
                }
                // A faint divider keeps two adjacent cards readable without reintroducing tables.
                canvas.drawLine(
                    x,
                    localY + 3f,
                    x + columnWidth,
                    localY + 3f,
                    Paint().apply {
                        color = Color.rgb(226, 231, 237)
                        strokeWidth = 0.6f
                    }
                )
                y += height
        }

        fun drawExerciseBlocks(blocks: List<ExportExerciseBlock>) {
            // Both columns start below the section heading, not at the page banner.
            columnTop = y
            var index = 0
            while (index < blocks.size) {
                val first = blocks[index]
                val groupId = first.supersetGroupId
                val group = if (groupId.isNullOrBlank()) {
                    listOf(first)
                } else {
                    val members = mutableListOf(first)
                    var next = index + 1
                    while (next < blocks.size && blocks[next].supersetGroupId == groupId) {
                        members += blocks[next]
                        next++
                    }
                    members
                }
                val heights = group.map { blockHeight(it, columnWidth) }
                val total = heights.sum()
                if (total <= BODY_BOTTOM - columnTop) {
                    // Never split a superset across the column gutter: A1 at the bottom of one
                    // column with A2 at the top of the next reads as an unrelated exercise.
                    ensureColumn(total)
                    group.forEach { drawExerciseBlock(it) }
                } else {
                    // Extremely long pair: flow normally rather than clip it off the page.
                    group.forEachIndexed { memberIndex, block ->
                        ensureColumn(heights[memberIndex])
                        drawExerciseBlock(block)
                    }
                }
                index += group.size
            }
        }

        // Header
        drawParagraph(document.title, titlePaint, leading = 6f)
        if (document.subtitle.isNotBlank()) {
            drawParagraph(document.subtitle, subtitlePaint)
        }
        y += 8f
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, Paint().apply {
            color = accent
            strokeWidth = 1.4f
        })
        y += 14f

        document.sections.forEach { section ->
            when (section) {
                is ExportSection.Heading -> {
                    ensure(28f)
                    y += 4f
                    drawParagraph(section.text, headingPaint, leading = 4f)
                    y += 4f
                }
                is ExportSection.Paragraph -> drawParagraph(section.text, bodyPaint)
                is ExportSection.Bullets -> drawBullets(section.items)
                is ExportSection.TableSection -> drawTable(section.table)
                is ExportSection.ImageSection -> drawImage(section.image)
                is ExportSection.ExerciseBlocks -> drawExerciseBlocks(section.blocks)
                ExportSection.PageBreak -> newPage()
            }
        }

        footer()
        pdf.finishPage(page)
        pdf.writeTo(output)
        } finally {
            runCatching { pdf.close() }
        }
    }

    /**
     * Deliberately keeps [Typeface.DEFAULT] (the `sans-serif` family) for both Latin and CJK text.
     * Android's Minikin font resolver falls back to the system's CJK faces (Noto Sans CJK
     * JP/KR/SC/TC) for code points the base face does not cover, including on this PDF canvas, so
     * Japanese/Chinese text renders without switching typefaces or bundling a large font. Latin
     * text therefore keeps exactly the same face as before.
     */
    private fun textPaint(size: Float, color: Int, bold: Boolean = false): Paint = Paint().apply {
        textSize = size
        this.color = color
        isAntiAlias = true
        typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
    }
}

/**
 * Baseline for one table body line. The caller adds the row's top padding before the first line
 * and advances [y] by [lineHeight] after each line, so the offset from [y] is constant — it must
 * never be multiplied by the line index. (Header lines use their own multiplier because [y] does
 * not move while they are drawn.)
 */
internal fun tableCellBaseline(y: Float, lineHeight: Float): Float = y + lineHeight - 1f

/**
 * Wraps [text] to [width], preferring word boundaries and falling back to code-point-aware
 * character breaks when a single token is wider than the available width (CJK sentences have no
 * spaces, and German/Italian compounds can be very long).
 *
 * [measure] is injected so the layout algorithm can be unit tested without Android font metrics;
 * production callers pass `paint::measureText`.
 */
internal fun wrapText(text: String, width: Float, measure: (String) -> Float): List<String> {
    if (text.isBlank()) return listOf("")
    // IDEOGRAPHIC SPACE and NO-BREAK SPACE are whitespace to Character.isWhitespace but not to
    // Java's \s class; treating them as separators avoids forcing an unnecessary character split.
    val words = text.replace("\r", "").split(Regex("[\\s\\u3000\\u00A0]+")).filter { it.isNotBlank() }
    val lines = mutableListOf<String>()
    var line = StringBuilder()
    for (word in words) {
        val candidate = if (line.isEmpty()) word else "$line $word"
        if (measure(candidate) <= width) {
            line = StringBuilder(candidate)
            continue
        }
        if (line.isNotEmpty()) {
            lines.add(line.toString())
            line = StringBuilder()
        }
        if (measure(word) <= width) {
            line = StringBuilder(word)
        } else {
            val chunks = splitOversizedToken(word, width, measure)
            chunks.forEachIndexed { index, chunk ->
                if (index == chunks.lastIndex) line = StringBuilder(chunk) else lines.add(chunk)
            }
        }
    }
    if (line.isNotEmpty()) lines.add(line.toString())
    return lines.ifEmpty { listOf("") }
}

/**
 * Splits a token that cannot fit on one line. Cuts are made only at code-point boundaries, so
 * surrogate pairs (emoji and other supplementary characters) are never broken in half.
 */
private fun splitOversizedToken(token: String, width: Float, measure: (String) -> Float): List<String> {
    val boundaries = ArrayList<Int>(token.length + 1)
    boundaries.add(0)
    var offset = 0
    while (offset < token.length) {
        offset += Character.charCount(token.codePointAt(offset))
        boundaries.add(offset)
    }
    val result = mutableListOf<String>()
    var startBoundary = 0
    while (startBoundary < boundaries.lastIndex) {
        // Find the furthest code-point boundary whose measured text still fits. Width grows
        // monotonically as characters are added, so binary search is safe here.
        var low = startBoundary + 1
        var high = boundaries.lastIndex
        var best = startBoundary
        while (low <= high) {
            val mid = (low + high) ushr 1
            if (measure(token.substring(boundaries[startBoundary], boundaries[mid])) <= width) {
                best = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        // A single glyph can theoretically be wider than the column. Emit it anyway so the
        // algorithm makes progress instead of looping forever; it is drawn at worst one glyph
        // past the margin, which no amount of wrapping can avoid.
        if (best == startBoundary) best = startBoundary + 1
        result.add(token.substring(boundaries[startBoundary], boundaries[best]))
        startBoundary = best
    }
    return result
}
