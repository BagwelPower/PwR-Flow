package app.pwrflow.domain.goal

import app.pwrflow.data.db.StudyPlanEntity
import app.pwrflow.domain.stats.SessionRecord
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/** Planned vs studied minutes for one subject. */
data class PlanRow(val subjectId: String, val plannedMin: Int, val doneMin: Int) {
    val progress: Float get() = if (plannedMin == 0) 0f else (doneMin.toFloat() / plannedMin).coerceIn(0f, 1f)
    val done: Boolean get() = plannedMin in 1..doneMin
}

/**
 * Compares the weekly plan with what was actually studied. A session counts for the day it started,
 * like the rest of the per-subject statistics; manual entries count too.
 */
object StudyPlanner {
    fun weekStart(day: LocalDate): LocalDate = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    /** Plan rows for [day], in [subjectOrder]; subjects not in the order (deleted) are left out. */
    fun forDay(
        plan: List<StudyPlanEntity>,
        sessions: List<SessionRecord>,
        day: LocalDate,
        zone: ZoneId,
        subjectOrder: List<String>,
    ): List<PlanRow> {
        val planned = plan.filter { it.dayOfWeek == day.dayOfWeek.value && it.minutes > 0 }.associate { it.subjectId to it.minutes }
        val studied = minutesBySubject(sessions, zone) { it == day }
        return subjectOrder.filter { it in planned }.map { PlanRow(it, planned.getValue(it), studied[it] ?: 0) }
    }

    /** Whole-week totals (Monday to Sunday) for every subject that is planned or was studied. */
    fun forWeek(
        plan: List<StudyPlanEntity>,
        sessions: List<SessionRecord>,
        anyDayInWeek: LocalDate,
        zone: ZoneId,
        subjectOrder: List<String>,
    ): List<PlanRow> {
        val start = weekStart(anyDayInWeek)
        val end = start.plusDays(6)
        val planned = plan.filter { it.minutes > 0 }.groupBy { it.subjectId }.mapValues { (_, v) -> v.sumOf { it.minutes } }
        val studied = minutesBySubject(sessions, zone) { !it.isBefore(start) && !it.isAfter(end) }
        return subjectOrder.filter { it in planned }.map { PlanRow(it, planned.getValue(it), studied[it] ?: 0) }
    }

    private fun minutesBySubject(sessions: List<SessionRecord>, zone: ZoneId, inRange: (LocalDate) -> Boolean): Map<String, Int> =
        sessions.filter { it.subjectId != null && inRange(Instant.ofEpochMilli(it.startTime).atZone(zone).toLocalDate()) }
            .groupBy { it.subjectId!! }
            .mapValues { (_, v) -> (v.sumOf { it.actualSec } / 60).toInt() }
}
