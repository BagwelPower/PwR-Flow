package app.pwrflow.ui.exams

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.graphics.StrokeCap
import app.pwrflow.domain.exam.ExamAnalysis
import app.pwrflow.domain.exam.ExamPoint
import app.pwrflow.domain.exam.SectionStats
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.pwrflow.R
import app.pwrflow.ui.components.Tip
import app.pwrflow.ui.components.TipCard
import app.pwrflow.data.repo.ExamResult
import app.pwrflow.domain.exam.ExamType
import app.pwrflow.ui.appContainer
import app.pwrflow.ui.components.LineChart
import app.pwrflow.ui.stats.currentLocale
import java.time.format.DateTimeFormatter

@Composable
fun ExamsRoute(onEdit: (String?) -> Unit) {
    val exams by appContainer().examRepository.observeExams().collectAsState(initial = null)
    ExamsScreen(exams, onEdit)
}

@Composable
fun ExamsScreen(exams: List<ExamResult>?, onEdit: (String?) -> Unit) {
    val typesWithData = exams.orEmpty().map { it.type }.distinct().sortedBy { it.ordinal }
    var selectedName by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = selectedName?.let(ExamType::parse)?.takeIf { it in typesWithData } ?: typesWithData.firstOrNull()
    val shown = exams.orEmpty().filter { it.type == selected }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(stringResource(R.string.exams_title), style = MaterialTheme.typography.headlineSmall)
            }
            item { TipCard(Tip.EXAMS) }
            if (exams != null && exams.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.exams_empty),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                    )
                }
            }
            if (typesWithData.size > 1) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        typesWithData.forEach { type ->
                            FilterChip(
                                selected = type == selected,
                                onClick = { selectedName = type.name },
                                label = { Text(typeLabel(type)) },
                            )
                        }
                    }
                }
            }
            if (selected != null && shown.isNotEmpty()) {
                item(key = "chart-${selected.name}") { NetChartCard(selected, shown) }
                val stats = ExamAnalysis.sections(selected, shown.map { it.toPoint() })
                if (selected.sections.size > 1 && stats.isNotEmpty()) {
                    item(key = "analysis-${selected.name}") { SectionAnalysisCard(stats) }
                }
            }
            items(shown, key = { it.id }) { exam -> ExamCard(exam, onClick = { onEdit(exam.id) }) }
        }
        ExtendedFloatingActionButton(
            onClick = { onEdit(null) },
            icon = { Icon(Icons.Outlined.Add, null) },
            text = { Text(stringResource(R.string.exams_add)) },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        )
    }
}

@Composable
private fun NetChartCard(type: ExamType, exams: List<ExamResult>) {
    val locale = currentLocale()
    val chronological = exams.sortedWith(compareBy<ExamResult> { it.date }.thenBy { it.createdAt })
    var selected by rememberSaveable(type) { mutableStateOf<Int?>(null) }
    // null = total net, otherwise a section key.
    var seriesKey by rememberSaveable(type) { mutableStateOf<String?>(null) }
    val dateFormat = DateTimeFormatter.ofPattern("d MMM", locale)
    val points: List<Pair<ExamResult, Double>> = seriesKey?.let { key ->
        val byPoint = chronological.associateBy { it.toPoint() }
        ExamAnalysis.series(type, key, chronological.map { it.toPoint() }).map { (p, net) -> byPoint.getValue(p) to net }
    } ?: chronological.map { it to it.totalNet }
    val keysWithData = type.sections.map { it.key }.filter { k -> exams.any { e -> e.sections.any { it.key == k } } }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.exams_net_over_time, seriesKey?.let { stringResource(sectionLabel(it)) } ?: typeLabel(type)),
                style = MaterialTheme.typography.titleSmall,
            )
            if (keysWithData.size > 1) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = seriesKey == null,
                            onClick = { seriesKey = null; selected = null },
                            label = { Text(stringResource(R.string.exams_series_total)) },
                        )
                    }
                    items(keysWithData) { key ->
                        FilterChip(
                            selected = seriesKey == key,
                            onClick = { seriesKey = key; selected = null },
                            label = { Text(stringResource(sectionLabel(key)), maxLines = 1) },
                        )
                    }
                }
            }
            val sel = selected?.takeIf { it in points.indices }
            Text(
                sel?.let { i ->
                    val (e, net) = points[i]
                    "${e.name} · ${dateFormat.format(e.date)} · ${stringResource(R.string.exams_net_value, formatNet(net))}"
                } ?: stringResource(R.string.stats_tap_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val labelEvery = (points.size / 5).coerceAtLeast(1)
            LineChart(
                values = points.map { it.second },
                lineColor = MaterialTheme.colorScheme.primary,
                surfaceColor = MaterialTheme.colorScheme.surfaceContainer,
                gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLabel = { formatNet(it) },
                axisLabel = { i -> if (i % labelEvery == 0 || i == points.lastIndex) dateFormat.format(points[i].first.date) else null },
                selectedIndex = sel,
                onSelect = { selected = it },
            )
        }
    }
}

/** Per-section summary: last net, change since the previous exam, average and best; flags the weakest. */
@Composable
private fun SectionAnalysisCard(stats: List<SectionStats>) {
    val weakest = ExamAnalysis.weakest(stats)?.key
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.exams_analysis_title), style = MaterialTheme.typography.titleSmall)
            stats.forEach { s ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(sectionLabel(s.key)), style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                            if (s.key == weakest) {
                                Text(
                                    stringResource(R.string.exams_analysis_weakest),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                        s.change?.takeIf { kotlin.math.abs(it) >= 0.01 }?.let { change ->
                            val up = change > 0
                            Text(
                                (if (up) "▲ +" else "▼ ") + formatNet(change),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (up) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(end = 12.dp),
                            )
                        }
                        Text(formatNet(s.last), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text("/${s.questionCount}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    LinearProgressIndicator(
                        progress = { (s.last / s.questionCount).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                        strokeCap = StrokeCap.Round,
                        gapSize = 0.dp,
                        drawStopIndicator = {},
                        color = if (s.key == weakest) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        stringResource(R.string.exams_analysis_line, formatNet(s.average), formatNet(s.best), s.count),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private fun ExamResult.toPoint() = ExamPoint(date, createdAt, sections)

@Composable
private fun ExamCard(exam: ExamResult, onClick: () -> Unit) {
    val locale = currentLocale()
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(exam.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                    Text(
                        "${typeLabel(exam.type)} · ${DateTimeFormatter.ofPattern("d MMMM yyyy", locale).format(exam.date)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(formatNet(exam.totalNet), fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text(" " + stringResource(R.string.exams_net), style = MaterialTheme.typography.bodySmall)
            }
            exam.sections.forEach { s ->
                Row {
                    Text(stringResource(sectionLabel(s.key)), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Text(
                        stringResource(R.string.exams_section_line, s.correct, s.wrong, formatNet(s.net(exam.type))),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
