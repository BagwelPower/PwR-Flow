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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import app.pwrflow.domain.gamification.Gamification
import app.pwrflow.domain.gamification.LevelInfo
import app.pwrflow.domain.gamification.StreakState
import kotlinx.coroutines.flow.flowOf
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
    val level: LevelInfo? = null,
)

class StatsViewModel(
    sessionRepository: SessionRepository,
    subjectRepository: SubjectRepository,
    private val settingsStore: SettingsStore,
    private val firstDayOfWeek: DayOfWeek,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
    /** Streak freezes, so the current streak matches the timer screen. */
    private val streakState: Flow<StreakState> = flowOf(StreakState()),
    /** Current date; re-emits after midnight so an open stats screen moves to the new day. */
    private val today: Flow<LocalDate> = flow {
        while (true) {
            emit(LocalDate.now(zone()))
            delay(60_000)
        }
    }.distinctUntilChanged(),
) : ViewModel() {

    private val period = MutableStateFlow(Period.WEEK)
    /** Null means "the period containing today". */
    private val anchor = MutableStateFlow<LocalDate?>(null)

    private val records = sessionRepository.observeSessions().map { list ->
        list.map { SessionRecord(it.startTime, it.endTime, it.actualDurationSec, it.completed, it.subjectId, it.manual) }
    }

    private data class View(val period: Period, val anchor: LocalDate?, val today: LocalDate)

    /** Last date seen by the UI state, used for period navigation. */
    @Volatile private var latestToday: LocalDate = LocalDate.now(zone())

    private val view = combine(period, anchor, today.onEach { latestToday = it }, ::View)

    val uiState: StateFlow<StatsUiState> = combine(
        records,
        view,
        settingsStore.settings,
        subjectRepository.observeAllSubjects(),
        streakState,
    ) { sessions, v, settings, subjects, streak ->
        val zoneId = zone()
        val today = v.today
        val period = v.period
        val anchor = v.anchor
        val summary = StatsCalculator.compute(
            sessions = sessions,
            period = period,
            anchor = anchor ?: today,
            today = today,
            zone = zoneId,
            firstDayOfWeek = firstDayOfWeek,
            dailyGoalSec = settings.dailyGoalMinutes * 60L,
            streakBridge = streak.frozenDays,
            nowHour = LocalTime.now(zoneId).hour,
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
            level = Gamification.summarize(sessions, settings.dailyGoalMinutes * 60L, today, zoneId).level,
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
        val today = latestToday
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
