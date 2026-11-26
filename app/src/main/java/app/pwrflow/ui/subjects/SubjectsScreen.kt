package app.pwrflow.ui.subjects

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import app.pwrflow.R
import app.pwrflow.data.db.SubjectEntity
import app.pwrflow.data.repo.SubjectRepository
import app.pwrflow.ui.appContainer
import app.pwrflow.ui.components.SubScreenScaffold
import kotlinx.coroutines.launch

@Composable
fun SubjectsRoute(onBack: () -> Unit) {
    val repo = appContainer().subjectRepository
    val subjects by repo.observeSubjects().collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val deletedMessage = stringResource(R.string.subjects_deleted)
    SubjectsScreen(
        subjects = subjects,
        snackbar = snackbar,
        onBack = onBack,
        onAdd = { scope.launch { repo.add(it) } },
        onRename = { id, name -> scope.launch { repo.rename(id, name) } },
        onDelete = { id ->
            scope.launch {
                repo.delete(id)
                snackbar.showSnackbar(deletedMessage)
            }
        },
    )
}

@Composable
fun SubjectsScreen(
    subjects: List<SubjectEntity>?,
    snackbar: SnackbarHostState,
    onBack: () -> Unit,
    onAdd: (String) -> Unit,
    onRename: (String, String) -> Unit,
    onDelete: (String) -> Unit,
) {
    var input by rememberSaveable { mutableStateOf("") }
    var renaming by remember { mutableStateOf<SubjectEntity?>(null) }
    var deleting by remember { mutableStateOf<SubjectEntity?>(null) }
    fun submit() {
        if (input.isNotBlank()) {
            onAdd(input)
            input = ""
        }
    }

    SubScreenScaffold(stringResource(R.string.subjects_title), onBack, snackbar) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.take(SubjectRepository.MAX_NAME_LENGTH) },
                    placeholder = { Text(stringResource(R.string.subjects_add_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    modifier = Modifier.weight(1f),
                )
                FilledIconButton(onClick = ::submit, enabled = input.isNotBlank()) {
                    Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.subjects_add))
                }
            }
            if (subjects != null && subjects.isEmpty()) {
                Text(
                    stringResource(R.string.subjects_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
            LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                items(subjects.orEmpty(), key = { it.id }) { subject ->
                    ListItem(
                        headlineContent = { Text(subject.name) },
                        trailingContent = {
                            Row {
                                IconButton(onClick = { renaming = subject }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.subjects_rename))
                                }
                                IconButton(onClick = { deleting = subject }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.subjects_delete))
                                }
                            }
                        },
                    )
                    HorizontalDivider()
                }
            }
        }
    }

    renaming?.let { subject ->
        var name by rememberSaveable(subject.id) { mutableStateOf(subject.name) }
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text(stringResource(R.string.subjects_rename)) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(SubjectRepository.MAX_NAME_LENGTH) },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRename(subject.id, name)
                    renaming = null
                }, enabled = name.isNotBlank()) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    deleting?.let { subject ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.subjects_delete)) },
            text = { Text(stringResource(R.string.subjects_delete_confirm, subject.name)) },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(subject.id)
                    deleting = null
                }) { Text(stringResource(R.string.subjects_delete)) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
