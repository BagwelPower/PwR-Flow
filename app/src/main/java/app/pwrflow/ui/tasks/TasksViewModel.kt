package app.pwrflow.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.pwrflow.data.db.SubjectEntity
import app.pwrflow.data.db.TaskEntity
import app.pwrflow.data.repo.SubjectRepository
import app.pwrflow.data.repo.TaskRepository
import app.pwrflow.domain.goal.TaskRepeat
import app.pwrflow.domain.goal.TaskSchedule
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class TasksUiState(
    val loading: Boolean = true,
    val tasks: List<TaskEntity> = emptyList(),
    /** Active subjects to choose from. */
    val subjects: List<SubjectEntity> = emptyList(),
    /** Subject id -> name, including deleted subjects. */
    val subjectNames: Map<String, String> = emptyMap(),
)

class TasksViewModel(
    private val repository: TaskRepository,
    subjectRepository: SubjectRepository? = null,
    private val today: () -> LocalDate = LocalDate::now,
) : ViewModel() {
    val uiState: StateFlow<TasksUiState> = combine(
        repository.observeTasks(),
        subjectRepository?.observeSubjects() ?: flowOf(emptyList()),
        subjectRepository?.observeAllSubjects() ?: flowOf(emptyList()),
    ) { tasks, active, all ->
        TasksUiState(loading = false, tasks = TaskSchedule.forToday(tasks, today()), subjects = active, subjectNames = all.associate { it.id to it.name })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TasksUiState())

    fun add(title: String) = viewModelScope.launch { repository.add(title) }
    /** [task] comes from [uiState], so for recurring tasks `done` already means "done this period". */
    fun toggle(task: TaskEntity) = viewModelScope.launch { repository.setDone(task.id, !task.done, today()) }
    fun delete(id: String) = viewModelScope.launch { repository.delete(id) }
    fun undoDelete(id: String) = viewModelScope.launch { repository.undoDelete(id) }
    fun edit(id: String, title: String, subjectId: String?, due: Long?, repeat: TaskRepeat = TaskRepeat.NONE) = viewModelScope.launch {
        repository.edit(id, title, subjectId, due, repeat)
    }
}
