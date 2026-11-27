package app.pwrflow.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

/**
 * Single-series line chart with evenly spaced points (one per exam), a 2dp line, 8dp markers with
 * a surface ring, a recessive reference line at the maximum and tap-to-select.
 */
@Composable
fun LineChart(
    values: List<Double>,
    lineColor: Color,
    surfaceColor: Color,
    gridColor: Color,
    textColor: Color,
    maxLabel: (Double) -> String,
    axisLabel: (Int) -> String?,
    modifier: Modifier = Modifier,
    height: Dp = 180.dp,
    selectedIndex: Int? = null,
    onSelect: (Int?) -> Unit = {},
) {
    val measurer = rememberTextMeasurer()
    val labelStyle = TextStyle(color = textColor, fontSize = 10.sp)
    val currentSelected by rememberUpdatedState(selectedIndex)
    Canvas(
        modifier
            .fillMaxWidth()
            .height(height)
            .pointerInput(values) {
                detectTapGestures { offset ->
                    if (values.isEmpty()) return@detectTapGestures
                    val pad = 12.dp.toPx()
                    val step = if (values.size > 1) (size.width - 2 * pad) / (values.size - 1) else 0f
                    val nearest = values.indices.minByOrNull { abs(pad + it * step - offset.x) } ?: return@detectTapGestures
                    onSelect(if (nearest == currentSelected) null else nearest)
                }
            },
    ) {
        if (values.isEmpty()) return@Canvas
        val pad = 12.dp.toPx()
        val top = 16.dp.toPx()
        val bottom = size.height - 18.dp.toPx()
        // Fit the axis to the data (change over time matters more than distance from zero).
        val dataMax = values.max()
        val dataMin = values.min()
        val padding = maxOf((dataMax - dataMin) * 0.15, 2.0)
        val maxV = dataMax + padding
        val minV = dataMin - padding
        fun y(v: Double) = (bottom - (v - minV) / (maxV - minV) * (bottom - top)).toFloat()
        val step = if (values.size > 1) (size.width - 2 * pad) / (values.size - 1) else 0f
        fun x(i: Int) = if (values.size > 1) pad + i * step else size.width / 2

        // Reference lines at the best and the lowest result.
        listOf(dataMax, dataMin).distinct().forEach { ref ->
            drawLine(gridColor, Offset(0f, y(ref)), Offset(size.width, y(ref)), strokeWidth = 1.dp.toPx())
            val layout = measurer.measure(maxLabel(ref), labelStyle)
            drawText(layout, topLeft = Offset(0f, y(ref) - layout.size.height - 1.dp.toPx()))
        }
        drawLine(gridColor, Offset(0f, bottom), Offset(size.width, bottom), strokeWidth = 1.dp.toPx())

        if (values.size > 1) {
            val path = Path().apply {
                values.forEachIndexed { i, v -> if (i == 0) moveTo(x(i), y(v)) else lineTo(x(i), y(v)) }
            }
            drawPath(path, lineColor, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        var lastLabelRight = Float.NEGATIVE_INFINITY
        values.forEachIndexed { i, v ->
            val r = if (i == selectedIndex) 6.dp.toPx() else 4.dp.toPx()
            drawCircle(surfaceColor, r + 2.dp.toPx(), Offset(x(i), y(v)))
            drawCircle(lineColor, r, Offset(x(i), y(v)))
            axisLabel(i)?.let { label ->
                val layout = measurer.measure(label, labelStyle)
                val lx = (x(i) - layout.size.width / 2).coerceIn(0f, size.width - layout.size.width)
                // Skip labels that would overlap the previous one (large fonts, many points).
                if (lx > lastLabelRight + 4.dp.toPx()) {
                    drawText(layout, topLeft = Offset(lx, bottom + 4.dp.toPx()))
                    lastLabelRight = lx + layout.size.width
                }
            }
        }
    }
}
