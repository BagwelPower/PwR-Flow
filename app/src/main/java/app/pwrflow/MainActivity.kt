package app.pwrflow

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
            PwrFlowTheme {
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

    companion object {
        /** Sent by the home screen widget and the Quick Settings tile. */
        const val ACTION_START_FOCUS = "app.pwrflow.action.START_FOCUS"

        /** Launcher shortcut: open the practice exam editor. */
        const val ACTION_ADD_EXAM = "app.pwrflow.action.ADD_EXAM"
    }
}
