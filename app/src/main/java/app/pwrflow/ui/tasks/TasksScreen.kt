package app.pwrflow.ui.tasks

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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.pwrflow.R
import app.pwrflow.ui.components.Tip
import app.pwrflow.ui.components.TipCard
import app.pwrflow.domain.goal.TaskRepeat
import app.pwrflow.data.db.TaskEntity
import app.pwrflow.data.repo.TaskRepository
import app.pwrflow.ui.appContainer
import app.pwrflow.domain.goal.DueStatus
import app.pwrflow.domain.goal.dueStatus
import app.pwrflow.ui.stats.currentLocale
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

@Composable
fun TasksRoute() {
    val container = appContainer()
    val vm: TasksViewModel = viewModel(
        factory = viewModelFactory { initializer { TasksViewModel(container.taskRepository, container.subjectRepository) } },
    )
    val state by vm.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val deletedMessage = stringResource(R.string.tasks_deleted)
    val undoLabel = stringResource(R.string.undo)

    var editing by remember { mutableStateOf<TaskEntity?>(null) }
    Box(Modifier.fillMaxSize()) {
        TasksScreen(
            state = state,
            onEdit = { editing = it },
            onAdd = vm::add,
            onToggle = vm::toggle,
            onDelete = { task ->
                vm.delete(task.id)
                scope.launch {
                    snackbar.currentSnackbarData?.dismiss()
                    val result = snackbar.showSnackbar(deletedMessage, actionLabel = undoLabel, withDismissAction = true)
                    if (result == SnackbarResult.ActionPerformed) vm.undoDelete(task.id)
                }
            },
        )
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
    editing?.let { task ->
        TaskEditDialog(
            task = task,
            subjects = state.subjects,
            onSave = { title, subject, due, repeat ->
                vm.edit(task.id, title, subject, due, repeat)
                editing = null
            },
            onDismiss = { editing = null },
        )
    }
}

/** "Matematik · Yarın" line under a task, or null when there is nothing to show. */
private fun taskDetails(task: TaskEntity, names: Map<String, String>): (@Composable () -> Unit)? {
    val repeat = TaskRepeat.parse(task.repeat)
    if (task.subjectId == null && task.dueDateEpochDay == null && repeat == TaskRepeat.NONE) return null
    return {
        val today = LocalDate.now()
        val due = task.dueDateEpochDay?.let { dueStatus(LocalDate.ofEpochDay(it), today) }
        val dueText = due?.let { dueLabel(it) }
        val subject = task.subjectId?.let { names[it] }
        val repeatText = if (repeat != TaskRepeat.NONE) "🔁 " + stringResource(repeatLabel(repeat)) else null
        Text(
            listOfNotNull(subject, repeatText, dueText).joinToString(" · "),
            color = if (due is DueStatus.Overdue && !task.done) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun dueLabel(status: DueStatus): String {
    val locale = currentLocale()
    return when (status) {
        is DueStatus.Overdue -> pluralStringResource(R.plurals.tasks_overdue, status.days.toInt(), status.days.toInt())
        DueStatus.Today -> stringResource(R.string.tasks_due_today)
        DueStatus.Tomorrow -> stringResource(R.string.tasks_due_tomorrow)
        is DueStatus.InDays -> pluralStringResource(R.plurals.tasks_due_in, status.days.toInt(), status.days.toInt())
        is DueStatus.Later -> DateTimeFormatter.ofPattern("d MMM", locale).format(status.date)
    }
}

@Composable
fun TasksScreen(
    state: TasksUiState,
    onEdit: (TaskEntity) -> Unit = {},
    onAdd: (String) -> Unit,
    onToggle: (TaskEntity) -> Unit,
    onDelete: (TaskEntity) -> Unit,
) {
    var input by rememberSaveable { mutableStateOf("") }
    fun submit() {
        if (input.isNotBlank()) {
            onAdd(input)
            input = ""
        }
    }

    Column(Modifier.fillMaxSize()) {
        Text(
            stringResource(R.string.nav_tasks),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp),
        )
        TipCard(Tip.TASKS, Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp))
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it.take(TaskRepository.MAX_TITLE_LENGTH) },
                placeholder = { Text(stringResource(R.string.tasks_add_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier.weight(1f),
            )
            FilledIconButton(onClick = ::submit, enabled = input.isNotBlank()) {
                Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.tasks_add))
            }
        }

        if (!state.loading && state.tasks.isEmpty()) {
            Column(
                Modifier.fillMaxSize().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    Icons.AutoMirrored.Outlined.PlaylistAdd,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    stringResource(R.string.tasks_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(bottom = 80.dp)) {
                items(state.tasks, key = { it.id }) { task ->
                    ListItem(
                        modifier = Modifier.animateItem().clickable { onEdit(task) },
                        supportingContent = taskDetails(task, state.subjectNames),
                        headlineContent = {
                            Text(
                                task.title,
                                textDecoration = if (task.done) TextDecoration.LineThrough else null,
                                color = if (task.done) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        },
                        leadingContent = {
                            Checkbox(checked = task.done, onCheckedChange = { onToggle(task) })
                        },
                        trailingContent = {
                            IconButton(onClick = { onDelete(task) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.tasks_delete))
                            }
                        },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}
