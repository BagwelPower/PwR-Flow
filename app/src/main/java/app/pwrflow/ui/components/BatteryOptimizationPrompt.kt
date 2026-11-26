package app.fokuskutusu.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.fokuskutusu.R
import app.fokuskutusu.ui.appContainer
import kotlinx.coroutines.launch

fun isIgnoringBatteryOptimizations(context: Context): Boolean =
    context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)

/**
 * The direct exemption request is used on purpose: without it some devices kill the foreground
 * service mid-session, which would cut focus sessions short.
 */
@SuppressLint("BatteryLife")
fun batteryOptimizationIntent(context: Context): Intent =
    Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}"))

/** Explains and asks once, on first launch, for the battery optimization exemption. */
@Composable
fun BatteryOptimizationPrompt() {
    val context = LocalContext.current
    val container = appContainer()
    val scope = rememberCoroutineScope()
    val settings by container.settingsStore.settings.collectAsState(initial = null)
    var dismissed by remember { mutableStateOf(false) }

    val current = settings ?: return
    if (dismissed || current.batteryPromptShown || isIgnoringBatteryOptimizations(context)) return

    fun markShown() {
        dismissed = true
        scope.launch { container.settingsStore.setBatteryPromptShown() }
    }

    AlertDialog(
        onDismissRequest = ::markShown,
        title = { Text(stringResource(R.string.battery_dialog_title)) },
        text = { Text(stringResource(R.string.battery_dialog_text)) },
        confirmButton = {
            TextButton(onClick = {
                markShown()
                runCatching { context.startActivity(batteryOptimizationIntent(context)) }
            }) { Text(stringResource(R.string.battery_dialog_allow)) }
        },
        dismissButton = {
            TextButton(onClick = ::markShown) { Text(stringResource(R.string.not_now)) }
        },
    )
}
