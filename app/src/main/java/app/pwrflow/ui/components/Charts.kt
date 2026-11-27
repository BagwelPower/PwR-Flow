package app.pwrflow.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.pwrflow.domain.stats.HeatCell
import app.pwrflow.domain.stats.Heatmap

/**
 * Single-series bar chart: thin rounded bars on a baseline, sparse axis labels, one recessive
 * reference line at the maximum. Tapping a bar reports its index through [onSelect].
 */
@Composable
fun BarChart(
    values: List<Long>,
    axisLabel: (Int) -> String?,
    maxLabel: String?,
    barColor: Color,
    highlightColor: Color,
    gridColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 160.dp,
    selectedIndex: Int? = null,
    onSelect: ((Int?) -> Unit)? = null,
) {
    val measurer = rememberTextMeasurer()
    val labelStyle = TextStyle(color = textColor, fontSize = 10.sp)
    val max = values.maxOrNull()?.takeIf { it > 0 } ?: 0L
    val currentSelected by rememberUpdatedState(selectedIndex)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .then(
                if (onSelect != null) {
                    Modifier.pointerInput(values) {
                        detectTapGestures { offset ->
                            val slot = size.width.toFloat() / values.size
                            val index = (offset.x / slot).toInt().coerceIn(0, values.lastIndex)
                            onSelect(if (index == currentSelected) null else index)
                        }
                    }
                } else {
                    Modifier
                },
            ),
    ) {
        val labelHeight = 16.dp.toPx()
        val topPad = 14.dp.toPx()
        val chartHeight = size.height - labelHeight - topPad
        val baseline = topPad + chartHeight
        val n = values.size
        if (n == 0) return@Canvas
        val gap = 2.dp.toPx()
        val slot = size.width / n
        val barWidth = (slot - gap).coerceAtLeast(1f)
        val radius = minOf(4.dp.toPx(), barWidth / 2)

        // Reference line at the max value.
        if (max > 0) {
            drawLine(gridColor, Offset(0f, topPad), Offset(size.width, topPad), strokeWidth = 1.dp.toPx())
            maxLabel?.let {
                val layout = measurer.measure(it, labelStyle)
                drawText(layout, topLeft = Offset(size.width - layout.size.width, topPad - layout.size.height - 1.dp.toPx()))
            }
        }
        drawLine(gridColor, Offset(0f, baseline), Offset(size.width, baseline), strokeWidth = 1.dp.toPx())

        var lastLabelRight = Float.NEGATIVE_INFINITY
        values.forEachIndexed { i, v ->
            val left = i * slot + gap / 2
            if (v > 0 && max > 0) {
                val h = (chartHeight * v / max).coerceAtLeast(2.dp.toPx())
                val path = Path().apply {
                    addRoundRect(
                        RoundRect(
                            left = left, top = baseline - h, right = left + barWidth, bottom = baseline,
                            topLeftCornerRadius = CornerRadius(radius),
                            topRightCornerRadius = CornerRadius(radius),
                        ),
                    )
                }
                drawPath(path, if (selectedIndex == i) highlightColor else barColor)
            }
            axisLabel(i)?.let { label ->
                val layout = measurer.measure(label, labelStyle)
                val x = (left + barWidth / 2 - layout.size.width / 2).coerceIn(0f, size.width - layout.size.width)
                if (x > lastLabelRight + 2.dp.toPx()) {
                    drawText(layout, topLeft = Offset(x, baseline + 3.dp.toPx()))
                    lastLabelRight = x + layout.size.width
                }
            }
        }
    }
}

/**
 * GitHub-contribution style heatmap: one column per week, one row per weekday. Cells outside the
 * selected period are drawn faded; hidden (future / out of range) days are left blank.
 */
