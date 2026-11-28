package app.pwrflow.ui.tasks

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.pwrflow.R
import app.pwrflow.data.db.SubjectEntity
import app.pwrflow.data.db.TaskEntity
import app.pwrflow.data.repo.TaskRepository
import app.pwrflow.domain.goal.TaskRepeat
import app.pwrflow.ui.components.SubjectDropdown
import app.pwrflow.ui.stats.currentLocale
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private const val DAY_MS = 86_400_000L

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskEditDialog(
    task: TaskEntity,
    subjects: List<SubjectEntity>,
    onSave: (title: String, subjectId: String?, due: Long?, repeat: TaskRepeat) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by rememberSaveable(task.id) { mutableStateOf(task.title) }
    var subjectId by rememberSaveable(task.id) { mutableStateOf(task.subjectId) }
    var due by rememberSaveable(task.id) { mutableStateOf(task.dueDateEpochDay) }
    var repeat by rememberSaveable(task.id) { mutableStateOf(TaskRepeat.parse(task.repeat)) }
    var picking by rememberSaveable { mutableStateOf(false) }
    val locale = currentLocale()

    if (picking) {
        val state = rememberDatePickerState(initialSelectedDateMillis = (due ?: LocalDate.now().toEpochDay()) * DAY_MS)
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { due = Math.floorDiv(it, DAY_MS) }
                    picking = false
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text(stringResource(R.string.cancel)) } },
        ) { DatePicker(state = state) }
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.tasks_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(TaskRepository.MAX_TITLE_LENGTH) },
                    label = { Text(stringResource(R.string.tasks_title_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (subjects.isNotEmpty()) SubjectDropdown(subjects, subjectId) { subjectId = it }
                Text(stringResource(R.string.tasks_repeat), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TaskRepeat.entries.forEach { r ->
                        FilterChip(
                            selected = repeat == r,
                            onClick = { repeat = r },
                            label = { Text(stringResource(repeatLabel(r)), maxLines = 1) },
                        )
                    }
                }
                // Recurring tasks come back on their own, so they have no due date.
                if (repeat == TaskRepeat.NONE) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { picking = true }, modifier = Modifier.weight(1f)) {
                        Text(
                            due?.let { stringResource(R.string.tasks_due_on, DateTimeFormatter.ofPattern("d MMM yyyy", locale).format(LocalDate.ofEpochDay(it))) }
                                ?: stringResource(R.string.tasks_add_due),
                            maxLines = 1,
                        )
                    }
                    if (due != null) TextButton(onClick = { due = null }) { Text(stringResource(R.string.remove)) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(title, subjectId, due.takeIf { repeat == TaskRepeat.NONE }, repeat) }, enabled = title.isNotBlank()) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@StringRes
fun repeatLabel(repeat: TaskRepeat): Int = when (repeat) {
    TaskRepeat.NONE -> R.string.tasks_repeat_none
    TaskRepeat.DAILY -> R.string.tasks_repeat_daily
    TaskRepeat.WEEKLY -> R.string.tasks_repeat_weekly
}
