package app.pwrflow.ui.recap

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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.pwrflow.R
import app.pwrflow.domain.gamification.LevelInfo
import app.pwrflow.domain.stats.Period
import app.pwrflow.domain.stats.StatsSummary
import app.pwrflow.ui.components.BreakdownRow
import app.pwrflow.ui.components.StudyClock
import app.pwrflow.ui.stats.barName
import app.pwrflow.ui.stats.comparisonText
import app.pwrflow.ui.stats.currentLocale
import app.pwrflow.ui.stats.formatDuration
import app.pwrflow.ui.stats.formatHourSlot
import app.pwrflow.ui.stats.periodLabel
import app.pwrflow.ui.theme.ChartPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val SLIDE_MS = 5_000L

private enum class Slide { INTRO, TOTAL, SUBJECTS, CLOCK, BEST, STREAK, OUTRO }

/** Story-style recap of the selected period: full-screen slides, tap to move, auto-advance. */
@Composable
fun RecapStory(
    summary: StatsSummary,
    subjects: List<BreakdownRow>,
    palette: ChartPalette,
    level: LevelInfo?,
    onShare: () -> Unit,
    onClose: () -> Unit,
) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        RecapContent(summary, subjects, palette, level, onShare, onClose)
    }
}

@Composable
fun RecapContent(
    summary: StatsSummary,
    subjects: List<BreakdownRow>,
    palette: ChartPalette,
    level: LevelInfo?,
    onShare: () -> Unit,
    onClose: () -> Unit,
    autoAdvance: Boolean = true,
    initialPage: Int = 0,
) {
    val slides = buildList {
        add(Slide.INTRO)
        add(Slide.TOTAL)
        if (subjects.isNotEmpty()) add(Slide.SUBJECTS)
        add(Slide.CLOCK)
        if (summary.period != Period.DAY && summary.bars.any { it > 0 }) add(Slide.BEST)
        add(Slide.STREAK)
        add(Slide.OUTRO)
    }
    val pager = rememberPagerState(initialPage = initialPage.coerceIn(0, slides.lastIndex)) { slides.size }
    val scope = rememberCoroutineScope()
    if (autoAdvance) {
        LaunchedEffect(pager.currentPage) {
            delay(SLIDE_MS)
            if (pager.currentPage < slides.lastIndex) pager.animateScrollToPage(pager.currentPage + 1)
        }
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(palette.cardGradient)),
    ) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(page) {
                        detectTapGestures { offset ->
                            scope.launch {
                                val target = if (offset.x < size.width / 3) page - 1 else page + 1
                                if (target in slides.indices) pager.animateScrollToPage(target)
                            }
                        }
                    }
                    .safeDrawingPadding()
                    .padding(horizontal = 28.dp, vertical = 72.dp),
                contentAlignment = Alignment.Center,
            ) {
                SlideContent(slides[page], summary, subjects, palette, level, onShare)
            }
        }
        Column(Modifier.safeDrawingPadding().padding(12.dp)) {
            StoryProgress(pager, slides.size)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.share_close), tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun StoryProgress(pager: PagerState, count: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(count) { i ->
            Box(
                Modifier
                    .weight(1f)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (i <= pager.currentPage) Color.White else Color.White.copy(alpha = 0.3f)),
            )
        }
    }
}

private val white = Color.White
private val muted = Color.White.copy(alpha = 0.75f)

