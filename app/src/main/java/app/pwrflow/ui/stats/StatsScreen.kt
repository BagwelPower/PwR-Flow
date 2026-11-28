package app.pwrflow.ui.stats

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.pwrflow.R
import app.pwrflow.ui.components.Tip
import app.pwrflow.ui.components.TipCard
import app.pwrflow.domain.stats.HeatCell
import app.pwrflow.domain.stats.Period
import app.pwrflow.domain.stats.StatsSummary
import app.pwrflow.ui.appContainer
import app.pwrflow.ui.navigation.Routes
import app.pwrflow.ui.components.BarChart
import app.pwrflow.ui.components.BreakdownRow
import app.pwrflow.ui.components.StudyClock
import app.pwrflow.ui.components.SubjectBreakdown
import app.pwrflow.ui.components.HeatLegend
import app.pwrflow.ui.components.HeatmapGrid
import app.pwrflow.ui.recap.RecapStory
import app.pwrflow.ui.share.ShareCardDialog
import app.pwrflow.ui.theme.ChartPalette
import app.pwrflow.ui.theme.ChartPalettes
import app.pwrflow.ui.theme.isDark
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

@Composable
fun StatsRoute(onOpen: (String) -> Unit = {}) {
    val container = appContainer()
    val locale = currentLocale()
    val vm: StatsViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                StatsViewModel(container.sessionRepository, container.subjectRepository, container.settingsStore, WeekFields.of(locale).firstDayOfWeek, streakState = container.streakStore.state)
            }
        },
    )
    val state by vm.uiState.collectAsStateWithLifecycle()
    var showShare by rememberSaveable { mutableStateOf(false) }
    var showRecap by rememberSaveable { mutableStateOf(false) }
    StatsScreen(
        state = state,
        onPeriod = vm::selectPeriod,
        onPrevious = vm::previous,
        onNext = vm::next,
        onTheme = { vm.setTheme(it) },
        onShare = { showShare = true },
        onHistory = { onOpen(Routes.HISTORY) },
        onBadges = { onOpen(Routes.BADGES) },
        onRecap = { showRecap = true },
    )
    val summary = state.summary
    if (showRecap && summary != null) {
        RecapStory(
            summary = summary,
            subjects = subjectRows(summary, state.subjectNames),
            palette = ChartPalettes.byKey(state.themeKey),
            level = state.level,
            onShare = {
                showRecap = false
                showShare = true
            },
            onClose = { showRecap = false },
        )
    }
    if (showShare && summary != null) {
        ShareCardDialog(
            summary = summary,
            palette = ChartPalettes.byKey(state.themeKey),
            subjectRows = subjectRows(summary, state.subjectNames),
            showSubjects = state.cardShowSubjects,
            onShowSubjects = vm::setCardShowSubjects,
            onDismiss = { showShare = false },
        )
    }
}

@Composable
fun currentLocale(): Locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()

@Composable
fun StatsScreen(
    state: StatsUiState,
    onPeriod: (Period) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onTheme: (String) -> Unit,
    onShare: () -> Unit,
    onHistory: () -> Unit = {},
    onBadges: () -> Unit = {},
    onRecap: () -> Unit = {},
) {
    val summary = state.summary
    val palette = ChartPalettes.byKey(state.themeKey)
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.nav_stats),
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onBadges) {
                Icon(Icons.Outlined.EmojiEvents, contentDescription = stringResource(R.string.badges_title))
            }
            IconButton(onClick = onHistory) {
                Icon(Icons.Outlined.History, contentDescription = stringResource(R.string.history_title))
            }
            FilledTonalIconButton(onClick = onShare, enabled = summary != null) {
                Icon(Icons.Outlined.Share, contentDescription = stringResource(R.string.stats_share))
            }
        }
        TipCard(Tip.STATS)

        PeriodSelector(state.period, onPeriod)

        if (summary == null) return@Column

        PeriodNavigator(summary, state.canGoNext, onPrevious, onNext)

        HeroTotal(summary, state.hasAnyData)
        if (summary.totalSec > 0) {
            Button(onClick = onRecap, modifier = Modifier.fillMaxWidth()) {
                Text("✨ " + stringResource(R.string.recap_open))
            }
        }
        StatTiles(summary, state.dailyGoalMinutes > 0)

        key(summary.period, summary.start) {
            BarChartCard(summary, palette)
            SubjectCard(subjectRows(summary, state.subjectNames), palette)
            StudyClockCard(summary, palette)
            HeatmapCard(summary, palette)
        }

        ThemePicker(selectedKey = palette.key, onTheme = onTheme)
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun PeriodSelector(selected: Period, onPeriod: (Period) -> Unit) {
    val labels = listOf(
        Period.DAY to R.string.period_day,
        Period.WEEK to R.string.period_week,
        Period.MONTH to R.string.period_month,
        Period.YEAR to R.string.period_year,
    )
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        labels.forEachIndexed { index, (period, label) ->
            SegmentedButton(
                selected = period == selected,
                onClick = { onPeriod(period) },
                shape = SegmentedButtonDefaults.itemShape(index, labels.size),
                icon = {},
            ) { Text(stringResource(label), maxLines = 1) }
        }
    }
}

