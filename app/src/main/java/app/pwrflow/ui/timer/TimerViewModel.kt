package app.pwrflow.ui.timer

import app.pwrflow.data.db.StudyPlanEntity
import app.pwrflow.domain.goal.PlanRow
import app.pwrflow.domain.goal.StudyPlanner
import app.pwrflow.domain.goal.TaskSchedule
import app.pwrflow.domain.sound.FocusSound
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.pwrflow.data.db.TaskEntity
import app.pwrflow.data.db.SubjectEntity
import app.pwrflow.data.repo.SessionRepository
import app.pwrflow.data.repo.SubjectRepository
import app.pwrflow.domain.goal.daysUntilExam
import app.pwrflow.domain.stats.SessionRecord
import app.pwrflow.domain.stats.StatsCalculator
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import app.pwrflow.data.repo.TaskRepository
import app.pwrflow.data.settings.AppSettings
import app.pwrflow.domain.gamification.StreakState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import java.time.DayOfWeek
import java.time.temporal.WeekFields
import java.util.Locale
import app.pwrflow.data.settings.SettingsStore
import app.pwrflow.domain.timer.Phase
import app.pwrflow.service.TimerController
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TimerMode { IDLE, BREAK_READY, RUNNING, PAUSED }

data class TimerUiState(
    val mode: TimerMode = TimerMode.IDLE,
    val phase: Phase? = null,
    val remainingMs: Long = 0,
    val totalMs: Long = 0,
    val focusMinutes: Int = AppSettings.DEFAULT_POMODORO_MINUTES,
    val breakMinutes: Int = AppSettings.DEFAULT_BREAK_MINUTES,
    val dndActive: Boolean = false,
    val hardMode: Boolean = false,
    val tasks: List<TaskEntity> = emptyList(),
    val selectedTaskId: String? = null,
    val subjects: List<SubjectEntity> = emptyList(),
    val selectedSubjectId: String? = null,
    /** Task linked to the running session, if any. */
    val activeTaskTitle: String? = null,
    /** Subject of the running session, if any. */
    val activeSubjectName: String? = null,
    /** Focus time so far today, for the daily goal bar. */
    val todaySec: Long = 0,
    val dailyGoalMinutes: Int = 0,
    val examName: String = AppSettings.DEFAULT_EXAM_NAME,
    /** Days until the exam; null hides the countdown. */
    val examDaysLeft: Long? = null,
    val longBreakEnabled: Boolean = true,
    val longBreakEvery: Int = AppSettings.DEFAULT_LONG_BREAK_EVERY,
    val longBreakMinutes: Int = AppSettings.DEFAULT_LONG_BREAK_MINUTES,
    /** Completed focus sessions in the current Pomodoro cycle. */
    val completedInCycle: Int = 0,
    /** The running break is the long one. */
    val isLongBreak: Boolean = false,
    /** Streak, XP, level, quests and the post-session celebration. */
    val game: GameUi = GameUi(),
    /** Pauses left in the running session (hard mode); null = unlimited. */
    val pausesLeft: Int? = null,
    /** Background sound played during focus. */
    val focusSound: FocusSound = FocusSound.NONE,
    /** Today's part of the weekly plan (planned vs studied per subject). */
    val todayPlan: List<PlanRow> = emptyList(),
    /** Whether any weekly plan exists; used to suggest making one. */
    val hasPlan: Boolean = false,
) {
    val progress: Float get() = if (totalMs <= 0) 0f else 1f - remainingMs.toFloat() / totalMs

    /** A finished cycle: the break about to be offered is the long one. */
    val longBreakDue: Boolean get() = longBreakEnabled && completedInCycle >= longBreakEvery

    val offeredBreakMinutes: Int get() = if (longBreakDue) longBreakMinutes else breakMinutes
}

