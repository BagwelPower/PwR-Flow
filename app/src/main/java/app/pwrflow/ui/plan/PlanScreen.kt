package app.pwrflow.ui.plan

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.pwrflow.R
import app.pwrflow.data.db.StudyPlanEntity
import app.pwrflow.data.db.SubjectEntity
import app.pwrflow.data.repo.SessionRepository
import app.pwrflow.data.repo.StudyPlanRepository
import app.pwrflow.data.repo.SubjectRepository
import app.pwrflow.domain.goal.PlanRow
import app.pwrflow.domain.goal.StudyPlanner
import app.pwrflow.domain.stats.SessionRecord
import app.pwrflow.ui.appContainer
import app.pwrflow.ui.components.SubScreenScaffold
import app.pwrflow.ui.stats.currentLocale
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle

data class PlanUiState(
    val loading: Boolean = true,
    val subjects: List<SubjectEntity> = emptyList(),
    val plan: List<StudyPlanEntity> = emptyList(),
    /** This week's planned vs studied totals per subject. */
    val week: List<PlanRow> = emptyList(),
    val today: LocalDate = LocalDate.now(),
) {
    fun minutes(subjectId: String, day: Int): Int = plan.firstOrNull { it.subjectId == subjectId && it.dayOfWeek == day }?.minutes ?: 0
    fun dayTotal(day: Int): Int = plan.filter { it.dayOfWeek == day && subjects.any { s -> s.id == it.subjectId } }.sumOf { it.minutes }
}

class PlanViewModel(
    private val planRepository: StudyPlanRepository,
    subjectRepository: SubjectRepository,
    sessionRepository: SessionRepository,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
) : ViewModel() {
    val uiState: StateFlow<PlanUiState> = combine(
        planRepository.observePlan(),
        subjectRepository.observeSubjects(),
        sessionRepository.observeSessions(),
    ) { plan, subjects, sessions ->
        val today = LocalDate.now(zone())
        val records = sessions.map { SessionRecord(it.startTime, it.endTime, it.actualDurationSec, it.completed, it.subjectId, it.manual) }
        PlanUiState(false, subjects, plan, StudyPlanner.forWeek(plan, records, today, zone(), subjects.map { it.id }), today)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlanUiState())

    fun set(subjectId: String, day: Int, minutes: Int) = viewModelScope.launch { planRepository.set(subjectId, day, minutes) }

    fun copy(fromDay: Int, toDays: List<Int>) = viewModelScope.launch { planRepository.copyDay(uiState.value.plan, fromDay, toDays) }
}

@Composable
fun PlanRoute(onBack: () -> Unit) {
    val container = appContainer()
    val vm: PlanViewModel = viewModel(
        factory = viewModelFactory {
            initializer { PlanViewModel(container.studyPlanRepository, container.subjectRepository, container.sessionRepository) }
        },
    )
    val state by vm.uiState.collectAsState()
    PlanScreen(state, onBack = onBack, onSet = vm::set, onCopy = vm::copy)
}

private const val STEP = 15

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlanScreen(
    state: PlanUiState,
    onBack: () -> Unit,
    onSet: (subjectId: String, day: Int, minutes: Int) -> Unit,
    onCopy: (fromDay: Int, toDays: List<Int>) -> Unit,
) {
    var day by rememberSaveable { mutableIntStateOf(state.today.dayOfWeek.value) }
    val locale = currentLocale()
    val names = state.subjects.associate { it.id to it.name }
    SubScreenScaffold(title = stringResource(R.string.plan_title), onBack = onBack) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    stringResource(R.string.plan_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (state.week.isNotEmpty()) {
                item(key = "week") {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(R.string.plan_this_week), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                Text(
                                    stringResource(R.string.plan_done_of, minutesText(state.week.sumOf { it.doneMin }), minutesText(state.week.sumOf { it.plannedMin })),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            state.week.forEach { PlanProgressRow(it, names[it.subjectId] ?: "?") }
                        }
                    }
                }
            }
            item(key = "days") {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    DayOfWeek.entries.forEach { d ->
                        val selected = d.value == day
                        Surface(
                            selected = selected,
                            onClick = { day = d.value },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                            border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.weight(1f).height(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(d.getDisplayName(TextStyle.SHORT, locale), style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
            item(key = "total") {
                Text(
                    stringResource(
                        R.string.plan_day_total,
                        DayOfWeek.of(day).getDisplayName(TextStyle.FULL, locale),
                        minutesText(state.dayTotal(day)),
                    ),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            if (state.subjects.isEmpty() && !state.loading) {
                item { Text(stringResource(R.string.plan_no_subjects), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            items(state.subjects, key = { it.id }) { subject ->
                val minutes = state.minutes(subject.id, day)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(subject.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 2)
                    FilledTonalIconButton(onClick = { onSet(subject.id, day, (minutes - STEP).coerceAtLeast(0)) }, enabled = minutes > 0) {
                        Icon(Icons.Outlined.Remove, contentDescription = stringResource(R.string.decrease))
                    }
                    Text(
                        if (minutes == 0) "–" else minutesText(minutes),
                        style = MaterialTheme.typography.titleSmall,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.width(88.dp),
                    )
                    FilledTonalIconButton(onClick = { onSet(subject.id, day, minutes + STEP) }) {
                        Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.increase))
                    }
                }
            }
            item(key = "copy") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onCopy(day, (1..5).toList()) }) { Text(stringResource(R.string.plan_copy_weekdays)) }
                    OutlinedButton(onClick = { onCopy(day, (1..7).toList()) }) { Text(stringResource(R.string.plan_copy_all)) }
                }
            }
        }
    }
}
