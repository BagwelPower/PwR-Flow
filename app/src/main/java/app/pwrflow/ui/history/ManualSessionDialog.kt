package app.pwrflow.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.pwrflow.R
import app.pwrflow.data.db.SubjectEntity
import app.pwrflow.data.repo.SessionRepository
import app.pwrflow.ui.stats.currentLocale
import app.pwrflow.ui.stats.formatDuration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private const val DAY_MS = 86_400_000L

private enum class Picker { NONE, DATE, TIME }

/** Add study time done away from the app. The entry must end in the past. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualSessionDialog(
    subjects: List<SubjectEntity>,
    onSave: (date: LocalDate, startMinute: Int, durationMinutes: Int, subjectId: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val now = remember { LocalTimeNow() }
    var dateEpochDay by rememberSaveable { mutableLongStateOf(now.date.toEpochDay()) }
    var duration by rememberSaveable { mutableIntStateOf(60) }
    // Default start: so that a one-hour session ends roughly now.
    var startMinute by rememberSaveable { mutableIntStateOf(((now.minuteOfDay - 60) / 5 * 5).coerceAtLeast(0)) }
    var subjectId by rememberSaveable { mutableStateOf<String?>(null) }
    var picker by rememberSaveable { mutableStateOf(Picker.NONE) }
    val locale = currentLocale()
    val res = LocalContext.current.resources

    val date = LocalDate.ofEpochDay(dateEpochDay)
    val valid = SessionRepository.validateManual(date, startMinute, duration, ZoneId.systemDefault(), System.currentTimeMillis()) != null

    when (picker) {
        Picker.DATE -> {
            val today = now.date.toEpochDay()
            val state = rememberDatePickerState(
                initialSelectedDateMillis = dateEpochDay * DAY_MS,
                selectableDates = object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis / DAY_MS <= today
                },
            )
            DatePickerDialog(
                onDismissRequest = { picker = Picker.NONE },
                confirmButton = {
                    TextButton(onClick = {
                        state.selectedDateMillis?.let { dateEpochDay = Math.floorDiv(it, DAY_MS) }
                        picker = Picker.NONE
                    }) { Text(stringResource(R.string.save)) }
                },
                dismissButton = { TextButton(onClick = { picker = Picker.NONE }) { Text(stringResource(R.string.cancel)) } },
            ) { DatePicker(state = state) }
            return
        }
        Picker.TIME -> {
            val state = rememberTimePickerState(initialHour = startMinute / 60, initialMinute = startMinute % 60, is24Hour = true)
            AlertDialog(
                onDismissRequest = { picker = Picker.NONE },
                text = { TimePicker(state = state) },
                confirmButton = {
                    TextButton(onClick = {
                        startMinute = state.hour * 60 + state.minute
                        picker = Picker.NONE
                    }) { Text(stringResource(R.string.save)) }
                },
                dismissButton = { TextButton(onClick = { picker = Picker.NONE }) { Text(stringResource(R.string.cancel)) } },
            )
            return
        }
        Picker.NONE -> Unit
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.manual_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.manual_desc), style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { picker = Picker.DATE }, modifier = Modifier.weight(1.4f)) {
                        Text(DateTimeFormatter.ofPattern("d MMM yyyy", locale).format(date), maxLines = 1)
                    }
                    OutlinedButton(onClick = { picker = Picker.TIME }, modifier = Modifier.weight(1f)) {
                        Text(LocalTime.of(startMinute / 60, startMinute % 60).toString(), maxLines = 1)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.manual_duration), modifier = Modifier.weight(1f))
                    FilledTonalIconButton(onClick = { duration = (duration - 15).coerceIn(SessionRepository.MANUAL_DURATION_RANGE) }) {
                        Icon(Icons.Outlined.Remove, stringResource(R.string.decrease))
                    }
                    Text(formatDuration(res, duration * 60L), textAlign = TextAlign.Center, modifier = Modifier.width(88.dp))
                    FilledTonalIconButton(onClick = { duration = (duration + 15).coerceIn(SessionRepository.MANUAL_DURATION_RANGE) }) {
                        Icon(Icons.Outlined.Add, stringResource(R.string.increase))
                    }
                }
                if (subjects.isNotEmpty()) SubjectDropdown(subjects, subjectId) { subjectId = it }
                if (!valid) {
                    Text(stringResource(R.string.manual_invalid), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(date, startMinute, duration, subjectId) }, enabled = valid) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubjectDropdown(subjects: List<SubjectEntity>, selectedId: String?, onSelect: (String?) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val none = stringResource(R.string.subject_none)
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = subjects.firstOrNull { it.id == selectedId }?.name ?: none,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(stringResource(R.string.subject_label)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text(none) }, onClick = { onSelect(null); expanded = false })
            subjects.forEach { s ->
                DropdownMenuItem(text = { Text(s.name) }, onClick = { onSelect(s.id); expanded = false })
            }
        }
    }
}

private class LocalTimeNow {
    val date: LocalDate = LocalDate.now()
    val minuteOfDay: Int = LocalTime.now().let { it.hour * 60 + it.minute }
}