class TimerViewModel(
    private val controller: TimerController,
    private val settingsStore: SettingsStore,
    taskRepository: TaskRepository,
    subjectRepository: SubjectRepository,
    sessionRepository: SessionRepository,
    streakState: Flow<StreakState> = flowOf(StreakState()),
    private val firstDayOfWeek: DayOfWeek = WeekFields.of(Locale.getDefault()).firstDayOfWeek,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
    private val clock: () -> Long = System::currentTimeMillis,
    studyPlan: Flow<List<StudyPlanEntity>> = flowOf(emptyList()),
) : ViewModel() {

    private val ticker = flow {
        while (true) {
            emit(clock())
            delay(TICK_MS)
        }
    }

    private val selectedTaskId = MutableStateFlow<String?>(null)
    private val selectedSubjectId = MutableStateFlow<String?>(null)

    private data class Selection(
        val tasks: List<TaskEntity>,
        val selectedTask: String?,
        val subjects: List<SubjectEntity>,
        val allSubjects: List<SubjectEntity>,
        val selectedSubject: String?,
    )

    private val selection = combine(
        taskRepository.observeTasks(),
        selectedTaskId,
        subjectRepository.observeSubjects(),
        subjectRepository.observeAllSubjects(),
        selectedSubjectId,
    ) { tasks, task, subjects, all, subject -> Selection(tasks, task, subjects, all, subject) }

    private val records = sessionRepository.observeSessions().map { list ->
        list.map { SessionRecord(it.startTime, it.endTime, it.actualDurationSec, it.completed, it.subjectId, it.manual) }
    }

    /** Emits the current local date, re-checked every minute so midnight is picked up. */
    private val today = flow {
        while (true) {
            emit(LocalDate.now(zone()))
            delay(60_000)
        }
    }.distinctUntilChanged()

    /** Completed focus seconds today; recomputed only when sessions or the date change, not every tick. */
    private val todayCompletedSec = combine(records, today) { r, day -> StatsCalculator.totalForDay(r, day, zone()) }

    /** Gamification is recomputed only when sessions, the goal, freezes or the date change. */
    private val game = combine(sessionRepository.observeSessions(), settingsStore.settings, streakState, today) { sessions, settings, streak, day ->
        GameUiBuilder.build(sessions, settings.dailyGoalMinutes * 60L, streak, day, zone(), firstDayOfWeek)
    }.flowOn(Dispatchers.Default)

    private data class PlanToday(val rows: List<PlanRow>, val hasPlan: Boolean)

    /** Today's slice of the weekly plan, compared with what was studied today. */
    private val planToday = combine(studyPlan, records, today, subjectRepository.observeSubjects()) { plan, r, day, subjects ->
        PlanToday(StudyPlanner.forDay(plan, r, day, zone(), subjects.map { it.id }), plan.isNotEmpty())
    }

    private data class Context(val settings: AppSettings, val completedToday: Long, val cycle: Int, val game: GameUi, val plan: PlanToday)

    private val context = combine(settingsStore.settings, todayCompletedSec, controller.completedInCycle, game, planToday, ::Context)

    val uiState: StateFlow<TimerUiState> = combine(
        controller.state,
        controller.breakReady,
        context,
        selection,
        ticker,
    ) { state, breakReady, ctx, sel, now ->
        val settings = ctx.settings
        val completedToday = ctx.completedToday
        val zoneId = zone()
        val today = Instant.ofEpochMilli(now).atZone(zoneId).toLocalDate()
        val tasks = sel.tasks
        val pending = TaskSchedule.forToday(tasks, today).filter { !it.done }
        val validSelection = sel.selectedTask?.takeIf { id -> pending.any { it.id == id } }
        val base = TimerUiState(
            focusMinutes = settings.pomodoroMinutes,
            breakMinutes = settings.breakMinutes,
            hardMode = settings.hardMode,
            focusSound = settings.focusSound,
            todaySec = completedToday +
                (state?.takeIf { it.phase == Phase.FOCUS }?.activeElapsedMs(now)?.div(1000) ?: 0),
            dailyGoalMinutes = settings.dailyGoalMinutes,
            examName = settings.examName,
            examDaysLeft = daysUntilExam(settings.examDateEpochDay?.let(LocalDate::ofEpochDay), today),
            longBreakEnabled = settings.longBreakEnabled,
            longBreakEvery = settings.longBreakEvery,
            longBreakMinutes = settings.longBreakMinutes,
            completedInCycle = ctx.cycle,
            game = ctx.game,
            todayPlan = ctx.plan.rows,
            hasPlan = ctx.plan.hasPlan,
            tasks = pending,
            selectedTaskId = validSelection,
            subjects = sel.subjects,
            selectedSubjectId = sel.selectedSubject?.takeIf { id -> sel.subjects.any { it.id == id } },
        )
        when {
            state != null -> base.copy(
                mode = if (state.isPaused) TimerMode.PAUSED else TimerMode.RUNNING,
                phase = state.phase,
                remainingMs = state.remainingMs(now),
                totalMs = state.plannedDurationMs,
                dndActive = state.phase == Phase.FOCUS && state.dndPreviousFilter != null,
                isLongBreak = state.longBreak,
                pausesLeft = state.pausesLeft,
                activeTaskTitle = state.taskId?.let { id -> tasks.firstOrNull { it.id == id }?.title },
                activeSubjectName = state.subjectId?.let { id -> sel.allSubjects.firstOrNull { it.id == id }?.name },
            )
            breakReady -> base.copy(mode = TimerMode.BREAK_READY).let {
                it.copy(remainingMs = it.offeredBreakMinutes * 60_000L, totalMs = it.offeredBreakMinutes * 60_000L)
            }
            else -> base.copy(
                remainingMs = settings.pomodoroMinutes * 60_000L,
                totalMs = settings.pomodoroMinutes * 60_000L,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TimerUiState())

    fun startFocus() = viewModelScope.launch {
        val state = uiState.value
        controller.startFocus(
            state.focusMinutes, state.selectedTaskId, state.selectedSubjectId,
            maxPauses = if (state.hardMode) TimerController.HARD_MODE_MAX_PAUSES else null,
        )
    }

    fun startBreak() = viewModelScope.launch {
        val state = uiState.value
        controller.startBreak(state.offeredBreakMinutes, long = state.longBreakDue)
    }

    fun skipBreak() = viewModelScope.launch { controller.skipBreak(long = uiState.value.longBreakDue) }
    fun pause() = viewModelScope.launch { controller.pause() }
    fun resume() = viewModelScope.launch { controller.resume() }
    fun stop() = viewModelScope.launch { controller.stop() }

    /** Safety net when the countdown reaches zero on screen but the service did not finish it. */
    fun completeIfDue() = viewModelScope.launch { controller.completeIfDue() }

    fun selectSubject(id: String?) {
        selectedSubjectId.value = id
    }

    fun selectTask(id: String?) {
        selectedTaskId.value = id
        // A task that belongs to a subject selects that subject too.
        uiState.value.tasks.firstOrNull { it.id == id }?.subjectId
            ?.takeIf { sid -> uiState.value.subjects.any { it.id == sid } }
            ?.let { selectedSubjectId.value = it }
    }

    fun changeFocusMinutes(delta: Int) = viewModelScope.launch {
        val current = uiState.value.focusMinutes
        // 5-minute steps, aligned to multiples of 5.
        val next = if (delta > 0) (current / 5 + 1) * 5 else ((current + 4) / 5 - 1) * 5
        settingsStore.setPomodoroMinutes(next)
    }

    fun setHardMode(enabled: Boolean) = viewModelScope.launch { settingsStore.setHardMode(enabled) }

    fun setFocusSound(sound: FocusSound) = viewModelScope.launch { settingsStore.setFocusSound(sound) }

    /** One-tap duration presets such as 25/5 or 50/10. */
    fun applyPreset(focus: Int, breakMinutes: Int) = viewModelScope.launch {
        settingsStore.setPomodoroMinutes(focus)
        settingsStore.setBreakMinutes(breakMinutes)
    }

    fun changeBreakMinutes(delta: Int) = viewModelScope.launch {
        settingsStore.setBreakMinutes(uiState.value.breakMinutes + delta)
    }

    private companion object {
        const val TICK_MS = 250L
    }
}
