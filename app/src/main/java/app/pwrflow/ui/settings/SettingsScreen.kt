package app.pwrflow.ui.settings

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.TableChart
import app.pwrflow.data.export.CsvKind
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.pwrflow.BuildConfig
import app.pwrflow.R
import app.pwrflow.ui.appContainer
import app.pwrflow.ui.navigation.Routes
import app.pwrflow.data.settings.ThemeMode
import androidx.compose.ui.semantics.Role
import app.pwrflow.ui.profile.LevelDialog
import app.pwrflow.ui.profile.levelLabel
import app.pwrflow.ui.stats.currentLocale
import app.pwrflow.ui.stats.formatDuration
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import app.pwrflow.ui.components.batteryOptimizationIntent
import app.pwrflow.ui.components.isIgnoringBatteryOptimizations

private data class PermissionStatus(
    val dnd: Boolean,
    val notifications: Boolean,
    val battery: Boolean,
    val exactAlarm: Boolean,
)

private fun readStatus(context: Context, dndGranted: Boolean) = PermissionStatus(
    dnd = dndGranted,
    notifications = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED,
    battery = isIgnoringBatteryOptimizations(context),
    exactAlarm = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms(),
)

@Composable
fun SettingsRoute(onOpen: (String) -> Unit = {}) {
    val container = appContainer()
    val context = LocalContext.current
    val vm: SettingsViewModel = viewModel(
        factory = viewModelFactory { initializer { SettingsViewModel(container.backupManager, container.csvExporter) } },
    )
    val autoBackupScope = rememberCoroutineScope()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    var refresh by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        refresh++
        onPauseOrDispose {}
    }
    val status = remember(refresh) { readStatus(context, container.dndController.hasAccess()) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let(vm::export)
    }
    // The kind survives the trip to the system file picker.
    var csvKind by rememberSaveable { mutableStateOf<CsvKind?>(null) }
    var csvMenuOpen by rememberSaveable { mutableStateOf(false) }
    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        val kind = csvKind
        if (uri != null && kind != null) vm.exportCsv(uri, kind)
        csvKind = null
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(vm::import)
    }
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        refresh++
    }
    var confirmImport by rememberSaveable { mutableStateOf(false) }
    var autoBackupOpen by rememberSaveable { mutableStateOf(false) }
    val autoBackupDone = stringResource(R.string.auto_backup_done)
    val autoBackupFail = stringResource(R.string.auto_backup_status_failed)
    val treeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching { context.contentResolver.takePersistableUriPermission(uri, flags) }
            autoBackupScope.launch {
                container.settingsStore.setAutoBackup(uri.toString(), container.settingsStore.current().autoBackupFrequency)
                container.autoBackup.schedule()
                // First backup right away so the user sees it working.
                val ok = container.autoBackup.runIfDue(force = true)
                snackbar.showSnackbar(if (ok == true) autoBackupDone else autoBackupFail)
            }
        }
    }
    val settings by container.settingsStore.settings.collectAsStateWithLifecycle(initialValue = null)
    var dialog by rememberSaveable { mutableStateOf<StudyDialog?>(null) }
    val scope = rememberCoroutineScope()

    val res = context.resources
    LaunchedEffect(message) {
        val text = when (val m = message) {
            null -> return@LaunchedEffect
            BackupMessage.Exported -> res.getString(R.string.backup_exported)
            BackupMessage.CsvExported -> res.getString(R.string.csv_exported)
            BackupMessage.ExportFailed -> res.getString(R.string.backup_export_failed)
            BackupMessage.ImportFailed -> res.getString(R.string.backup_import_failed)
            is BackupMessage.Imported -> res.getString(R.string.backup_imported, m.result.added, m.result.updated)
        }
        snackbar.showSnackbar(text)
        vm.messageShown()
    }

    if (csvMenuOpen) {
        CsvExportDialog(
            onPick = { kind ->
                csvMenuOpen = false
                csvKind = kind
                csvLauncher.launch(vm.csvFileName(kind))
            },
            onDismiss = { csvMenuOpen = false },
        )
    }

    fun open(intent: Intent) {
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Text(
                stringResource(R.string.nav_settings),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(16.dp),
            )
            if (busy) LinearProgressIndicator(Modifier.padding(horizontal = 16.dp))

            SectionHeader(stringResource(R.string.settings_section_study))
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_level)) },
                supportingContent = {
                    Text(settings?.studyLevel?.let { stringResource(levelLabel(it)) } ?: stringResource(R.string.settings_level_none))
                },
                leadingContent = { Icon(Icons.Outlined.Badge, null) },
                modifier = Modifier.clickableRow { dialog = StudyDialog.LEVEL },
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_goal)) },
                supportingContent = {
                    Text(
                        settings?.dailyGoalMinutes?.takeIf { it > 0 }?.let { formatDuration(res, it * 60L) }
                            ?: stringResource(R.string.settings_goal_off),
                    )
                },
                leadingContent = { Icon(Icons.Outlined.Flag, null) },
                modifier = Modifier.clickableRow { dialog = StudyDialog.GOAL },
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_exam)) },
                supportingContent = {
                    Text(
                        settings?.let { st -> st.examDateEpochDay?.let { st.examName to it } }?.let { (name, it) ->
                            name + " · " + DateTimeFormatter.ofPattern("d MMMM yyyy", currentLocale()).format(LocalDate.ofEpochDay(it))
                        } ?: stringResource(R.string.settings_exam_off),
                    )
                },
                leadingContent = { Icon(Icons.Outlined.Event, null) },
                modifier = Modifier.clickableRow { dialog = StudyDialog.EXAM },
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_long_break)) },
                supportingContent = {
                    Text(
                        settings?.let { st ->
                            if (st.longBreakEnabled) {
                                stringResource(R.string.settings_long_break_summary, st.longBreakEvery, st.longBreakMinutes)
                            } else {
                                stringResource(R.string.settings_goal_off)
                            }
                        }.orEmpty(),
                    )
                },
                leadingContent = { Icon(Icons.Outlined.Coffee, null) },
                modifier = Modifier.clickableRow { dialog = StudyDialog.LONG_BREAK },
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_reminder)) },
                supportingContent = {
                    Text(
                        settings?.let { st ->
                            if (st.reminderEnabled) formatMinuteOfDay(st.reminderMinuteOfDay) else stringResource(R.string.settings_goal_off)
                        }.orEmpty(),
                    )
                },
                leadingContent = { Icon(Icons.Outlined.NotificationsActive, null) },
                modifier = Modifier.clickableRow { dialog = StudyDialog.REMINDER },
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.subjects_title)) },
                supportingContent = { Text(stringResource(R.string.subjects_desc)) },
                leadingContent = { Icon(Icons.Outlined.School, null) },
                modifier = Modifier.clickableRow { onOpen(Routes.SUBJECTS) },
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.plan_title)) },
                supportingContent = { Text(stringResource(R.string.plan_desc)) },
                leadingContent = { Icon(Icons.Outlined.CalendarMonth, null) },
                modifier = Modifier.clickableRow { onOpen(Routes.PLAN) },
            )

            ListItem(
                headlineContent = { Text(stringResource(R.string.tips_reset)) },
                supportingContent = { Text(stringResource(R.string.tips_reset_desc)) },
                leadingContent = { Icon(Icons.Outlined.Lightbulb, null) },
                modifier = Modifier.clickableRow {
                    scope.launch {
                        container.settingsStore.resetTips()
                        snackbar.showSnackbar(res.getString(R.string.tips_reset_done))
                    }
                },
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_theme)) },
                supportingContent = { Text(settings?.themeMode?.let { stringResource(themeLabel(it)) }.orEmpty()) },
                leadingContent = { Icon(Icons.Outlined.DarkMode, null) },
                modifier = Modifier.clickableRow { dialog = StudyDialog.THEME },
            )

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            SectionHeader(stringResource(R.string.settings_section_permissions))
            ListItem(
                headlineContent = { Text(stringResource(R.string.device_check_title)) },
                supportingContent = { Text(stringResource(R.string.device_check_desc)) },
                leadingContent = { Icon(Icons.Outlined.PhoneAndroid, null) },
                modifier = Modifier.clickableRow { onOpen(Routes.DEVICE_CHECK) },
            )
            PermissionRow(
                icon = Icons.Outlined.DoNotDisturbOn,
                title = stringResource(R.string.settings_dnd),
                description = stringResource(R.string.settings_dnd_desc),
                granted = status.dnd,
                onClick = { open(container.dndController.accessSettingsIntent()) },
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                PermissionRow(
                    icon = Icons.Outlined.Notifications,
                    title = stringResource(R.string.settings_notifications),
                    description = stringResource(R.string.settings_notifications_desc),
                    granted = status.notifications,
                    onClick = {
                        if (status.notifications) {
                            open(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
                        } else {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                )
            }
            PermissionRow(
                icon = Icons.Outlined.BatteryChargingFull,
                title = stringResource(R.string.settings_battery),
                description = stringResource(R.string.settings_battery_desc),
                granted = status.battery,
                onClick = {
                    open(
                        if (status.battery) Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                        else batteryOptimizationIntent(context),
                    )
                },
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PermissionRow(
                    icon = Icons.Outlined.Alarm,
                    title = stringResource(R.string.settings_exact_alarm),
                    description = stringResource(R.string.settings_exact_alarm_desc),
                    granted = status.exactAlarm,
                    onClick = {
                        open(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")))
                    },
                )
            }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            SectionHeader(stringResource(R.string.settings_section_backup))
            ListItem(
                headlineContent = { Text(stringResource(R.string.backup_export)) },
                supportingContent = { Text(stringResource(R.string.backup_export_desc)) },
                leadingContent = { Icon(Icons.Outlined.FileUpload, null) },
                modifier = Modifier.clickableRow(enabled = !busy) { exportLauncher.launch(vm.suggestedFileName()) },
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.csv_title)) },
                supportingContent = { Text(stringResource(R.string.csv_desc)) },
                leadingContent = { Icon(Icons.Outlined.TableChart, null) },
                modifier = Modifier.clickableRow(enabled = !busy) { csvMenuOpen = true },
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.auto_backup_title)) },
                supportingContent = {
                    Text(
                        settings?.let { autoBackupSummary(it) }.orEmpty(),
                        color = if (settings?.autoBackupFailed == true) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                leadingContent = { Icon(Icons.Outlined.Backup, null) },
                modifier = Modifier.clickableRow(enabled = !busy) { autoBackupOpen = true },
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.backup_import)) },
                supportingContent = { Text(stringResource(R.string.backup_import_desc)) },
                leadingContent = { Icon(Icons.Outlined.FileDownload, null) },
                modifier = Modifier.clickableRow(enabled = !busy) { confirmImport = true },
            )

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            SectionHeader(stringResource(R.string.settings_section_about))
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_privacy)) },
                supportingContent = { Text(stringResource(R.string.settings_privacy_desc)) },
                leadingContent = { Icon(Icons.Outlined.Lock, null) },
            )
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_version, BuildConfig.VERSION_NAME)) },
                supportingContent = { Text(stringResource(R.string.settings_license)) },
                leadingContent = { Icon(Icons.Outlined.Info, null) },
            )
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }

    val current = settings
    when (dialog) {
        StudyDialog.GOAL -> if (current != null) {
            DailyGoalDialog(current.dailyGoalMinutes, onSave = {
                scope.launch { container.settingsStore.setDailyGoalMinutes(it) }
                dialog = null
            }, onDismiss = { dialog = null })
        }
        StudyDialog.EXAM -> if (current != null) {
            ExamCountdownDialog(current.examName, current.examDateEpochDay, onSave = { name, date ->
                scope.launch { container.settingsStore.setExam(name, date) }
                dialog = null
            }, onDismiss = { dialog = null })
        }
        StudyDialog.LONG_BREAK -> if (current != null) {
            LongBreakDialog(current.longBreakEnabled, current.longBreakMinutes, current.longBreakEvery, onSave = { on, m, e ->
                scope.launch { container.settingsStore.setLongBreak(on, m, e) }
                dialog = null
            }, onDismiss = { dialog = null })
        }
        StudyDialog.REMINDER -> if (current != null) {
            ReminderDialog(current.reminderEnabled, current.reminderMinuteOfDay, onSave = { on, minute ->
                dialog = null
                scope.launch {
                    container.settingsStore.setReminder(on, minute)
                    container.reminderScheduler.sync()
                }
                if (on && !status.notifications) notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }, onDismiss = { dialog = null })
        }
        StudyDialog.LEVEL -> if (current != null) {
            LevelDialog(current.studyLevel, onSave = { level ->
                dialog = null
                scope.launch { container.profileManager.setLevel(level) }
            }, onDismiss = { dialog = null })
        }
        StudyDialog.THEME -> if (current != null) {
            AlertDialog(
                onDismissRequest = { dialog = null },
                title = { Text(stringResource(R.string.settings_theme)) },
                text = {
                    Column {
                        ThemeMode.entries.forEach { mode ->
                            Row(
                                Modifier.fillMaxWidth().selectable(
                                    selected = mode == current.themeMode,
                                    role = Role.RadioButton,
                                    onClick = {
                                        dialog = null
                                        scope.launch { container.settingsStore.setThemeMode(mode) }
                                    },
                                ).padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = mode == current.themeMode, onClick = null)
                                Spacer(Modifier.width(12.dp))
                                Text(stringResource(themeLabel(mode)))
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { dialog = null }) { Text(stringResource(R.string.share_close)) } },
            )
        }
        null -> Unit
    }

    val currentSettings = settings
    if (autoBackupOpen && currentSettings != null) {
        AutoBackupDialog(
            settings = currentSettings,
            onPickFolder = { treeLauncher.launch(null) },
            onFrequency = { f ->
                autoBackupScope.launch { container.settingsStore.setAutoBackup(currentSettings.autoBackupUri, f) }
            },
            onBackupNow = {
                autoBackupScope.launch {
                    val ok = container.autoBackup.runIfDue(force = true)
                    snackbar.showSnackbar(if (ok == true) autoBackupDone else autoBackupFail)
                }
            },
            onTurnOff = {
                autoBackupOpen = false
                autoBackupScope.launch {
                    currentSettings.autoBackupUri?.let { uri ->
                        runCatching {
                            context.contentResolver.releasePersistableUriPermission(
                                Uri.parse(uri), Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                            )
                        }
                    }
                    container.settingsStore.setAutoBackup(null, currentSettings.autoBackupFrequency)
                    container.autoBackup.schedule()
                }
            },
            onDismiss = { autoBackupOpen = false },
        )
    }

    if (confirmImport) {
        AlertDialog(
            onDismissRequest = { confirmImport = false },
            title = { Text(stringResource(R.string.backup_import)) },
            text = { Text(stringResource(R.string.backup_import_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmImport = false
                    importLauncher.launch(arrayOf("application/json", "text/*", "application/octet-stream"))
                }) { Text(stringResource(R.string.backup_choose_file)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmImport = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

private enum class StudyDialog { LEVEL, GOAL, EXAM, LONG_BREAK, REMINDER, THEME }

private fun themeLabel(mode: ThemeMode) = when (mode) {
    ThemeMode.SYSTEM -> R.string.theme_system
    ThemeMode.LIGHT -> R.string.theme_light
    ThemeMode.DARK -> R.string.theme_dark
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
    )
}

@Composable
private fun PermissionRow(icon: ImageVector, title: String, description: String, granted: Boolean, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(description) },
        leadingContent = { Icon(icon, null) },
        trailingContent = {
            if (granted) {
                Icon(
                    Icons.Outlined.CheckCircle,
                    contentDescription = stringResource(R.string.settings_granted),
                    tint = MaterialTheme.colorScheme.tertiary,
                )
            } else {
                Text(stringResource(R.string.settings_grant), color = MaterialTheme.colorScheme.primary)
            }
        },
        modifier = Modifier.clickableRow(onClick = onClick),
    )
}

private fun Modifier.clickableRow(enabled: Boolean = true, onClick: () -> Unit) =
    clickable(enabled = enabled, onClick = onClick)

/** Which spreadsheet to save; each option opens the system "save as" picker. */
@Composable
private fun CsvExportDialog(onPick: (CsvKind) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.csv_title)) },
        text = {
            Column {
                Text(
                    stringResource(R.string.csv_dialog_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                listOf(
                    Triple(CsvKind.DAILY, R.string.csv_daily, R.string.csv_daily_desc),
                    Triple(CsvKind.SESSIONS, R.string.csv_sessions, R.string.csv_sessions_desc),
                    Triple(CsvKind.EXAMS, R.string.csv_exams, R.string.csv_exams_desc),
                ).forEach { (kind, title, desc) ->
                    ListItem(
                        headlineContent = { Text(stringResource(title)) },
                        supportingContent = { Text(stringResource(desc)) },
                        modifier = Modifier.clickableRow { onPick(kind) },
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
