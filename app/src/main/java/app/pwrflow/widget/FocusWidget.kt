package app.pwrflow.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import app.pwrflow.MainActivity
import app.pwrflow.PwrFlowApp
import app.pwrflow.R
import app.pwrflow.domain.stats.SessionRecord
import app.pwrflow.domain.stats.StatsCalculator
import app.pwrflow.domain.timer.Phase
import app.pwrflow.domain.timer.TimerState
import app.pwrflow.ui.stats.formatDuration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

/** Everything the widget shows; built from local data only. */
data class WidgetModel(
    val state: TimerState?,
    val todaySec: Long,
    val goalMinutes: Int,
    val now: Long,
    val streakDays: Int = 0,
)

class FocusWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        widgetScope.launch {
            try {
                FocusWidget.updateAll(context)
            } finally {
                pending.finish()
            }
        }
    }
}

private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

object FocusWidget {
    /** Refreshes all widget instances in the background; safe to call often. */
    fun refresh(context: Context) {
        val app = context.applicationContext
        widgetScope.launch { runCatching { updateAll(app) } }
    }

    suspend fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, FocusWidgetProvider::class.java))
        if (ids.isEmpty()) return
        val views = build(context, load(context))
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    suspend fun load(context: Context): WidgetModel {
        val container = (context.applicationContext as PwrFlowApp).container
        val zone = ZoneId.systemDefault()
        val records = container.sessionRepository.observeSessions().first()
            .map { SessionRecord(it.startTime, it.endTime, it.actualDurationSec, it.completed, it.subjectId, it.manual) }
        val today = LocalDate.now(zone)
        return WidgetModel(
            state = container.timerStore.current(),
            todaySec = StatsCalculator.totalForDay(records, today, zone),
            goalMinutes = container.settingsStore.current().dailyGoalMinutes,
            now = System.currentTimeMillis(),
            streakDays = StatsCalculator.currentStreak(
                StatsCalculator.activeDays(records, zone), today, container.streakStore.current().frozenDays,
            ),
        )
    }

    fun build(context: Context, model: WidgetModel): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_focus)
        val res = context.resources
        val state = model.state
        val running = state != null
        val focusSoFar = state?.takeIf { it.phase == Phase.FOCUS }?.activeElapsedMs(model.now)?.div(1000) ?: 0
        val today = model.todaySec + focusSoFar

        if (state != null) {
            val remaining = state.remainingMs(model.now)
            // The launcher ticks the countdown itself, so no per-second widget updates are needed.
            views.setChronometer(R.id.widget_countdown, SystemClock.elapsedRealtime() + remaining, null, !state.isPaused)
            views.setChronometerCountDown(R.id.widget_countdown, true)
            views.setViewVisibility(R.id.widget_countdown, View.VISIBLE)
            views.setViewVisibility(R.id.widget_today, View.GONE)
            views.setTextViewText(
                R.id.widget_subtitle,
                res.getString(
                    when {
                        state.isPaused -> R.string.timer_label_paused
                        state.phase == Phase.BREAK -> R.string.timer_label_break
                        else -> R.string.timer_label_focus
                    },
                ),
            )
            views.setTextViewText(R.id.widget_button, res.getString(R.string.widget_open))
        } else {
            views.setViewVisibility(R.id.widget_countdown, View.GONE)
            views.setViewVisibility(R.id.widget_today, View.VISIBLE)
            views.setTextViewText(R.id.widget_today, formatDuration(res, today))
            val today = if (model.goalMinutes > 0) {
                res.getString(R.string.widget_today_goal, formatDuration(res, model.goalMinutes * 60L))
            } else {
                res.getString(R.string.widget_today)
            }
            views.setTextViewText(R.id.widget_subtitle, if (model.streakDays > 0) "🔥 ${model.streakDays} · $today" else today)
            views.setTextViewText(R.id.widget_button, res.getString(R.string.timer_start))
        }

        val showGoal = model.goalMinutes > 0
        views.setViewVisibility(R.id.widget_progress, if (showGoal) View.VISIBLE else View.GONE)
        if (showGoal) {
            views.setProgressBar(R.id.widget_progress, 1000, ((today * 1000) / (model.goalMinutes * 60L)).toInt().coerceIn(0, 1000), false)
        }

        views.setOnClickPendingIntent(R.id.widget_root, openApp(context, start = false))
        views.setOnClickPendingIntent(R.id.widget_button, openApp(context, start = !running))
        return views
    }

    /**
     * Opens the app; with [start] it asks the app to start a focus session. Starting goes through
     * the app so the usual permission prompts (notifications, DND) still apply.
     */
    fun openApp(context: Context, start: Boolean): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .setAction(if (start) MainActivity.ACTION_START_FOCUS else Intent.ACTION_MAIN)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(
            context,
            if (start) 11 else 10,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
