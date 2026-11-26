package app.pwrflow

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import app.pwrflow.ui.navigation.PwrFlowRoot
import app.pwrflow.ui.theme.PwrFlowTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PwrFlowTheme {
                PwrFlowRoot()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Finish an overdue session or re-attach the service to a running one.
        val controller = (application as PwrFlowApp).container.timerController
        val reminders = (application as PwrFlowApp).container.reminderScheduler
        lifecycleScope.launch {
            controller.restore()
            reminders.sync()
        }
    }
}
