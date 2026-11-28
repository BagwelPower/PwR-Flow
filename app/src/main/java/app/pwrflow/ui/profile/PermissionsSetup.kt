package app.pwrflow.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.pwrflow.R
import app.pwrflow.ui.devicecheck.Check
import app.pwrflow.ui.devicecheck.rememberDeviceChecks

/** Second first-launch step: explain and request the permissions the timer relies on, in one place. */
@Composable
fun PermissionsSetupRoute(onDone: () -> Unit) {
    PermissionsSetupScreen(rememberDeviceChecks().filter { it.required }, onDone)
}

@Composable
fun PermissionsSetupScreen(checks: List<Check>, onDone: () -> Unit) {
    val allOk = checks.all { it.ok }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.setup_permissions_title), style = MaterialTheme.typography.headlineMedium)
            Text(
                stringResource(R.string.setup_permissions_text),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            checks.forEach { check ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (check.ok) "✅" else "⬜", fontSize = 22.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(check.title), style = MaterialTheme.typography.titleSmall)
                        Text(
                            stringResource(check.description),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (!check.ok && check.fix != null) {
                        Spacer(Modifier.width(8.dp))
                        FilledTonalButton(onClick = check.fix) { Text(stringResource(R.string.settings_grant)) }
                    }
                }
            }
            Text(
                stringResource(R.string.setup_permissions_privacy),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onDone, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(if (allOk) R.string.onboarding_continue else R.string.setup_permissions_continue_anyway))
            }
        }
    }
}
