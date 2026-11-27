package app.pwrflow.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * 24-hour radial chart: one spoke per hour, length proportional to focus time, midnight at the top.
 * One hue; the busiest hour uses the stronger tone.
 */
@Composable
fun StudyClock(
    hours: List<Long>,
    barColor: Color,
    highlightColor: Color,
    trackColor: Color,
    textColor: Color,
    description: String,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    val style = TextStyle(color = textColor, fontSize = 10.sp)
    val max = hours.maxOrNull()?.takeIf { it > 0 } ?: 0L
    val best = if (max > 0) hours.indexOf(max) else -1
    Canvas(modifier.fillMaxWidth().aspectRatio(1f).semantics { contentDescription = description }) {
        val center = Offset(size.width / 2, size.height / 2)
        val outer = min(size.width, size.height) / 2 - 18.sp.toPx()
        val inner = outer * 0.32f
        val spoke = (2 * PI * inner / 24 * 0.55).toFloat()
        drawCircle(trackColor, radius = inner, center = center, style = Stroke(1.5f))
        drawCircle(trackColor, radius = outer, center = center, style = Stroke(1.5f))
        for (h in 0 until 24) {
            val angle = (h + 0.5) / 24 * 2 * PI - PI / 2
            val dir = Offset(cos(angle).toFloat(), sin(angle).toFloat())
            val len = if (max > 0) (outer - inner) * hours[h] / max else 0f
            if (len > 0f) {
                drawLine(
                    color = if (h == best) highlightColor else barColor,
                    start = center + dir * inner,
                    end = center + dir * (inner + len.coerceAtLeast(spoke)),
                    strokeWidth = spoke,
                    cap = StrokeCap.Round,
                )
            }
        }
        listOf(0, 6, 12, 18).forEach { h ->
            val angle = h / 24.0 * 2 * PI - PI / 2
            val label = measurer.measure("%02d".format(h), style)
            val pos = center + Offset(cos(angle).toFloat(), sin(angle).toFloat()) * (outer + 10.sp.toPx())
            drawText(label, topLeft = Offset(pos.x - label.size.width / 2, pos.y - label.size.height / 2))
        }
    }
}
