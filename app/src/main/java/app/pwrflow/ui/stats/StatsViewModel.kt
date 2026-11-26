package app.fokuskutusu.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.fokuskutusu.data.repo.SessionRepository
import app.fokuskutusu.data.settings.SettingsStore
import app.fokuskutusu.domain.stats.Period
import app.fokuskutusu.domain.stats.SessionRecord
import app.fokuskutusu.domain.stats.StatsCalculator
import app.fokuskutusu.domain.stats.StatsSummary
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
)

class StatsViewModel(
    sessionRepository: SessionRepository,
    private val settingsStore: SettingsStore,
    private val firstDayOfWeek: DayOfWeek,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
) : ViewModel() {

    private val period = MutableStateFlow(Period.WEEK)
    /** Null means "the period containing today". */
    private val anchor = MutableStateFlow<LocalDate?>(null)

    private val records = sessionRepository.observeSessions().map { list ->
        list.map { SessionRecord(it.startTime, it.endTime, it.actualDurationSec, it.completed) }
    }

    val uiState: StateFlow<StatsUiState> = combine(
        records,
        period,
        anchor,
        settingsStore.settings,
    ) { sessions, period, anchor, settings ->
        val zoneId = zone()
        val today = LocalDate.now(zoneId)
        val summary = StatsCalculator.compute(
            sessions = sessions,
            period = period,
            anchor = anchor ?: today,
            today = today,
            zone = zoneId,
            firstDayOfWeek = firstDayOfWeek,
        )
        StatsUiState(
            summary = summary,
            period = period,
            canGoNext = summary.endExclusive <= today,
            themeKey = settings.selectedThemeColor,
            hasAnyData = sessions.isNotEmpty(),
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
