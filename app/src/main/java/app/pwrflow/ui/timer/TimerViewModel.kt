package app.pwrflow.ui.timer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.pwrflow.data.db.TaskEntity
import app.pwrflow.data.db.SubjectEntity
import app.pwrflow.data.repo.SubjectRepository
import app.pwrflow.data.repo.TaskRepository
import app.pwrflow.data.settings.AppSettings
import app.pwrflow.data.settings.SettingsStore
import app.pwrflow.domain.timer.Phase
import app.pwrflow.service.TimerController
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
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
) {
    val progress: Float get() = if (totalMs <= 0) 0f else 1f - remainingMs.toFloat() / totalMs
}

class TimerViewModel(
    private val controller: TimerController,
    private val settingsStore: SettingsStore,
    taskRepository: TaskRepository,
    subjectRepository: SubjectRepository,
    private val clock: () -> Long = System::currentTimeMillis,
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

    val uiState: StateFlow<TimerUiState> = combine(
        controller.state,
        controller.breakReady,
        settingsStore.settings,
        selection,
        ticker,
    ) { state, breakReady, settings, sel, now ->
        val tasks = sel.tasks
        val pending = tasks.filter { !it.done }
        val validSelection = sel.selectedTask?.takeIf { id -> pending.any { it.id == id } }
        val base = TimerUiState(
            focusMinutes = settings.pomodoroMinutes,
            breakMinutes = settings.breakMinutes,
            hardMode = settings.hardMode,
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
                activeTaskTitle = state.taskId?.let { id -> tasks.firstOrNull { it.id == id }?.title },
                activeSubjectName = state.subjectId?.let { id -> sel.allSubjects.firstOrNull { it.id == id }?.name },
            )
            breakReady -> base.copy(
                mode = TimerMode.BREAK_READY,
                remainingMs = settings.breakMinutes * 60_000L,
                totalMs = settings.breakMinutes * 60_000L,
            )
            else -> base.copy(
                remainingMs = settings.pomodoroMinutes * 60_000L,
                totalMs = settings.pomodoroMinutes * 60_000L,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TimerUiState())

    fun startFocus() = viewModelScope.launch {
        val state = uiState.value
        controller.startFocus(state.focusMinutes, state.selectedTaskId, state.selectedSubjectId)
    }

    fun startBreak() = viewModelScope.launch { controller.startBreak(uiState.value.breakMinutes) }
    fun skipBreak() = viewModelScope.launch { controller.skipBreak() }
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
    }

    fun changeFocusMinutes(delta: Int) = viewModelScope.launch {
        val current = uiState.value.focusMinutes
        // 5-minute steps, aligned to multiples of 5.
        val next = if (delta > 0) (current / 5 + 1) * 5 else ((current + 4) / 5 - 1) * 5
        settingsStore.setPomodoroMinutes(next)
    }

    fun setHardMode(enabled: Boolean) = viewModelScope.launch { settingsStore.setHardMode(enabled) }

    fun changeBreakMinutes(delta: Int) = viewModelScope.launch {
        settingsStore.setBreakMinutes(uiState.value.breakMinutes + delta)
    }

    private companion object {
        const val TICK_MS = 250L
    }
}
