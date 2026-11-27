package app.pwrflow.ui.profile

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.pwrflow.R
import app.pwrflow.domain.profile.LevelGroup
import app.pwrflow.domain.profile.StudyLevel

@StringRes
fun levelLabel(level: StudyLevel): Int = when (level) {
    StudyLevel.GRADE_5 -> R.string.level_5
    StudyLevel.GRADE_6 -> R.string.level_6
    StudyLevel.GRADE_7 -> R.string.level_7
    StudyLevel.GRADE_8 -> R.string.level_8
    StudyLevel.GRADE_9 -> R.string.level_9
    StudyLevel.GRADE_10 -> R.string.level_10
    StudyLevel.GRADE_11 -> R.string.level_11
    StudyLevel.GRADE_12 -> R.string.level_12
    StudyLevel.GRADUATE_YKS -> R.string.level_graduate_yks
    StudyLevel.KPSS -> R.string.level_kpss
    StudyLevel.ALES -> R.string.level_ales
}

@StringRes
private fun groupLabel(group: LevelGroup): Int = when (group) {
    LevelGroup.MIDDLE -> R.string.level_group_middle
    LevelGroup.HIGH -> R.string.level_group_high
    LevelGroup.GRADUATE -> R.string.level_group_graduate
}

/** Chips grouped as middle school / high school / graduate. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LevelChips(selected: StudyLevel?, onSelect: (StudyLevel) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LevelGroup.entries.forEach { group ->
            Text(stringResource(groupLabel(group)), style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudyLevel.entries.filter { it.group == group }.forEach { level ->
                    FilterChip(
                        selected = level == selected,
                        onClick = { onSelect(level) },
                        label = { Text(stringResource(levelLabel(level))) },
                    )
                }
            }
        }
    }
}

/** First-launch question. Can be changed later in Settings. */
@Composable
fun OnboardingScreen(onDone: (StudyLevel) -> Unit) {
    var selectedName by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = StudyLevel.parse(selectedName)
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.onboarding_title), style = MaterialTheme.typography.headlineMedium)
            Text(
                stringResource(R.string.onboarding_text),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LevelChips(selected) { selectedName = it.name }
            Button(onClick = { selected?.let(onDone) }, enabled = selected != null, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.onboarding_continue))
            }
            Text(
                stringResource(R.string.onboarding_later),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun LevelDialog(current: StudyLevel?, onSave: (StudyLevel) -> Unit, onDismiss: () -> Unit) {
    var selectedName by rememberSaveable { mutableStateOf(current?.name) }
    val selected = StudyLevel.parse(selectedName)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_level)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.settings_level_change_note), style = MaterialTheme.typography.bodyMedium)
                LevelChips(selected) { selectedName = it.name }
            }
        },
        confirmButton = {
            TextButton(onClick = { selected?.let(onSave) }, enabled = selected != null && selected != current) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
