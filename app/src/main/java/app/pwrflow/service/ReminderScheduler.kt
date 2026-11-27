package app.pwrflow.service

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import app.pwrflow.MainActivity
import app.pwrflow.PwrFlowApp
import app.pwrflow.R
import app.pwrflow.domain.goal.Reminder
import app.pwrflow.domain.goal.ReminderDecision
import app.pwrflow.domain.stats.SessionRecord
import app.pwrflow.domain.stats.StatsCalculator
import app.pwrflow.ui.stats.formatDuration
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

/**
 * Daily study reminder. Uses an inexact alarm on purpose: a reminder a few minutes late is fine and
 * needs no exact-alarm permission.
 */
class ReminderScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    suspend fun sync() {
        val settings = (context.applicationContext as PwrFlowApp).container.settingsStore.current()
        if (settings.reminderEnabled) schedule(settings.reminderMinuteOfDay) else cancel()
    }

    fun schedule(minuteOfDay: Int) {
        val at = ReminderDecision.nextTrigger(minuteOfDay, System.currentTimeMillis(), ZoneId.systemDefault())
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pendingIntent())
    }

    fun cancel() = alarmManager.cancel(pendingIntent())

    private fun pendingIntent(): PendingIntent = PendingIntent.getBroadcast(
        context,
        REQUEST_CODE,
        Intent(context, ReminderReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        const val CHANNEL = "reminders"
        private const val REQUEST_CODE = 2001
        private const val NOTIF_ID = 3

        fun createChannel(context: Context) {
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL, context.getString(R.string.channel_reminders), NotificationManager.IMPORTANCE_DEFAULT),
            )
        }

        internal suspend fun fire(context: Context) {
            val container = (context.applicationContext as PwrFlowApp).container
            val settings = container.settingsStore.current()
            if (!settings.reminderEnabled) return
            val zone = ZoneId.systemDefault()
            val records = container.sessionRepository.observeSessions().first()
                .map { SessionRecord(it.startTime, it.endTime, it.actualDurationSec, it.completed, it.subjectId, it.manual) }
            val todaySec = StatsCalculator.totalForDay(records, LocalDate.now(zone), zone)
            val running = container.timerStore.current() != null
            val reminder = ReminderDecision.evaluate(todaySec, settings.dailyGoalMinutes, running)
            if (reminder != null) {
                val daily = StatsCalculator.activeDays(records, zone)
                val streak = StatsCalculator.currentStreak(daily, LocalDate.now(zone), container.streakStore.current().frozenDays)
                post(context, reminder, streak)
            }
            container.reminderScheduler.schedule(settings.reminderMinuteOfDay)
        }

        private fun post(context: Context, reminder: Reminder, streakDays: Int) {
            val canPost = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!canPost) return
            val text = when (reminder) {
                // Nothing studied today yet but a streak is running: it ends tonight unless protected.
                Reminder.NotStarted -> if (streakDays > 0) {
                    context.resources.getQuantityString(R.plurals.reminder_streak_at_risk, streakDays, streakDays)
                } else {
                    context.getString(R.string.reminder_not_started)
                }
                is Reminder.GoalRemaining -> context.getString(
                    R.string.reminder_goal_remaining,
                    formatDuration(context.resources, reminder.remainingSec),
                )
            }
            val open = PendingIntent.getActivity(
                context, 0, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val notification = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_timer)
                .setContentTitle(context.getString(R.string.reminder_title))
                .setContentText(text)
                .setAutoCancel(true)
                .setContentIntent(open)
                .build()
            context.getSystemService(NotificationManager::class.java).notify(NOTIF_ID, notification)
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Default).launch {
            try {
                ReminderScheduler.fire(context)
            } finally {
                pending.finish()
            }
        }
    }
}
