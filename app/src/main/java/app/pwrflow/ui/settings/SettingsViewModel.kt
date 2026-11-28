package app.pwrflow.ui.settings

import android.net.Uri
import app.pwrflow.data.export.CsvExporter
import app.pwrflow.data.export.CsvKind
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.pwrflow.data.backup.BackupManager
import app.pwrflow.data.backup.ImportResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface BackupMessage {
    data object Exported : BackupMessage
    data object CsvExported : BackupMessage
    data class Imported(val result: ImportResult) : BackupMessage
    data object ExportFailed : BackupMessage
    data object ImportFailed : BackupMessage
}

class SettingsViewModel(
    private val backup: BackupManager,
    private val csv: CsvExporter? = null,
) : ViewModel() {
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _message = MutableStateFlow<BackupMessage?>(null)
    val message: StateFlow<BackupMessage?> = _message.asStateFlow()

    fun suggestedFileName() = backup.suggestedFileName()

    fun export(uri: Uri) = run(onError = BackupMessage.ExportFailed) {
        backup.exportTo(uri)
        BackupMessage.Exported
    }

    fun csvFileName(kind: CsvKind) = csv?.suggestedFileName(kind) ?: "pwrflow.csv"

    fun exportCsv(uri: Uri, kind: CsvKind) = run(onError = BackupMessage.ExportFailed) {
        checkNotNull(csv).exportTo(uri, kind)
        BackupMessage.CsvExported
    }

    fun import(uri: Uri) = run(onError = BackupMessage.ImportFailed) {
        BackupMessage.Imported(backup.importFrom(uri))
    }

    fun messageShown() {
        _message.value = null
    }

    private fun run(onError: BackupMessage, block: suspend () -> BackupMessage) = viewModelScope.launch {
        _busy.value = true
        _message.value = try {
            block()
        } catch (e: Exception) {
            onError
        } finally {
            _busy.value = false
        }
    }
}
