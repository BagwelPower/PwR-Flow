package app.pwrflow.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.pwrflow.PwrFlowApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

private fun BroadcastReceiver.runAsync(block: suspend () -> Unit) {
    val pending = goAsync()
    receiverScope.launch {
        try {
            block()
        } finally {
            pending.finish()
        }
    }
}

/** Fired by [TimerAlarmScheduler] at the planned end of a session. */
class SessionEndReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val container = (context.applicationContext as PwrFlowApp).container
        runAsync { container.timerController.restore() }
    }
}

/** Re-arms a running timer after a reboot or an app update (alarms do not survive those). */
class SystemEventReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> {
                val container = (context.applicationContext as PwrFlowApp).container
                runAsync {
                    container.timerController.restore()
                    container.reminderScheduler.sync()
                    container.autoBackup.schedule()
                }
            }
        }
    }
}
