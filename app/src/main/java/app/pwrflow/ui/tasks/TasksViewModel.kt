package app.fokuskutusu.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.fokuskutusu.data.db.TaskEntity
import app.fokuskutusu.data.repo.TaskRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TasksUiState(
    val loading: Boolean = true,
    val tasks: List<TaskEntity> = emptyList(),
)

class TasksViewModel(private val repository: TaskRepository) : ViewModel() {
    val uiState: StateFlow<TasksUiState> = repository.observeTasks()
        .map { TasksUiState(loading = false, tasks = it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TasksUiState())

    fun add(title: String) = viewModelScope.launch { repository.add(title) }
    fun toggle(task: TaskEntity) = viewModelScope.launch { repository.setDone(task.id, !task.done) }
    fun delete(id: String) = viewModelScope.launch { repository.delete(id) }
    fun undoDelete(id: String) = viewModelScope.launch { repository.undoDelete(id) }
}