@Composable
private fun PeriodNavigator(summary: StatsSummary, canGoNext: Boolean, onPrevious: () -> Unit, onNext: () -> Unit) {
    val locale = currentLocale()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrevious) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, stringResource(R.string.stats_previous))
        }
        Text(
            periodLabel(summary, locale),
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onNext, enabled = canGoNext) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, stringResource(R.string.stats_next))
        }
    }
}

@Composable
private fun HeroTotal(summary: StatsSummary, hasAnyData: Boolean) {
    val res = LocalContext.current.resources
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            stringResource(R.string.stats_total_focus),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            formatDuration(res, summary.totalSec),
            fontSize = 48.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            if (hasAnyData) {
                stringResource(R.string.stats_sessions_line, summary.sessionCount, summary.completedCount)
            } else {
                stringResource(R.string.stats_empty)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        comparisonText(summary)?.let {
            Spacer(Modifier.height(4.dp))
            Text(it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}

/** "▲ 18% · vs last week" style line; hidden when there is nothing to compare with. */
@Composable
fun comparisonText(summary: StatsSummary): String? {
    val prev = summary.previousTotalSec
    if (prev <= 0 || summary.totalSec <= 0) return null
    val change = (summary.totalSec - prev).toDouble() / prev
    val arrow = if (change >= 0) "▲" else "▼"
    val percent = java.text.NumberFormat.getPercentInstance().format(kotlin.math.abs(change))
    val against = stringResource(
        when (summary.period) {
            Period.DAY -> R.string.compare_day
            Period.WEEK -> R.string.compare_week
            Period.MONTH -> R.string.compare_month
            Period.YEAR -> R.string.compare_year
        },
    )
    return "$arrow $percent · $against"
}



@Composable
private fun StatTiles(summary: StatsSummary, hasGoal: Boolean) {
    val res = LocalContext.current.resources
    val tiles = buildList {
        if (summary.period != Period.DAY) {
            add(stringResource(R.string.stats_longest_streak) to res.getQuantityString(R.plurals.days, summary.longestStreakDays, summary.longestStreakDays))
        }
        add(stringResource(R.string.stats_current_streak) to res.getQuantityString(R.plurals.days, summary.currentStreakDays, summary.currentStreakDays))
        add(stringResource(R.string.stats_best_hour) to (summary.bestHour?.let { formatHourSlot(it) } ?: "—"))
        if (summary.period != Period.DAY) {
            add(stringResource(R.string.stats_daily_average) to formatDuration(res, summary.dailyAverageSec))
            if (hasGoal) {
                add(stringResource(R.string.stats_goal_days) to stringResource(R.string.stats_goal_days_value, summary.goalDays, summary.elapsedDays))
            }
        }
    }
    // Large fonts (accessibility): one tile per row so values like "14:00–15:00" never break.
    val perRow = if (LocalDensity.current.fontScale >= 1.3f) 1 else 2
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        tiles.chunked(perRow).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (label, value) ->
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                if (row.size < perRow) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ChartCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            content()
        }
    }
}

@Composable
private fun BarChartCard(summary: StatsSummary, palette: ChartPalette) {
    val res = LocalContext.current.resources
    val locale = currentLocale()
    val dark = isDark()
    var selected by rememberSaveable { mutableStateOf<Int?>(null) }
    val title = stringResource(
        when (summary.period) {
            Period.DAY -> R.string.stats_by_hour
            Period.WEEK, Period.MONTH -> R.string.stats_by_day
            Period.YEAR -> R.string.stats_by_month
        },
    )
    ChartCard(title) {
        val sel = selected?.takeIf { it in summary.bars.indices }
        Text(
            sel?.let { "${barName(summary, it, locale)} · ${formatDuration(res, summary.bars[it])}" }
                ?: stringResource(R.string.stats_tap_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        BarChart(
            values = summary.bars,
            axisLabel = { barAxisLabel(summary, it, locale) },
            maxLabel = summary.bars.maxOrNull()?.takeIf { it > 0 }?.let { formatDuration(res, it) },
            barColor = palette.barColor(dark),
            highlightColor = palette.highlightColor(dark),
            gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
            textColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedIndex = sel,
            onSelect = { selected = it },
        )
    }
}

@Composable
private fun HeatmapCard(summary: StatsSummary, palette: ChartPalette) {
    val res = LocalContext.current.resources
    val locale = currentLocale()
    val dark = isDark()
    var selected by remember { mutableStateOf<HeatCell?>(null) }
    val title = stringResource(
        if (summary.period == Period.DAY || summary.period == Period.WEEK) R.string.stats_heatmap_recent else R.string.stats_heatmap,
    )
    val textColor = MaterialTheme.colorScheme.onSurfaceVariant
    ChartCard(title) {
        Text(
            selected?.let { "${dayName(it.date, locale)} · ${formatDuration(res, it.seconds)}" }
                ?: stringResource(R.string.stats_tap_hint),
            style = MaterialTheme.typography.bodySmall,
            color = textColor,
        )
        HeatmapGrid(
            heatmap = summary.heatmap,
            ramp = palette.ramp(dark),
            emptyColor = heatEmptyColor(dark),
            textColor = textColor,
            rowLabels = weekdayLabels(summary, locale),
            columnLabel = { monthLabelForColumn(summary, it, locale) },
            selected = selected,
            selectionColor = MaterialTheme.colorScheme.onSurface,
            onSelect = { selected = it },
        )
        HeatLegend(
            lessLabel = stringResource(R.string.stats_less),
            moreLabel = stringResource(R.string.stats_more),
            ramp = palette.ramp(dark),
            emptyColor = heatEmptyColor(dark),
            textColor = textColor,
            modifier = Modifier.align(Alignment.End),
        )
    }
}

@Composable
fun subjectRows(summary: StatsSummary, names: Map<String, String>): List<BreakdownRow> {
    val none = stringResource(R.string.subject_none)
    return summary.subjectTotals.map { (id, sec) -> BreakdownRow(id?.let { names[it] } ?: none, sec) }
}

@Composable
private fun SubjectCard(rows: List<BreakdownRow>, palette: ChartPalette) {
    if (rows.isEmpty()) return
    val res = LocalContext.current.resources
    val dark = isDark()
    ChartCard(stringResource(R.string.stats_by_subject)) {
        SubjectBreakdown(
            rows = rows,
            otherLabel = stringResource(R.string.stats_other),
            formatValue = { formatDuration(res, it) },
            barColor = palette.barColor(dark),
            trackColor = heatEmptyColor(dark),
            textColor = MaterialTheme.colorScheme.onSurface,
            mutedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            labelWidth = 92.dp,
        )
    }
}

@Composable
private fun StudyClockCard(summary: StatsSummary, palette: ChartPalette) {
    if (summary.totalSec <= 0) return
    val dark = isDark()
    val bestText = summary.bestHour?.let { stringResource(R.string.study_clock_best, formatHourSlot(it)) }.orEmpty()
    ChartCard(stringResource(R.string.study_clock_title)) {
        Text(bestText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        StudyClock(
            hours = summary.hourOfDay,
            barColor = palette.ramp(dark)[1],
            highlightColor = palette.highlightColor(dark),
            trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
            textColor = MaterialTheme.colorScheme.onSurfaceVariant,
            description = bestText,
            modifier = Modifier.padding(horizontal = 32.dp),
        )
    }
}

fun heatEmptyColor(dark: Boolean): Color = if (dark) Color(0xFF3D2E2A) else Color(0xFFEADDD6)

/** Labels every other weekday row (1st, 3rd, 5th), like GitHub. */
fun weekdayLabels(summary: StatsSummary, locale: Locale): List<String?> = List(7) { row ->
    if (row % 2 == 0) summary.heatmap.firstDayOfWeek.plus(row.toLong()).getDisplayName(TextStyle.SHORT, locale) else null
}

/** Month name above the first column that contains the 1st... or the first column of the grid. */
fun monthLabelForColumn(summary: StatsSummary, column: Int, locale: Locale): String? {
    val days = summary.heatmap.columns[column].filterNotNull()
    val first = days.firstOrNull() ?: return null
    val startsMonth = days.any { it.date.dayOfMonth == 1 } || column == 0
    if (!startsMonth) return null
    val date = days.firstOrNull { it.date.dayOfMonth == 1 }?.date ?: first.date
    // Avoid crowding: in the first column only label if the next column does not start a new month.
    if (column == 0 && date.dayOfMonth != 1 && summary.heatmap.columns.getOrNull(1)?.filterNotNull()?.any { it.date.dayOfMonth == 1 } == true) {
        return null
    }
    return date.month.getDisplayName(TextStyle.SHORT, locale)
}

@Composable
private fun ThemePicker(selectedKey: String, onTheme: (String) -> Unit) {
    ChartCard(stringResource(R.string.stats_theme)) {
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ChartPalettes.all.forEach { palette ->
                val selected = palette.key == selectedKey
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { onTheme(palette.key) }.padding(4.dp),
                ) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .border(
                                if (selected) BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface) else BorderStroke(0.dp, Color.Transparent),
                                CircleShape,
                            )
                            .padding(5.dp)
                            .background(Brush.linearGradient(palette.cardGradient), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) Icon(Icons.Outlined.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Text(stringResource(palette.nameRes), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
