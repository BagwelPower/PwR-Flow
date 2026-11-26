package app.pwrflow.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.pwrflow.R
import app.pwrflow.data.settings.AppSettings
import app.pwrflow.ui.stats.currentLocale
import app.pwrflow.ui.stats.formatDuration
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private const val DAY_MS = 86_400_000L

/** Daily goal in 15-minute steps; 0 turns it off. */
@Composable
fun DailyGoalDialog(currentMinutes: Int, onSave: (Int) -> Unit, onDismiss: () -> Unit) {
    var minutes by rememberSaveable { mutableIntStateOf(currentMinutes) }
    val res = LocalContext.current.resources
    val range = AppSettings.DAILY_GOAL_RANGE
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_goal)) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.settings_goal_desc))
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalIconButton(onClick = { minutes = (minutes - 15).coerceIn(range) }, enabled = minutes > range.first) {
                        Icon(Icons.Outlined.Remove, stringResource(R.string.decrease))
                    }
                    Text(
                        if (minutes == 0) stringResource(R.string.settings_goal_off) else formatDuration(res, minutes * 60L),
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(140.dp),
                    )
                    FilledTonalIconButton(onClick = { minutes = (minutes + 15).coerceIn(range) }, enabled = minutes < range.last) {
                        Icon(Icons.Outlined.Add, stringResource(R.string.increase))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(minutes) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Exam name + date. The date is chosen by the user; the app ships no hard-coded exam dates. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamCountdownDialog(
    currentName: String,
    currentDate: Long?,
    onSave: (String, Long?) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(currentName) }
    var date by rememberSaveable { mutableStateOf(currentDate) }
    var picking by rememberSaveable { mutableStateOf(false) }
    val locale = currentLocale()
    val today = LocalDate.now().toEpochDay()

    if (picking) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = (date ?: today) * DAY_MS,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis / DAY_MS >= today
            },
        )
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { date = Math.floorDiv(it, DAY_MS) }
                    picking = false
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text(stringResource(R.string.cancel)) } },
        ) { DatePicker(state = pickerState) }
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_exam)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(AppSettings.EXAM_NAME_MAX) },
                    label = { Text(stringResource(R.string.settings_exam_name)) },
                    singleLine = true,
                )
                OutlinedButton(onClick = { picking = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        date?.let { DateTimeFormatter.ofPattern("d MMMM yyyy", locale).format(LocalDate.ofEpochDay(it)) }
                            ?: stringResource(R.string.settings_exam_pick_date),
                    )
                }
                if (date != null) {
                    TextButton(onClick = { date = null }) { Text(stringResource(R.string.remove)) }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(name, date) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
fun LongBreakDialog(
    enabled: Boolean,
    minutes: Int,
    every: Int,
    onSave: (Boolean, Int, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var on by rememberSaveable { mutableStateOf(enabled) }
    var length by rememberSaveable { mutableIntStateOf(minutes) }
    var count by rememberSaveable { mutableIntStateOf(every) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_long_break)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    Modifier.fillMaxWidth().toggleable(value = on, role = Role.Switch, onValueChange = { on = it }),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.settings_long_break_enabled), modifier = Modifier.weight(1f))
                    Switch(checked = on, onCheckedChange = null)
                }
                Stepper(
                    label = stringResource(R.string.settings_long_break_minutes),
                    value = stringResource(R.string.minutes_short, length),
                    enabled = on,
                    onMinus = { length = (length - 5).coerceIn(AppSettings.LONG_BREAK_RANGE) },
                    onPlus = { length = (length + 5).coerceIn(AppSettings.LONG_BREAK_RANGE) },
                )
                Stepper(
                    label = stringResource(R.string.settings_long_break_every),
                    value = count.toString(),
                    enabled = on,
                    onMinus = { count = (count - 1).coerceIn(AppSettings.LONG_BREAK_EVERY_RANGE) },
                    onPlus = { count = (count + 1).coerceIn(AppSettings.LONG_BREAK_EVERY_RANGE) },
                )
            }
        },
        confirmButton = { TextButton(onClick = { onSave(on, length, count) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun Stepper(label: String, value: String, enabled: Boolean, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        FilledTonalIconButton(onClick = onMinus, enabled = enabled) { Icon(Icons.Outlined.Remove, stringResource(R.string.decrease)) }
        Text(value, textAlign = TextAlign.Center, modifier = Modifier.width(64.dp))
        FilledTonalIconButton(onClick = onPlus, enabled = enabled) { Icon(Icons.Outlined.Add, stringResource(R.string.increase)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderDialog(enabled: Boolean, minuteOfDay: Int, onSave: (Boolean, Int) -> Unit, onDismiss: () -> Unit) {
    var on by rememberSaveable { mutableStateOf(enabled) }
    var minute by rememberSaveable { mutableIntStateOf(minuteOfDay) }
    var pickingTime by rememberSaveable { mutableStateOf(false) }
    if (pickingTime) {
        val state = rememberTimePickerState(initialHour = minute / 60, initialMinute = minute % 60, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickingTime = false },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    minute = state.hour * 60 + state.minute
                    pickingTime = false
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton(onClick = { pickingTime = false }) { Text(stringResource(R.string.cancel)) } },
        )
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_reminder)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.settings_reminder_desc), style = MaterialTheme.typography.bodyMedium)
                Row(
                    Modifier.fillMaxWidth().toggleable(value = on, role = Role.Switch, onValueChange = { on = it }),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.settings_reminder_enabled), modifier = Modifier.weight(1f))
                    Switch(checked = on, onCheckedChange = null)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.settings_reminder_time), modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = { pickingTime = true }, enabled = on) { Text(formatMinuteOfDay(minute)) }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(on, minute) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

fun formatMinuteOfDay(minute: Int): String = String.format(java.util.Locale.ROOT, "%02d:%02d", minute / 60, minute % 60)
