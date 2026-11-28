package app.pwrflow.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import app.pwrflow.MainActivity
import app.pwrflow.R
import app.pwrflow.domain.timer.Phase
import app.pwrflow.domain.timer.TimerState
import app.pwrflow.ui.formatClock

class TimerNotifications(private val context: Context) {
    private val nm = context.getSystemService(NotificationManager::class.java)

    fun createChannels() {
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_TIMER,
                context.getString(R.string.channel_timer),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
            },
        )
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ALERTS,
                context.getString(R.string.channel_alerts),
                NotificationManager.IMPORTANCE_HIGH,
            ),
        )
    }

    fun ongoing(state: TimerState?, now: Long): Notification {
        val builder = NotificationCompat.Builder(context, CHANNEL_TIMER)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(openAppIntent())

        if (state == null) {
            return builder.setContentTitle(context.getString(R.string.notif_focus_starting)).build()
        }

        val remaining = formatClock(state.remainingMs(now))
        val title = when {
            state.isPaused -> context.getString(R.string.notif_paused, remaining)
            state.phase == Phase.FOCUS -> context.getString(R.string.notif_focus_remaining, remaining)
            else -> context.getString(R.string.notif_break_remaining, remaining)
        }
        val progressMax = 1000
        val progress = ((state.activeElapsedMs(now).toDouble() / state.plannedDurationMs) * progressMax).toInt()
        builder.setContentTitle(title)
            .setProgress(progressMax, progress, false)
        if (state.phase == Phase.FOCUS && state.dndPreviousFilter != null) {
            builder.setContentText(context.getString(R.string.notif_dnd_on))
        }
        when {
            state.isPaused -> builder.addAction(0, context.getString(R.string.action_resume), serviceIntent(FocusTimerService.ACTION_RESUME))
            state.canPause -> builder.addAction(0, context.getString(R.string.action_pause), serviceIntent(FocusTimerService.ACTION_PAUSE))
            else -> Unit // hard mode: no pauses left
        }
        return builder.build()
    }

    fun showFocusCompleted(minutes: Long) = notifyAlert(
        NOTIF_ID_ALERT,
        context.getString(R.string.notif_focus_done_title),
        context.resources.getQuantityString(R.plurals.notif_focus_done_text, minutes.toInt(), minutes.toInt()),
    )

    fun showTestCompleted() = notifyAlert(
        NOTIF_ID_ALERT,
        context.getString(R.string.notif_test_done_title),
        context.getString(R.string.notif_test_done_text),
    )

    fun showBreakCompleted() = notifyAlert(
        NOTIF_ID_ALERT,
        context.getString(R.string.notif_break_done_title),
        context.getString(R.string.notif_break_done_text),
    )

    private fun notifyAlert(id: Int, title: String, text: String) {
        if (!canPost()) return
        val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(openAppIntent())
            .build()
        nm.notify(id, notification)
    }

    private fun canPost(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

    private fun openAppIntent(): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun serviceIntent(action: String): PendingIntent = PendingIntent.getService(
        context,
        action.hashCode(),
        Intent(context, FocusTimerService::class.java).setAction(action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        const val CHANNEL_TIMER = "timer"
        const val CHANNEL_ALERTS = "alerts"
        const val NOTIF_ID_ONGOING = 1
        const val NOTIF_ID_ALERT = 2
    }
}
