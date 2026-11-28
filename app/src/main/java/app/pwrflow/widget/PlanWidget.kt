package app.pwrflow.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import app.pwrflow.MainActivity
import app.pwrflow.PwrFlowApp
import app.pwrflow.R
import app.pwrflow.domain.goal.PlanRow
import app.pwrflow.domain.goal.StudyPlanner
import app.pwrflow.domain.stats.SessionRecord
import app.pwrflow.ui.stats.formatDuration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

/** What the plan widget shows: today's rows with subject names. */
data class PlanWidgetModel(val rows: List<Pair<String, PlanRow>>)

class PlanWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        planScope.launch {
            try {
                PlanWidget.updateAll(context)
            } finally {
                pending.finish()
            }
        }
    }
}

private val planScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

/** Home screen widget with today's study plan, planned vs studied per subject. */
object PlanWidget {
    /** Fits the default 3x2 size; the rest is summarised as "+N more". */
    const val MAX_ROWS = 3
    private val ROW_IDS = intArrayOf(R.id.plan_row0, R.id.plan_row1, R.id.plan_row2, R.id.plan_row3)
    private val NAME_IDS = intArrayOf(R.id.plan_name0, R.id.plan_name1, R.id.plan_name2, R.id.plan_name3)
    private val VALUE_IDS = intArrayOf(R.id.plan_value0, R.id.plan_value1, R.id.plan_value2, R.id.plan_value3)
    private val PROGRESS_IDS = intArrayOf(R.id.plan_progress0, R.id.plan_progress1, R.id.plan_progress2, R.id.plan_progress3)

    fun refresh(context: Context) {
        val app = context.applicationContext
        planScope.launch { runCatching { updateAll(app) } }
    }

    suspend fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, PlanWidgetProvider::class.java))
        if (ids.isEmpty()) return
        val views = build(context, load(context))
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    suspend fun load(context: Context): PlanWidgetModel {
        val container = (context.applicationContext as PwrFlowApp).container
        val zone = ZoneId.systemDefault()
        val subjects = container.subjectRepository.observeSubjects().first()
        val records = container.sessionRepository.observeSessions().first()
            .map { SessionRecord(it.startTime, it.endTime, it.actualDurationSec, it.completed, it.subjectId, it.manual) }
        val plan = container.studyPlanRepository.observePlan().first()
        val rows = StudyPlanner.forDay(plan, records, LocalDate.now(zone), zone, subjects.map { it.id })
        val names = subjects.associate { it.id to it.name }
        return PlanWidgetModel(rows.map { (names[it.subjectId] ?: "?") to it })
    }

    fun build(context: Context, model: PlanWidgetModel): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_plan)
        val res = context.resources
        val rows = model.rows
        views.setViewVisibility(R.id.plan_empty, if (rows.isEmpty()) View.VISIBLE else View.GONE)
        views.setTextViewText(
            R.id.plan_total,
            if (rows.isEmpty()) "" else res.getString(
                R.string.plan_done_of,
                formatDuration(res, rows.sumOf { it.second.doneMin } * 60L),
                formatDuration(res, rows.sumOf { it.second.plannedMin } * 60L),
            ),
        )
        ROW_IDS.indices.forEach { i ->
            val item = rows.getOrNull(i)?.takeIf { i < MAX_ROWS }
            views.setViewVisibility(ROW_IDS[i], if (item == null) View.GONE else View.VISIBLE)
            if (item != null) {
                val (name, row) = item
                views.setTextViewText(NAME_IDS[i], if (row.done) "✓ $name" else name)
                views.setTextViewText(
                    VALUE_IDS[i],
                    res.getString(R.string.plan_done_of, formatDuration(res, row.doneMin * 60L), formatDuration(res, row.plannedMin * 60L)),
                )
                views.setProgressBar(PROGRESS_IDS[i], 1000, (row.progress * 1000).toInt(), false)
            }
        }
        val extra = rows.size - MAX_ROWS
        views.setViewVisibility(R.id.plan_more, if (extra > 0) View.VISIBLE else View.GONE)
        if (extra > 0) views.setTextViewText(R.id.plan_more, res.getString(R.string.widget_plan_more, extra))
        views.setOnClickPendingIntent(R.id.plan_root, openPlan(context))
        return views
    }

    private fun openPlan(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .setAction(MainActivity.ACTION_OPEN_PLAN)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(context, 12, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }
}
