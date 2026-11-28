package app.pwrflow.ui.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.pwrflow.R
import app.pwrflow.data.db.FocusSessionEntity
import app.pwrflow.data.db.SubjectEntity
import app.pwrflow.ui.appContainer
import app.pwrflow.ui.components.SubScreenScaffold
import app.pwrflow.ui.components.SubjectDropdown
import app.pwrflow.ui.stats.currentLocale
import app.pwrflow.ui.stats.dayName
import app.pwrflow.ui.stats.formatDuration
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun HistoryRoute(onBack: () -> Unit) {
    val container = appContainer()
    val sessions by container.sessionRepository.observeSessions().collectAsState(initial = null)
    val allSubjects by container.subjectRepository.observeAllSubjects().collectAsState(initial = emptyList())
    val activeSubjects by container.subjectRepository.observeSubjects().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var adding by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<FocusSessionEntity?>(null) }
    val deletedMsg = stringResource(R.string.history_deleted)
    val undo = stringResource(R.string.undo)
    val addedMsg = stringResource(R.string.manual_added)

    SubScreenScaffold(
        title = stringResource(R.string.history_title),
        onBack = onBack,
        snackbar = snackbar,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { adding = true },
                icon = { Icon(Icons.Outlined.Add, null) },
                text = { Text(stringResource(R.string.manual_title)) },
            )
        },
    ) { padding ->
        HistoryList(
            sessions = sessions,
            subjects = allSubjects,
            modifier = Modifier.padding(padding),
            onEdit = { editing = it },
            onDelete = { session ->
                scope.launch {
                    container.sessionRepository.delete(session.id)
                    snackbar.currentSnackbarData?.dismiss()
                    if (snackbar.showSnackbar(deletedMsg, undo, withDismissAction = true) == SnackbarResult.ActionPerformed) {
                        container.sessionRepository.undoDelete(session.id)
                    }
                }
            },
        )
    }

    editing?.let { session ->
        if (session.manual) {
            ManualSessionDialog(
                subjects = activeSubjects,
                initial = session,
                onSave = { date, start, minutes, subject ->
                    editing = null
                    scope.launch { container.sessionRepository.editManual(session.id, date, start, minutes, subject) }
                },
                onDismiss = { editing = null },
            )
        } else {
            var subject by remember(session.id) { mutableStateOf(session.subjectId) }
            AlertDialog(
                onDismissRequest = { editing = null },
                title = { Text(stringResource(R.string.history_edit)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(R.string.history_edit_timed_note), style = MaterialTheme.typography.bodyMedium)
                        SubjectDropdown(activeSubjects, subject) { subject = it }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        editing = null
                        scope.launch { container.sessionRepository.setSubject(session.id, subject) }
                    }) { Text(stringResource(R.string.save)) }
                },
                dismissButton = { TextButton(onClick = { editing = null }) { Text(stringResource(R.string.cancel)) } },
            )
        }
    }

    if (adding) {
        ManualSessionDialog(
            subjects = activeSubjects,
            onSave = { date, start, minutes, subject ->
                adding = false
                scope.launch {
                    if (container.sessionRepository.addManual(date, start, minutes, subject)) snackbar.showSnackbar(addedMsg)
                }
            },
            onDismiss = { adding = false },
        )
    }
}

@Composable
fun HistoryList(
    sessions: List<FocusSessionEntity>?,
    subjects: List<SubjectEntity>,
    modifier: Modifier = Modifier,
    onEdit: (FocusSessionEntity) -> Unit = {},
    onDelete: (FocusSessionEntity) -> Unit,
) {
    val zone = ZoneId.systemDefault()
    val locale = currentLocale()
    val res = LocalContext.current.resources
    val names = subjects.associate { it.id to it.name }
    val time = DateTimeFormatter.ofPattern("HH:mm")
    if (sessions != null && sessions.isEmpty()) {
        Box(modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.history_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    val byDay = sessions.orEmpty()
        .sortedByDescending { it.startTime }
        .groupBy { Instant.ofEpochMilli(it.startTime).atZone(zone).toLocalDate() }
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
        byDay.forEach { (day, items) ->
            item(key = "h$day") {
                Text(
                    "${dayName(day, locale)} · ${formatDuration(res, items.sumOf { it.actualDurationSec })}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
                )
            }
            items(items, key = { it.id }) { s ->
                val start = Instant.ofEpochMilli(s.startTime).atZone(zone)
                val end = Instant.ofEpochMilli(s.endTime).atZone(zone)
                ListItem(
                    modifier = Modifier.clickable { onEdit(s) },
                    headlineContent = {
                        Text("${time.format(start)}–${time.format(end)} · ${formatDuration(res, s.actualDurationSec)}")
                    },
                    supportingContent = {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(s.subjectId?.let { names[it] } ?: stringResource(R.string.subject_none))
                            if (s.manual) SuggestionChip(onClick = {}, label = { Text(stringResource(R.string.history_manual)) })
                            if (!s.completed) SuggestionChip(onClick = {}, label = { Text(stringResource(R.string.history_incomplete)) })
                        }
                    },
                    trailingContent = {
                        IconButton(onClick = { onDelete(s) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.history_delete))
                        }
                    },
                )
                HorizontalDivider()
            }
        }
    }
}
