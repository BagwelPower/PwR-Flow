package app.pwrflow.ui.settings

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.pwrflow.R
import app.pwrflow.data.settings.AppSettings
import app.pwrflow.domain.goal.BackupFrequency
import app.pwrflow.ui.stats.currentLocale
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Human-readable name of a chosen folder, or null if it cannot be read (e.g. access revoked). */
fun folderName(context: Context, tree: String?): String? = tree?.let {
    runCatching {
        val uri = Uri.parse(it)
        val doc = DocumentsContract.buildDocumentUriUsingTree(uri, DocumentsContract.getTreeDocumentId(uri))
        context.contentResolver.query(doc, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null as Bundle?, null)?.use { c ->
            val col = c.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            if (col >= 0 && c.moveToFirst()) c.getString(col) else null
        }
    }.getOrNull()
}

@Composable
fun autoBackupSummary(settings: AppSettings): String {
    val locale = currentLocale()
    if (settings.autoBackupUri == null) return stringResource(R.string.settings_goal_off)
    if (settings.autoBackupFailed) return stringResource(R.string.auto_backup_status_failed)
    val frequency = stringResource(if (settings.autoBackupFrequency == BackupFrequency.DAILY) R.string.auto_backup_daily else R.string.auto_backup_weekly)
    val last = settings.lastAutoBackupAt?.let {
        DateTimeFormatter.ofPattern("d MMM HH:mm", locale).format(Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()))
    }
    return if (last != null) stringResource(R.string.auto_backup_status_last, frequency, last) else frequency
}

@Composable
fun AutoBackupDialog(
    settings: AppSettings,
    onPickFolder: () -> Unit,
    onFrequency: (BackupFrequency) -> Unit,
    onBackupNow: () -> Unit,
    onTurnOff: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val folder = folderName(context, settings.autoBackupUri)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.auto_backup_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.auto_backup_desc), style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(onClick = onPickFolder, modifier = Modifier.fillMaxWidth()) {
                    Text(folder?.let { stringResource(R.string.auto_backup_folder, it) } ?: stringResource(R.string.auto_backup_pick_folder))
                }
                if (settings.autoBackupUri != null) {
                    BackupFrequency.entries.forEach { f ->
                        Row(
                            Modifier.fillMaxWidth().selectable(
                                selected = f == settings.autoBackupFrequency, role = Role.RadioButton, onClick = { onFrequency(f) },
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = f == settings.autoBackupFrequency, onClick = null)
                            Text(stringResource(if (f == BackupFrequency.DAILY) R.string.auto_backup_daily else R.string.auto_backup_weekly))
                        }
                    }
                    Text(
                        autoBackupSummary(settings),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (settings.autoBackupFailed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onBackupNow) { Text(stringResource(R.string.auto_backup_now)) }
                        TextButton(onClick = onTurnOff) { Text(stringResource(R.string.auto_backup_turn_off)) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.share_close)) } },
    )
}
