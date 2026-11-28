package app.pwrflow.ui.devicecheck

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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.pwrflow.R
import app.pwrflow.service.OemSettings
import app.pwrflow.ui.appContainer
import app.pwrflow.ui.components.SubScreenScaffold
import app.pwrflow.ui.components.batteryOptimizationIntent
import app.pwrflow.ui.components.isIgnoringBatteryOptimizations
import kotlinx.coroutines.launch

data class Check(val title: Int, val description: Int, val ok: Boolean, val required: Boolean, val fix: (() -> Unit)?)

private fun canNotify(context: Context) = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

private fun exactAlarms(context: Context) = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
    context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

/**
 * One place to check that the phone lets PwR Flow do its job, plus a 1-minute test session that
 * runs the real flow (DND, notification countdown, end alarm) without being recorded.
 */
/**
 * Permission checks shared by the device check screen and first-launch setup. Re-evaluated whenever
 * the screen resumes (e.g. after returning from a system settings page).
 */
@Composable
fun rememberDeviceChecks(): List<Check> {
    val context = LocalContext.current
    val container = appContainer()
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        refresh++
        onPauseOrDispose {}
    }
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }

    fun open(intent: Intent) {
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    return remember(refresh) {
        listOf(
            Check(
                R.string.settings_notifications, R.string.settings_notifications_desc, canNotify(context), true,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    { notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                } else {
                    null
                },
            ),
            Check(
                R.string.settings_dnd, R.string.settings_dnd_desc, container.dndController.hasAccess(), true,
            ) { open(container.dndController.accessSettingsIntent()) },
            Check(
                R.string.settings_battery, R.string.settings_battery_desc, isIgnoringBatteryOptimizations(context), true,
            ) { open(batteryOptimizationIntent(context)) },
            Check(
                R.string.settings_exact_alarm, R.string.settings_exact_alarm_desc, exactAlarms(context), false,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    { open(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))) }
                } else {
                    null
                },
            ),
        )
    }
}

@Composable
fun DeviceCheckRoute(onBack: () -> Unit, onTestStarted: () -> Unit) {
    val context = LocalContext.current
    val container = appContainer()
    val scope = rememberCoroutineScope()
    val timerState by container.timerStore.state.collectAsStateWithLifecycle(initialValue = null)
    val checks = rememberDeviceChecks()

    fun open(intent: Intent) {
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    SubScreenScaffold(stringResource(R.string.device_check_title), onBack) { padding ->
        DeviceCheckContent(
            checks = checks,
            manufacturerScreen = OemSettings.hasKnownScreen(),
            sessionRunning = timerState != null,
            onOem = { open(OemSettings.intent(context)) },
            onTest = {
                scope.launch {
                    container.timerController.startFocus(minutes = 1, taskId = null, test = true)
                    onTestStarted()
                }
            },
            modifier = Modifier.padding(padding),
        )
    }
}

@Composable
fun DeviceCheckContent(
    checks: List<Check>,
    manufacturerScreen: Boolean,
    sessionRunning: Boolean,
    onOem: () -> Unit,
    onTest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val requiredOk = checks.filter { it.required }.all { it.ok }
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (requiredOk) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
            ),
        ) {
            Text(
                stringResource(if (requiredOk) R.string.device_check_all_good else R.string.device_check_needs_fix),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(16.dp),
            )
        }
        checks.forEach { check ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (check.ok) "✅" else if (check.required) "⚠️" else "➖", fontSize = 22.sp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(check.title), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        stringResource(check.description),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!check.ok && check.fix != null) {
                    TextButton(onClick = check.fix) { Text(stringResource(R.string.device_check_fix)) }
                }
            }
        }
        if (manufacturerScreen) {
            Text(stringResource(R.string.device_check_oem_text), style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(onClick = onOem, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.device_check_oem_button)) }
        }
        Spacer(Modifier.width(4.dp))
        Text(stringResource(R.string.device_check_test_title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.device_check_test_text), style = MaterialTheme.typography.bodyMedium)
        Button(onClick = onTest, enabled = !sessionRunning, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(if (sessionRunning) R.string.device_check_test_busy else R.string.device_check_test_button))
        }
    }
}