@Composable
private fun SlideContent(
    slide: Slide,
    summary: StatsSummary,
    subjects: List<BreakdownRow>,
    palette: ChartPalette,
    level: LevelInfo?,
    onShare: () -> Unit,
) {
    val res = LocalContext.current.resources
    val locale = currentLocale()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        when (slide) {
            Slide.INTRO -> {
                Text("✨", fontSize = 64.sp)
                Big(stringResource(introTitle(summary.period)))
                Text(periodLabel(summary, locale), color = muted, fontSize = 20.sp)
                Text(stringResource(R.string.recap_intro_hint), color = muted, fontSize = 15.sp)
            }
            Slide.TOTAL -> {
                Text(stringResource(R.string.recap_total_lead), color = muted, fontSize = 20.sp)
                Text(formatDuration(res, summary.totalSec), color = white, fontSize = 56.sp, fontWeight = FontWeight.Black, lineHeight = 60.sp)
                Text(stringResource(R.string.recap_total_tail), color = muted, fontSize = 20.sp)
                comparisonText(summary)?.let { Text(it, color = white, fontSize = 18.sp, fontWeight = FontWeight.SemiBold) }
                Text(stringResource(R.string.stats_sessions_line, summary.sessionCount, summary.completedCount), color = muted, fontSize = 16.sp)
            }
            Slide.SUBJECTS -> {
                Text(stringResource(R.string.recap_subjects_lead), color = muted, fontSize = 20.sp)
                val total = subjects.sumOf { it.seconds }.coerceAtLeast(1)
                subjects.take(5).forEachIndexed { i, row ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("#${i + 1}", color = if (i == 0) white else muted, fontSize = if (i == 0) 40.sp else 24.sp, fontWeight = FontWeight.Black, modifier = Modifier.width(if (i == 0) 84.dp else 56.dp))
                        Column(Modifier.weight(1f)) {
                            Text(row.label, color = white, fontSize = if (i == 0) 30.sp else 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${formatDuration(res, row.seconds)} · ${java.text.NumberFormat.getPercentInstance().format(row.seconds.toDouble() / total)}",
                                color = muted, fontSize = 14.sp,
                            )
                        }
                    }
                }
            }
            Slide.CLOCK -> {
                Text(stringResource(R.string.recap_clock_lead), color = muted, fontSize = 20.sp)
                summary.bestHour?.let { Big(formatHourSlot(it)) }
                StudyClock(
                    hours = summary.hourOfDay,
                    barColor = palette.darkRamp[2],
                    highlightColor = palette.darkRamp[3],
                    trackColor = Color.White.copy(alpha = 0.25f),
                    textColor = muted,
                    description = summary.bestHour?.let { formatHourSlot(it) }.orEmpty(),
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
            }
            Slide.BEST -> {
                val best = summary.bars.indices.maxByOrNull { summary.bars[it] } ?: 0
                Text(stringResource(if (summary.period == Period.YEAR) R.string.recap_best_month else R.string.recap_best_day), color = muted, fontSize = 20.sp)
                Big(barName(summary, best, locale))
                Text(formatDuration(res, summary.bars[best]), color = white, fontSize = 40.sp, fontWeight = FontWeight.Black)
            }
            Slide.STREAK -> {
                Text("🔥", fontSize = 64.sp)
                Big(pluralStringResource(R.plurals.streak_days, summary.currentStreakDays, summary.currentStreakDays))
                if (summary.period != Period.DAY) {
                    Text(stringResource(R.string.stats_longest_streak) + ": " + pluralStringResource(R.plurals.days, summary.longestStreakDays, summary.longestStreakDays), color = muted, fontSize = 18.sp)
                }
                level?.let {
                    Spacer(Modifier.height(8.dp))
                    Text("⭐ " + stringResource(R.string.level_title, it.level), color = white, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                }
            }
            Slide.OUTRO -> {
                Text("🏁", fontSize = 64.sp)
                Big(stringResource(R.string.recap_outro))
                Text(stringResource(R.string.recap_outro_hint), color = muted, fontSize = 16.sp)
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = onShare,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = palette.cardGradient.last()),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.Share, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.stats_share))
                }
            }
        }
    }
}

@Composable
private fun Big(text: String) {
    Text(text, color = white, fontSize = 40.sp, fontWeight = FontWeight.Black, lineHeight = 44.sp, textAlign = TextAlign.Start)
}

private fun introTitle(period: Period) = when (period) {
    Period.DAY -> R.string.recap_intro_day
    Period.WEEK -> R.string.recap_intro_week
    Period.MONTH -> R.string.recap_intro_month
    Period.YEAR -> R.string.recap_intro_year
}