@Composable
fun HeatmapGrid(
    heatmap: Heatmap,
    ramp: List<Color>,
    emptyColor: Color,
    textColor: Color,
    rowLabels: List<String?>,
    columnLabel: (Int) -> String?,
    modifier: Modifier = Modifier,
    maxCell: Dp = 26.dp,
    selected: HeatCell? = null,
    selectionColor: Color = textColor,
    onSelect: ((HeatCell?) -> Unit)? = null,
) {
    val measurer = rememberTextMeasurer()
    val labelStyle = TextStyle(color = textColor, fontSize = 9.sp)
    val columns = heatmap.columns.size
    val currentSelected by rememberUpdatedState(selected)
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val labelWidth = 26.dp
        val topLabel = 14.dp
        val gap = if (columns > 30) 2.dp else 3.dp
        val available = maxWidth - labelWidth
        val cell = ((available - gap * (columns - 1)) / columns).coerceAtMost(maxCell)
        val gridHeight = cell * 7 + gap * 6
        Canvas(
            Modifier
                .width(labelWidth + cell * columns + gap * (columns - 1))
                .height(topLabel + gridHeight)
                .then(
                    if (onSelect != null) {
                        Modifier.pointerInput(heatmap) {
                            detectTapGestures { offset ->
                                val step = (cell + gap).toPx()
                                val col = ((offset.x - labelWidth.toPx()) / step).toInt()
                                val row = ((offset.y - topLabel.toPx()) / step).toInt()
                                val hit = heatmap.columns.getOrNull(col)?.getOrNull(row)
                                onSelect(if (hit == null || hit == currentSelected) null else hit)
                            }
                        }
                    } else {
                        Modifier
                    },
                ),
        ) {
            val cellPx = cell.toPx()
            val gapPx = gap.toPx()
            val leftPx = labelWidth.toPx()
            val topPx = topLabel.toPx()
            val corner = CornerRadius(minOf(3.dp.toPx(), cellPx / 4))

            rowLabels.forEachIndexed { row, label ->
                if (label == null) return@forEachIndexed
                val layout = measurer.measure(label, labelStyle)
                // Labels sit on every other row; skip them when two rows are shorter than the text.
                if (layout.size.height > 2 * (cellPx + gapPx)) return@forEachIndexed
                val y = topPx + row * (cellPx + gapPx) + cellPx / 2 - layout.size.height / 2
                drawText(layout, topLeft = Offset(0f, y))
            }
            heatmap.columns.forEachIndexed { col, days ->
                val x = leftPx + col * (cellPx + gapPx)
                columnLabel(col)?.let { label ->
                    val layout = measurer.measure(label, labelStyle)
                    drawText(layout, topLeft = Offset(x, 0f))
                }
                days.forEachIndexed { row, day ->
                    if (day == null) return@forEachIndexed
                    val y = topPx + row * (cellPx + gapPx)
                    val color = if (day.level == 0) emptyColor else ramp[day.level - 1]
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x, y),
                        size = Size(cellPx, cellPx),
                        cornerRadius = corner,
                        alpha = if (day.inPeriod) 1f else 0.45f,
                    )
                    if (day == selected) {
                        drawRoundRect(
                            color = selectionColor,
                            topLeft = Offset(x, y),
                            size = Size(cellPx, cellPx),
                            cornerRadius = corner,
                            style = Stroke(1.5.dp.toPx()),
                        )
                    }
                }
            }
        }
    }
}

/** "Less ■■■■■ More" legend for the heatmap's sequential ramp. */
@Composable
fun HeatLegend(
    lessLabel: String,
    moreLabel: String,
    ramp: List<Color>,
    emptyColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(lessLabel, color = textColor, fontSize = 10.sp)
        Spacer(Modifier.width(2.dp))
        (listOf(emptyColor) + ramp).forEach {
            Spacer(Modifier.size(10.dp).background(it, RoundedCornerShape(2.dp)))
        }
        Spacer(Modifier.width(2.dp))
        Text(moreLabel, color = textColor, fontSize = 10.sp)
    }
}
