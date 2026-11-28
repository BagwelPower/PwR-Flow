package app.pwrflow.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import app.pwrflow.PwrFlowApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

/**
 * Keeps the process alive during a session and shows the remaining time in the status bar.
 * It holds no timer state of its own: everything is recomputed from [app.pwrflow.domain.timer.TimerState]
 * so a restarted service (START_STICKY) continues exactly where the timer really is.
 */
class FocusTimerService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var loop: Job? = null
    private var soundJob: Job? = null
    private val sound by lazy { FocusSoundPlayer(this) }
    /** Last posted notification, reused when startForeground is called again (e.g. pause action). */
    private var lastNotification: android.app.Notification? = null

    private val container get() = (application as PwrFlowApp).container

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!enterForeground()) {
            // Not allowed to run in the foreground right now (e.g. background restart restrictions).
            // The end-of-session alarm still finishes the session.
            stopSelf()
            return START_NOT_STICKY
        }
        when (intent?.action) {
            ACTION_PAUSE -> scope.launch { container.timerController.pause() }
            ACTION_RESUME -> scope.launch { container.timerController.resume() }
        }
        if (loop?.isActive != true) loop = scope.launch { runLoop() }
        if (soundJob?.isActive != true) soundJob = scope.launch { runSound() }
        return START_STICKY
    }

    private fun enterForeground(): Boolean = try {
        val notification = lastNotification ?: container.notifications.ongoing(null, System.currentTimeMillis())
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, TimerNotifications.NOTIF_ID_ONGOING, notification, type)
        true
    } catch (e: Exception) {
        false
    }

    private suspend fun runLoop() {
        val controller = container.timerController
        val nm = getSystemService(android.app.NotificationManager::class.java)
        controller.state.collectLatest { state ->
            if (state == null) {
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
                stopSelf()
                return@collectLatest
            }
            while (true) {
                val now = System.currentTimeMillis()
                if (state.isFinished(now)) {
                    controller.completeIfDue()
                    break
                }
                val notification = container.notifications.ongoing(state, now)
                lastNotification = notification
                nm.notify(TimerNotifications.NOTIF_ID_ONGOING, notification)
                if (state.isPaused) break
                // Tick on the next whole-second boundary of the remaining time.
                val remainder = state.remainingMs(now) % 1000
                delay(if (remainder == 0L) 1000 else remainder)
            }
        }
    }

    /** Background sound only while focusing (not paused, not on a break). */
    private suspend fun runSound() {
        combine(container.timerController.state, container.settingsStore.settings) { state, settings ->
            FocusSoundPlayer.soundFor(state, settings.focusSound)
        }.distinctUntilChanged().collect { wanted ->
            withContext(Dispatchers.Default) { sound.play(wanted) }
        }
    }

    override fun onDestroy() {
        runCatching { sound.stop() }
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_PAUSE = "app.pwrflow.action.PAUSE"
        const val ACTION_RESUME = "app.pwrflow.action.RESUME"

        fun start(context: Context) {
            runCatching {
                ContextCompat.startForegroundService(context, Intent(context, FocusTimerService::class.java))
            }
        }
    }
}
