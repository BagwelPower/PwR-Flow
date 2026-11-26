package app.pwrflow.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.pwrflow.data.repo.SessionRepository
import app.pwrflow.data.repo.SubjectRepository
import app.pwrflow.data.settings.SettingsStore
import app.pwrflow.domain.stats.Period
import app.pwrflow.domain.stats.SessionRecord
import app.pwrflow.domain.stats.StatsCalculator
import app.pwrflow.domain.stats.StatsSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

data class StatsUiState(
    val summary: StatsSummary? = null,
    val period: Period = Period.WEEK,
    val canGoNext: Boolean = false,
    val themeKey: String? = null,
    val hasAnyData: Boolean = false,
    /** Subject id -> name, including deleted subjects so past sessions stay labelled. */
    val subjectNames: Map<String, String> = emptyMap(),
    val cardShowSubjects: Boolean = true,
    val dailyGoalMinutes: Int = 0,
)

class StatsViewModel(
    sessionRepository: SessionRepository,
    subjectRepository: SubjectRepository,
    private val settingsStore: SettingsStore,
    private val firstDayOfWeek: DayOfWeek,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
) : ViewModel() {

    private val period = MutableStateFlow(Period.WEEK)
    /** Null means "the period containing today". */
    private val anchor = MutableStateFlow<LocalDate?>(null)

    private val records = sessionRepository.observeSessions().map { list ->
        list.map { SessionRecord(it.startTime, it.endTime, it.actualDurationSec, it.completed, it.subjectId) }
    }

    val uiState: StateFlow<StatsUiState> = combine(
        records,
        period,
        anchor,
        settingsStore.settings,
        subjectRepository.observeAllSubjects(),
    ) { sessions, period, anchor, settings, subjects ->
        val zoneId = zone()
        val today = LocalDate.now(zoneId)
        val summary = StatsCalculator.compute(
            sessions = sessions,
            period = period,
            anchor = anchor ?: today,
            today = today,
            zone = zoneId,
            firstDayOfWeek = firstDayOfWeek,
            dailyGoalSec = settings.dailyGoalMinutes * 60L,
        )
        StatsUiState(
            summary = summary,
            period = period,
            canGoNext = summary.endExclusive <= today,
            themeKey = settings.selectedThemeColor,
            hasAnyData = sessions.isNotEmpty(),
            subjectNames = subjects.associate { it.id to it.name },
            cardShowSubjects = settings.cardShowSubjects,
            dailyGoalMinutes = settings.dailyGoalMinutes,
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUiState())

    fun selectPeriod(value: Period) {
        period.value = value
    }

    fun previous() = shift(-1)

    fun next() {
        if (uiState.value.canGoNext) shift(+1)
    }

    fun setCardShowSubjects(show: Boolean) = viewModelScope.launch { settingsStore.setCardShowSubjects(show) }

    fun setTheme(key: String) = viewModelScope.launch { settingsStore.setThemeColor(key) }

    private fun shift(direction: Long) {
        val today = LocalDate.now(zone())
        anchor.update { current ->
            val base = current ?: today
            val moved = when (period.value) {
                Period.DAY -> base.plusDays(direction)
                Period.WEEK -> base.plusWeeks(direction)
                Period.MONTH -> base.plusMonths(direction)
                Period.YEAR -> base.plusYears(direction)
            }
            moved.takeIf { it < today }
        }
    }
}
