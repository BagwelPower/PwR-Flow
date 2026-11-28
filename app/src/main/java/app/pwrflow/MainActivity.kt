package app.pwrflow

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import android.graphics.Color
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import app.pwrflow.data.settings.ThemeMode
import kotlinx.coroutines.flow.map
import androidx.lifecycle.lifecycleScope
import app.pwrflow.ui.navigation.PwrFlowRoot
import app.pwrflow.ui.navigation.Routes
import app.pwrflow.ui.theme.PwrFlowTheme
import app.pwrflow.widget.ExternalSurfaces
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val container get() = (application as PwrFlowApp).container

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Only handle the widget/tile start request once, not again after a configuration change.
        if (savedInstanceState == null) handleStartRequest(intent)
        setContent {
            val modeFlow = remember { container.settingsStore.settings.map { it.themeMode } }
            val mode by modeFlow.collectAsState(initial = ThemeMode.SYSTEM)
            val dark = when (mode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            // Status and navigation bar icons follow the in-app theme too.
            DisposableEffect(dark) {
                val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }
            PwrFlowTheme(darkTheme = dark) {
                PwrFlowRoot()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleStartRequest(intent)
    }

    private fun handleStartRequest(intent: Intent?) {
        when (intent?.action) {
            ACTION_START_FOCUS -> container.startRequests.value = true
            ACTION_ADD_EXAM -> container.navigationRequests.value = Routes.examEdit(null)
            ACTION_OPEN_PLAN -> container.navigationRequests.value = Routes.PLAN
            else -> return
        }
        intent.action = Intent.ACTION_MAIN
    }

    override fun onResume() {
        super.onResume()
        // Finish an overdue session or re-attach the service to a running one.
        lifecycleScope.launch {
            container.timerController.restore()
            container.streakStore.reconcile()
            container.reminderScheduler.sync()
            container.autoBackup.schedule()
            container.autoBackup.runIfDue() // catch up if the nightly run was missed
            ExternalSurfaces.refresh(this@MainActivity)
        }
    }

    override fun onStop() {
        super.onStop()
        // Plan, task or session edits made in the app show up on the widgets right away.
        ExternalSurfaces.refresh(this)
    }

    companion object {
        /** Sent by the home screen widget and the Quick Settings tile. */
        const val ACTION_START_FOCUS = "app.pwrflow.action.START_FOCUS"

        /** Launcher shortcut: open the practice exam editor. */
        const val ACTION_ADD_EXAM = "app.pwrflow.action.ADD_EXAM"

        /** From the plan widget: opens the weekly plan. */
        const val ACTION_OPEN_PLAN = "app.pwrflow.action.OPEN_PLAN"
    }
}
