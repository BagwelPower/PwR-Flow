package app.pwrflow.ui.share

import androidx.compose.foundation.background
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.pwrflow.R
import app.pwrflow.domain.stats.Period
import app.pwrflow.domain.stats.StatsSummary
import app.pwrflow.ui.components.BarChart
import app.pwrflow.ui.components.BreakdownRow
import app.pwrflow.ui.components.SubjectBreakdown
import app.pwrflow.ui.components.HeatmapGrid
import app.pwrflow.ui.stats.barAxisLabel
import app.pwrflow.ui.stats.currentLocale
import app.pwrflow.ui.stats.formatDuration
import app.pwrflow.ui.stats.formatHourSlot
import app.pwrflow.ui.stats.monthLabelForColumn
import app.pwrflow.ui.stats.periodLabel
import app.pwrflow.ui.stats.weekdayLabels
import app.pwrflow.ui.theme.ChartPalette

/** Logical size of the card; rendered at 3x density it becomes a 1080x1920 (9:16) image. */
val CARD_WIDTH = 360.dp
val CARD_HEIGHT = 640.dp
const val CARD_DENSITY = 3f

/**
 * Shareable 9:16 statistics card.
 *
 * Privacy: it is built only from [StatsSummary], which contains durations and dates but never
 * task titles, so no task information can end up on a shared image.
 */
@Composable
fun ShareCard(
    summary: StatsSummary,
    palette: ChartPalette,
    modifier: Modifier = Modifier,
    /** Per-subject totals; empty hides the section. Subject names only, never task titles. */
    subjectRows: List<BreakdownRow> = emptyList(),
) {
    val compact = subjectRows.isNotEmpty()
    val res = LocalContext.current.resources
    val locale = currentLocale()
    val white = Color.White
    val muted = Color.White.copy(alpha = 0.72f)
    val tileBg = Color.White.copy(alpha = 0.10f)
    val ramp = palette.darkRamp

    Box(
        modifier
            .background(Brush.verticalGradient(palette.cardGradient))
            .padding(horizontal = 24.dp, vertical = 24.dp),
    ) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(
                    when (summary.period) {
                        Period.DAY -> R.string.card_title_day
                        Period.WEEK -> R.string.card_title_week
                        Period.MONTH -> R.string.card_title_month
                        Period.YEAR -> R.string.card_title_year
                    },
                ).uppercase(locale),
                color = muted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.5.sp,
            )
            Text(periodLabel(summary, locale), color = white, fontSize = 16.sp, fontWeight = FontWeight.Medium)

            Column {
                Text(
                    formatDuration(res, summary.totalSec),
                    color = white,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = 52.sp,
                )
                Text(stringResource(R.string.card_total_caption), color = muted, fontSize = 13.sp)
            }

            val sessionsTile = stringResource(R.string.card_sessions) to res.getQuantityString(
                R.plurals.card_sessions_value, summary.completedCount, summary.completedCount,
            )
            val currentStreakTile = stringResource(R.string.stats_current_streak) to res.getQuantityString(
                R.plurals.days, summary.currentStreakDays, summary.currentStreakDays,
            )
            val bestHourTile = stringResource(R.string.stats_best_hour) to (summary.bestHour?.let { formatHourSlot(it) } ?: "—")
            val tiles = if (summary.period == Period.DAY) {
                listOf(
                    sessionsTile,
                    currentStreakTile,
                    bestHourTile,
                    stringResource(R.string.stats_all_sessions) to summary.sessionCount.toString(),
                )
            } else {
                listOf(
                    sessionsTile,
                    stringResource(R.string.stats_longest_streak) to res.getQuantityString(
                        R.plurals.days, summary.longestStreakDays, summary.longestStreakDays,
                    ),
                    bestHourTile,
                    stringResource(R.string.stats_daily_average) to formatDuration(res, summary.dailyAverageSec),
                )
            }
            tiles.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { (label, value) ->
                        Column(
                            Modifier
                                .weight(1f)
                                .background(tileBg, RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(label, color = muted, fontSize = 11.sp, maxLines = 1)
                            Text(value, color = white, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }

            if (compact) {
                SubjectBreakdown(
                    rows = subjectRows,
                    otherLabel = stringResource(R.string.stats_other),
                    formatValue = { formatDuration(res, it) },
                    barColor = ramp[3],
                    trackColor = Color.Black.copy(alpha = 0.22f),
                    textColor = white,
                    mutedTextColor = muted,
                    maxRows = 5,
                    labelWidth = 96.dp,
                    valueWidth = 84.dp,
                    barHeight = 8.dp,
                    fontSize = 13.sp,
                    showPercent = false,
                )
            }

            BarChart(
                values = summary.bars,
                axisLabel = { barAxisLabel(summary, it, locale) },
                maxLabel = summary.bars.maxOrNull()?.takeIf { it > 0 }?.let { formatDuration(res, it) },
                barColor = ramp[3],
                highlightColor = ramp[3],
                gridColor = Color.White.copy(alpha = 0.25f),
                textColor = muted,
                height = if (compact) 72.dp else 92.dp,
            )

            // With subjects shown the heatmap is left out so the 9:16 card does not overflow.
            if (!compact) HeatmapGrid(
                heatmap = summary.heatmap,
                ramp = ramp,
                // Empty days are darker than the background so the ramp reads dim -> bright.
                emptyColor = Color.Black.copy(alpha = 0.22f),
                textColor = muted,
                rowLabels = weekdayLabels(summary, locale),
                columnLabel = { monthLabelForColumn(summary, it, locale) },
                maxCell = 12.dp,
            )

            Spacer(Modifier.weight(1f))

            // Watermark
            Row(
                Modifier.align(Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(8.dp).background(ramp[3], RoundedCornerShape(2.dp)))
                Spacer(Modifier.size(6.dp))
                Text(
                    stringResource(R.string.app_name),
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

