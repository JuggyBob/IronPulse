package com.example.ui.components

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LocalAppPalette
import com.example.ui.theme.MintGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.math.sqrt

@Immutable
data class ChartPoint(
    val timestamp: Long,
    val value: Double,
    val label: String,
    val detailText: String
)

@Composable
fun ProgressionLineChart(
    points: List<ChartPoint>,
    yAxisUnit: String,
    lineColor: Color = ElectricCyan,
    modifier: Modifier = Modifier,
    referenceLineValue: Double? = null,
    referenceLineLabel: String? = null
) {
    if (points.isEmpty()) {
        Card(
            modifier = modifier
                .fillMaxWidth()
                .height(240.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(36.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.progress_chart_no_data),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextWhite
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.progress_chart_no_data_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
        return
    }

    var selectedPointIndex by remember(points) { mutableStateOf<Int?>(null) }
    val selectedPoint = selectedPointIndex?.let { points.getOrNull(it) }

    // Same-day weigh-ins collapse to their daily average at local midnight: plotting each
    // one drew near-vertical spikes at (almost) one x whenever the athlete weighed in
    // twice in a day, which made the line look broken.
    val sortedPoints = remember(points) {
        fun dayStart(ts: Long): Long {
            val cal = Calendar.getInstance().apply {
                timeInMillis = ts
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return cal.timeInMillis
        }
        points.sortedBy { it.timestamp }
            .groupBy { dayStart(it.timestamp) }
            .entries
            .map { (day, group) ->
                group.last().copy(timestamp = day, value = group.map { it.value }.average())
            }
            .sortedBy { it.timestamp }
    }
    val minVal = remember(sortedPoints, referenceLineValue) {
        val ptsMin = sortedPoints.minOf { it.value }
        if (referenceLineValue != null) min(ptsMin, referenceLineValue) else ptsMin
    }
    val maxVal = remember(sortedPoints, referenceLineValue) {
        val ptsMax = sortedPoints.maxOf { it.value }
        if (referenceLineValue != null) max(ptsMax, referenceLineValue) else ptsMax
    }
    // A flat or single-point series is padded symmetrically so it sits mid-chart instead
    // of being pinned to the bottom axis at fraction 0 (30-007).
    val rangePad = if (maxVal == minVal) maxOf(0.5, abs(minVal) * 0.05) else (maxVal - minVal) * 0.12
    val chartMinVal = minVal - rangePad
    val chartMaxVal = maxVal + rangePad
    val valueRange = chartMaxVal - chartMinVal

    // Charts spanning over a year need the year on their labels, or dates repeat
    // ambiguously (30-009). Short charts keep the compact month-day form.
    val spanIncludesYear = sortedPoints.lastOrNull()?.timestamp?.let { last ->
        last - (sortedPoints.firstOrNull()?.timestamp ?: last) > 365L * 24L * 60L * 60L * 1000L
    } ?: false
    val dateFormat = remember(Locale.getDefault(), spanIncludesYear) {
        if (spanIncludesYear) {
            java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM, Locale.getDefault())
        } else {
            SimpleDateFormat("MMM d", Locale.getDefault())
        }
    }
    val density = LocalDensity.current
    val palette = LocalAppPalette.current
    val textPaint = remember(density, palette) {
        Paint().apply {
            color = palette.textSecondary.toArgb()
            textSize = with(density) { 10.sp.toPx() }
            isAntiAlias = true
        }
    }
    val refPaint = remember(density, palette) {
        Paint().apply {
            color = palette.accentSecondary.toArgb()
            textSize = with(density) { 9.sp.toPx() }
            isAntiAlias = true
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Selected tooltip header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (selectedPoint != null) {
                    Column {
                        Text(
                            text = stringResource(
                                R.string.progress_chart_value_unit,
                                "%.1f".format(selectedPoint.value),
                                yAxisUnit
                            ),
                            style = MaterialTheme.typography.titleLarge,
                            color = lineColor
                        )
                        Text(
                            text = stringResource(
                                R.string.progress_chart_date_detail,
                                dateFormat.format(Date(selectedPoint.timestamp)),
                                selectedPoint.detailText
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                } else {
                    val latest = sortedPoints.last()
                    val first = sortedPoints.first()
                    val delta = latest.value - first.value
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(
                                    R.string.progress_chart_value_unit,
                                    "%.1f".format(latest.value),
                                    yAxisUnit
                                ),
                                style = MaterialTheme.typography.titleLarge,
                                color = TextWhite
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            val isPositive = delta >= 0
                            Text(
                                text = stringResource(
                                    R.string.progress_chart_delta,
                                    if (isPositive) "+" else "",
                                    "%.1f".format(delta),
                                    yAxisUnit
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isPositive) MintGreen else palette.chart.negative
                            )
                        }
                        Text(
                            text = stringResource(
                                R.string.progress_chart_latest_hint,
                                dateFormat.format(Date(latest.timestamp))
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Canvas Chart
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(sortedPoints) {
                            detectTapGestures { tapOffset ->
                                val width = size.width
                                // Same dp paddings as drawing (30-006), and x by timestamp like
                                // drawing (30-008), so tap mapping matches the drawn points.
                                val paddingLeft = 44.dp.toPx()
                                val paddingRight = 20.dp.toPx()
                                val usableWidth = width - paddingLeft - paddingRight

                                if (sortedPoints.isNotEmpty()) {
                                    val firstTime = sortedPoints.first().timestamp
                                    val timeSpan = sortedPoints.last().timestamp - firstTime
                                    var closestIndex = 0
                                    var minDistance = Float.MAX_VALUE

                                    sortedPoints.forEachIndexed { index, point ->
                                        val pointX = when {
                                            timeSpan > 0L -> paddingLeft +
                                                ((point.timestamp - firstTime).toFloat() / timeSpan.toFloat()) * usableWidth
                                            sortedPoints.size == 1 -> paddingLeft + usableWidth / 2f
                                            else -> paddingLeft + (index.toFloat() / (sortedPoints.size - 1)) * usableWidth
                                        }
                                        val distance = kotlin.math.abs(tapOffset.x - pointX)
                                        if (distance < minDistance) {
                                            minDistance = distance
                                            closestIndex = index
                                        }
                                    }
                                    selectedPointIndex = if (minDistance < 20.dp.toPx()) closestIndex else null
                                }
                            }
                        }
                ) {
                    val width = size.width
                    val height = size.height

                    // dp-based paddings (30-006): raw pixels shrink to ~15dp on high-density
                    // screens, too narrow for the sp-sized axis labels drawn inside them.
                    val paddingLeft = 44.dp.toPx()
                    val paddingRight = 20.dp.toPx()
                    val paddingTop = 24.dp.toPx()
                    val paddingBottom = 32.dp.toPx()

                    val usableWidth = width - paddingLeft - paddingRight
                    val usableHeight = height - paddingTop - paddingBottom

                    // Draw 3 horizontal grid lines (min, mid, max)
                    val gridSteps = 4
                    for (i in 0..gridSteps) {
                        val fraction = i.toFloat() / gridSteps
                        val y = paddingTop + (1f - fraction) * usableHeight
                        val gridValue = chartMinVal + fraction * valueRange

                        drawLine(
                            color = palette.border.copy(alpha = 0.6f),
                            start = Offset(paddingLeft, y),
                            end = Offset(width - paddingRight, y),
                            strokeWidth = 1f
                        )

                        // Label, right-aligned inside the left padding so wide values
                        // (e.g. total volume) never overrun into the plot (30-006).
                        val gridLabel = if (valueRange < 5.0) "%.1f".format(gridValue) else "%.0f".format(gridValue)
                        val gridLabelX = (paddingLeft - 8.dp.toPx() - textPaint.measureText(gridLabel)).coerceAtLeast(0f)
                        drawContext.canvas.nativeCanvas.drawText(
                            gridLabel,
                            gridLabelX,
                            y + 4f,
                            textPaint
                        )
                    }

                    // Optional Reference line (e.g. Target Weight)
                    referenceLineValue?.let { refVal ->
                        val refFraction = ((refVal - chartMinVal) / valueRange).toFloat().coerceIn(0f, 1f)
                        val refY = paddingTop + (1f - refFraction) * usableHeight
                        drawLine(
                            color = MintGreen.copy(alpha = 0.8f),
                            start = Offset(paddingLeft, refY),
                            end = Offset(width - paddingRight, refY),
                            strokeWidth = 2f,
                            cap = StrokeCap.Round
                        )
                        referenceLineLabel?.let { label ->
                            val labelWidth = refPaint.measureText(label)
                            val maxLabelX = max(paddingLeft, width - paddingRight - labelWidth)
                            val labelX = (width - paddingRight - labelWidth).coerceIn(paddingLeft, maxLabelX)
                            drawContext.canvas.nativeCanvas.drawText(
                                label,
                                labelX,
                                refY - 6f,
                                refPaint
                            )
                        }
                    }

                    if (sortedPoints.isEmpty()) return@Canvas

                    // Calculate point offsets. X is by timestamp (30-008), so a one-day gap
                    // and a three-month gap no longer occupy identical horizontal steps.
                    val firstTimestamp = sortedPoints.first().timestamp
                    val timestampSpan = sortedPoints.last().timestamp - firstTimestamp
                    val offsets = sortedPoints.mapIndexed { index, point ->
                        val x = when {
                            timestampSpan > 0L -> paddingLeft +
                                ((point.timestamp - firstTimestamp).toFloat() / timestampSpan.toFloat()) * usableWidth
                            sortedPoints.size == 1 -> paddingLeft + usableWidth / 2f
                            else -> paddingLeft + (index.toFloat() / (sortedPoints.size - 1)) * usableWidth
                        }
                        val yFraction = ((point.value - chartMinVal) / valueRange).toFloat().coerceIn(0f, 1f)
                        val y = paddingTop + (1f - yFraction) * usableHeight
                        Offset(x, y)
                    }

                    // Build path with monotone cubic Hermite interpolation (Fritsch-Carlson
                    // tangents): the curve passes through every point without the overshoot
                    // humps/spikes the midpoint cubic invented between sparse or same-day
                    // points, which made body-weight lines look jagged and wrong.
                    if (offsets.size > 1) {
                        val slopes = (0 until offsets.size - 1).map { i ->
                            val dx = (offsets[i + 1].x - offsets[i].x).coerceAtLeast(0.001f)
                            (offsets[i + 1].y - offsets[i].y) / dx
                        }
                        val tangents = FloatArray(offsets.size) { idx ->
                            when {
                                idx == 0 -> slopes[0]
                                idx == offsets.lastIndex -> slopes.last()
                                slopes[idx - 1] * slopes[idx] <= 0f -> 0f
                                else -> (slopes[idx - 1] + slopes[idx]) / 2f
                            }
                        }
                        val path = Path().apply {
                            moveTo(offsets[0].x, offsets[0].y)
                            for (i in 0 until offsets.size - 1) {
                                val p0 = offsets[i]
                                val p1 = offsets[i + 1]
                                val dx = (p1.x - p0.x).coerceAtLeast(0.001f)
                                val slope = slopes[i]
                                var m0 = tangents[i]
                                var m1 = tangents[i + 1]
                                if (slope == 0f) {
                                    m0 = 0f
                                    m1 = 0f
                                } else {
                                    val a = m0 / slope
                                    val b = m1 / slope
                                    val h = a * a + b * b
                                    if (h > 9f) {
                                        val tau = 3f / sqrt(h)
                                        m0 *= tau
                                        m1 *= tau
                                    }
                                }
                                cubicTo(
                                    p0.x + dx / 3f, p0.y + m0 * dx / 3f,
                                    p1.x - dx / 3f, p1.y - m1 * dx / 3f,
                                    p1.x, p1.y
                                )
                            }
                        }

                        // Gradient fill under the curve
                        val fillPath = Path().apply {
                            addPath(path)
                            lineTo(offsets.last().x, height - paddingBottom)
                            lineTo(offsets.first().x, height - paddingBottom)
                            close()
                        }

                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    lineColor.copy(alpha = 0.35f),
                                    lineColor.copy(alpha = 0.0f)
                                ),
                                startY = paddingTop,
                                endY = height - paddingBottom
                            )
                        )

                        // Draw stroke
                        drawPath(
                            path = path,
                            color = lineColor,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // Draw circles at data points
                    val labelEvery = ceil(sortedPoints.size / 5.0).toInt().coerceAtLeast(1)
                    offsets.forEachIndexed { index, offset ->
                        val isSelected = selectedPointIndex == index
                        // Dense series: only endpoints and the selection keep dots, so the
                        // line itself stays readable instead of hiding under a row of blobs.
                        val showDot = offsets.size <= 24 || index == 0 ||
                            index == offsets.lastIndex || isSelected
                        if (showDot) {
                        if (isSelected) {
                            drawCircle(
                                color = lineColor.copy(alpha = 0.25f),
                                radius = 12.dp.toPx(),
                                center = offset
                            )
                        }
                        drawCircle(
                            color = palette.surface,
                            radius = if (isSelected) 6.dp.toPx() else 4.5.dp.toPx(),
                            center = offset
                        )
                        drawCircle(
                            color = if (isSelected) palette.chart.selectedPoint else lineColor,
                            radius = if (isSelected) 4.5.dp.toPx() else 3.dp.toPx(),
                            center = offset
                        )
                        }

                        // Date label on bottom axis for selected or edge points
                        if (isSelected || index == 0 || index == sortedPoints.lastIndex || index % labelEvery == 0) {
                            val dateStr = dateFormat.format(Date(sortedPoints[index].timestamp))
                            val dateLabelWidth = textPaint.measureText(dateStr)
                            val maxDateLabelX = max(paddingLeft, width - paddingRight - dateLabelWidth)
                            val dateLabelX = (offset.x - dateLabelWidth / 2f).coerceIn(paddingLeft, maxDateLabelX)
                            drawContext.canvas.nativeCanvas.drawText(
                                dateStr,
                                dateLabelX,
                                height - 8.dp.toPx(),
                                textPaint
                            )
                        }
                    }
                }
            }
        }
    }
}
