package app.pwrflow.ui.exams

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.FilterChip
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.pwrflow.R
import app.pwrflow.data.repo.ExamResult
import app.pwrflow.domain.exam.ExamSections
import app.pwrflow.domain.exam.ExamType
import app.pwrflow.domain.exam.SectionResult
import app.pwrflow.domain.profile.StudyLevel
import kotlinx.coroutines.flow.map
import app.pwrflow.ui.appContainer
import app.pwrflow.ui.components.SubScreenScaffold
import app.pwrflow.ui.stats.currentLocale
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private const val DAY_MS = 86_400_000L

@Composable
fun ExamEditorRoute(examId: String?, onDone: () -> Unit) {
    val container = appContainer()
    val repo = container.examRepository
    val levelFlow = remember { container.settingsStore.settings.map { it.studyLevel ?: StudyLevel.LEGACY_DEFAULT } }
    val level by levelFlow.collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    var existing by remember { mutableStateOf<ExamResult?>(null) }
    var loaded by remember { mutableStateOf(examId == null) }
    LaunchedEffect(examId) {
        if (examId != null) {
            existing = repo.observeExams().first().firstOrNull { it.id == examId }
            loaded = true
        }
    }
    val currentLevel = level
    if (!loaded || currentLevel == null) return
    ExamEditorScreen(
        existing = existing,
        types = currentLevel.orderedExamTypes,
        onBack = onDone,
        onSave = { type, name, date, sections ->
            scope.launch {
                if (repo.save(existing?.id, type, name, date, sections, existing?.createdAt)) onDone()
            }
        },
        onDelete = existing?.let { e -> { scope.launch { repo.delete(e.id); onDone() } } },
    )
}

/** Raw text input per section so partially typed numbers are kept as they are. */
private data class SectionInput(val correct: String = "", val wrong: String = "")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamEditorScreen(
    existing: ExamResult?,
    /** Selectable exam types; the first is the default for a new result. */
    types: List<ExamType> = ExamType.entries,
    onBack: () -> Unit,
    onSave: (ExamType, String, LocalDate, List<SectionResult>) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val locale = currentLocale()
    var typeName by rememberSaveable { mutableStateOf(existing?.type?.name ?: types.first().name) }
    val type = ExamType.parse(typeName)
    var name by rememberSaveable { mutableStateOf(existing?.name ?: "") }
    var dateEpochDay by rememberSaveable { mutableStateOf(existing?.date?.toEpochDay() ?: LocalDate.now().toEpochDay()) }
    var pickingDate by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val inputs = remember(typeName) {
        mutableStateListOf<SectionInput>().apply {
            type.sections.forEach { section ->
                val prev = existing?.takeIf { it.type == type }?.sections?.firstOrNull { it.key == section.key }
                add(prev?.let { SectionInput(it.correct.toString(), it.wrong.toString()) } ?: SectionInput())
            }
        }
    }

    // Sections left completely blank were not taken and are not stored.
    val results = type.sections.mapIndexedNotNull { i, section ->
        val input = inputs[i]
        if (input.correct.isBlank() && input.wrong.isBlank()) null
        else SectionResult(section.key, input.correct.toIntOrNull() ?: 0, input.wrong.toIntOrNull() ?: 0)
    }
    val invalidKey = ExamSections.firstInvalid(type, results)
    val canSave = results.isNotEmpty() && invalidKey == null

    SubScreenScaffold(
        title = stringResource(if (existing == null) R.string.exams_add else R.string.exams_edit),
        onBack = onBack,
        actions = {
            if (onDelete != null) {
                IconButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.exams_delete))
                }
            }
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(types, key = { it.name }) { t ->
                    FilterChip(selected = t == type, onClick = { typeName = t.name }, label = { Text(typeLabel(t)) })
                }
            }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(60) },
                label = { Text(stringResource(R.string.exams_name)) },
                placeholder = { Text(stringResource(R.string.exams_name_hint, typeLabel(type))) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedButton(onClick = { pickingDate = true }, modifier = Modifier.fillMaxWidth()) {
                Text(DateTimeFormatter.ofPattern("d MMMM yyyy", locale).format(LocalDate.ofEpochDay(dateEpochDay)))
            }
            Text(stringResource(R.string.exams_sections_hint, type.wrongPerCorrect), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            type.sections.forEachIndexed { i, section ->
                val input = inputs[i]
                val result = results.firstOrNull { it.key == section.key }
                val isInvalid = section.key == invalidKey
                Column {
                    Text(
                        stringResource(R.string.exams_section_title, stringResource(sectionLabel(section.key)), section.questionCount),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumberField(stringResource(R.string.exams_correct), input.correct, isInvalid, Modifier.weight(1f)) {
                            inputs[i] = input.copy(correct = it)
                        }
                        NumberField(stringResource(R.string.exams_wrong), input.wrong, isInvalid, Modifier.weight(1f)) {
                            inputs[i] = input.copy(wrong = it)
                        }
                        Text(
                            result?.let { formatNet(it.net(type)) } ?: "–",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.width(56.dp),
                        )
                    }
                    if (isInvalid) {
                        Text(
                            stringResource(R.string.exams_too_many, section.questionCount),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.exams_total_net), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(formatNet(ExamSections.totalNet(type, results)), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = { onSave(type, name, LocalDate.ofEpochDay(dateEpochDay), results) },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.save)) }
        }
    }

    if (pickingDate) {
        val today = LocalDate.now().toEpochDay()
        val state = rememberDatePickerState(
            initialSelectedDateMillis = dateEpochDay * DAY_MS,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis / DAY_MS <= today
            },
        )
        DatePickerDialog(
            onDismissRequest = { pickingDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { dateEpochDay = Math.floorDiv(it, DAY_MS) }
                    pickingDate = false
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton(onClick = { pickingDate = false }) { Text(stringResource(R.string.cancel)) } },
        ) { DatePicker(state = state) }
    }

    if (confirmDelete && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.exams_delete)) },
            text = { Text(stringResource(R.string.exams_delete_confirm)) },
            confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete() }) { Text(stringResource(R.string.exams_delete)) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun NumberField(label: String, value: String, isError: Boolean, modifier: Modifier, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.filter(Char::isDigit).take(3)) },
        label = { Text(label) },
        singleLine = true,
        isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
    )
}
