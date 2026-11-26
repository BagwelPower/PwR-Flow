package app.pwrflow.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.NumberFormat

data class BreakdownRow(val label: String, val seconds: Long)

/**
 * Horizontal bars for time per subject. One hue for all bars: the label carries identity, the
 * length carries magnitude. Rows beyond [maxRows] are folded into a single "other" row.
 */
@Composable
fun SubjectBreakdown(
    rows: List<BreakdownRow>,
    otherLabel: String,
    formatValue: (Long) -> String,
    barColor: Color,
    trackColor: Color,
    textColor: Color,
    mutedTextColor: Color,
    modifier: Modifier = Modifier,
    maxRows: Int = 8,
    labelWidth: Dp = 96.dp,
    barHeight: Dp = 10.dp,
    fontSize: TextUnit = 13.sp,
    showPercent: Boolean = true,
    valueWidth: Dp = labelWidth,
) {
    val percent = remember { NumberFormat.getPercentInstance() }
    val shown = if (rows.size > maxRows) {
        rows.take(maxRows - 1) + BreakdownRow(otherLabel, rows.drop(maxRows - 1).sumOf { it.seconds })
    } else {
        rows
    }
    val max = shown.maxOfOrNull { it.seconds }?.takeIf { it > 0 } ?: return
    val total = rows.sumOf { it.seconds }.coerceAtLeast(1)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        shown.forEach { row ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    row.label,
                    color = textColor,
                    fontSize = fontSize,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(labelWidth),
                )
                Box(
                    Modifier
                        .weight(1f)
                        .height(barHeight)
                        .background(trackColor, RoundedCornerShape(barHeight / 2)),
                ) {
                    Box(
                        Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(row.seconds.toFloat() / max)
                            .background(barColor, RoundedCornerShape(barHeight / 2)),
                    )
                }
                Text(
                    if (showPercent) {
                        "${formatValue(row.seconds)} · ${percent.format(row.seconds.toDouble() / total)}"
                    } else {
                        formatValue(row.seconds)
                    },
                    color = mutedTextColor,
                    fontSize = fontSize,
                    maxLines = 1,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(valueWidth),
                )
            }
        }
    }
}
