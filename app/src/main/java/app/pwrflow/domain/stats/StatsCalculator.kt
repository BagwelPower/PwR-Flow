package app.pwrflow.domain.stats

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToLong

enum class Period { DAY, WEEK, MONTH, YEAR }

/** Minimal, privacy-safe view of a session: no task information at all. */
data class SessionRecord(
    val startTime: Long,
    val endTime: Long,
    val actualSec: Long,
    val completed: Boolean,
    val subjectId: String? = null,
    val manual: Boolean = false,
)

/** A heatmap cell. [level] is 0 (nothing) .. 4 (a lot). */
data class HeatCell(
    val date: LocalDate,
    val seconds: Long,
    val level: Int,
    val inPeriod: Boolean,
)

/**
 * GitHub-style grid: [columns] are weeks, each holding 7 rows starting at the first day of the week.
 * A null entry is a day that is not shown (outside the grid range or in the future).
 */
data class Heatmap(val columns: List<List<HeatCell?>>, val firstDayOfWeek: DayOfWeek)

data class StatsSummary(
    val period: Period,
    /** Inclusive start of the period. */
    val start: LocalDate,
    /** Exclusive end of the period. */
    val endExclusive: LocalDate,
    val totalSec: Long,
    val sessionCount: Int,
    val completedCount: Int,
    /** DAY: 24 hours, WEEK: 7 days, MONTH: days of month, YEAR: 12 months. */
    val bars: List<Long>,
    val heatmap: Heatmap,
    val longestStreakDays: Int,
    val currentStreakDays: Int,
    /** Hour of day (0-23) with the most focus time in the period, or null when there is no data. */
    val bestHour: Int?,
    /** Average focus per elapsed day of the period. */
    val dailyAverageSec: Long,
    /** Focus seconds per subject in the period, largest first; a null key means "no subject". */
    val subjectTotals: List<Pair<String?, Long>> = emptyList(),
    /** Days in the period (up to today) that reached the daily goal; 0 when no goal is set. */
    val goalDays: Int = 0,
    /** Days in the period up to today, i.e. how many days could have reached the goal. */
    val elapsedDays: Int = 0,
)

object StatsCalculator {
    /** Heat levels in seconds: >0, >=1h, >=2h, >=4h. */
    private val LEVEL_THRESHOLDS = longArrayOf(1, 3600, 7200, 14400)

    fun periodRange(period: Period, anchor: LocalDate, firstDayOfWeek: DayOfWeek): Pair<LocalDate, LocalDate> =
        when (period) {
            Period.DAY -> anchor to anchor.plusDays(1)
            Period.WEEK -> {
                val start = anchor.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
                start to start.plusWeeks(1)
            }
            Period.MONTH -> {
                val start = anchor.withDayOfMonth(1)
                start to start.plusMonths(1)
            }
            Period.YEAR -> {
                val start = anchor.withDayOfYear(1)
                start to start.plusYears(1)
            }
        }

    fun compute(
        sessions: List<SessionRecord>,
        period: Period,
        anchor: LocalDate,
        today: LocalDate,
        zone: ZoneId,
        firstDayOfWeek: DayOfWeek,
        dailyGoalSec: Long = 0,
    ): StatsSummary {
        val (start, end) = periodRange(period, anchor, firstDayOfWeek)
        val hourly = distributeByHour(sessions, zone)
        val daily = HashMap<LocalDate, Double>()
        hourly.forEach { (hour, sec) -> daily.merge(hour.toLocalDate(), sec, Double::plus) }

        val inRange = hourly.filterKeys { it.toLocalDate() >= start && it.toLocalDate() < end }
        val totalSec = inRange.values.sum().roundToLong()

        val sessionsInRange = sessions.filter {
            val day = Instant.ofEpochMilli(it.startTime).atZone(zone).toLocalDate()
            day >= start && day < end
        }

        val bars: List<Long> = when (period) {
            Period.DAY -> List(24) { h -> (hourly[start.atTime(h, 0)] ?: 0.0).roundToLong() }
            Period.WEEK, Period.MONTH -> {
                val days = ChronoUnit.DAYS.between(start, end).toInt()
                List(days) { i -> (daily[start.plusDays(i.toLong())] ?: 0.0).roundToLong() }
            }
            Period.YEAR -> {
                val perMonth = DoubleArray(12)
                inRange.forEach { (hour, sec) -> perMonth[hour.monthValue - 1] += sec }
                perMonth.map { it.roundToLong() }
            }
        }

        val perHourOfDay = DoubleArray(24)
        inRange.forEach { (hour, sec) -> perHourOfDay[hour.hour] += sec }
        val bestHour = perHourOfDay.indices.maxByOrNull { perHourOfDay[it] }?.takeIf { perHourOfDay[it] > 0 }

        val lastCountedDay = minOf(end.minusDays(1), today)
        val elapsedDays = if (lastCountedDay < start) 0 else ChronoUnit.DAYS.between(start, lastCountedDay) + 1

        return StatsSummary(
            period = period,
            start = start,
            endExclusive = end,
            totalSec = totalSec,
            sessionCount = sessionsInRange.size,
            completedCount = sessionsInRange.count { it.completed },
            bars = bars,
            heatmap = heatmap(period, start, end, today, daily, firstDayOfWeek),
            longestStreakDays = longestStreak(daily, start, lastCountedDay),
            currentStreakDays = currentStreak(daily, today),
            bestHour = bestHour,
            dailyAverageSec = if (elapsedDays > 0) totalSec / elapsedDays else 0,
            subjectTotals = subjectTotals(sessions, zone, start, end),
            goalDays = if (dailyGoalSec <= 0) 0 else countGoalDays(daily, start, lastCountedDay, dailyGoalSec),
            elapsedDays = elapsedDays.toInt(),
        )
    }

    private fun subjectTotals(
        sessions: List<SessionRecord>,
        zone: ZoneId,
        start: LocalDate,
        end: LocalDate,
    ): List<Pair<String?, Long>> {
        val totals = HashMap<String?, Double>()
        for (s in sessions) {
            val inRange = distributeByHour(listOf(s), zone)
                .filterKeys { it.toLocalDate() >= start && it.toLocalDate() < end }
                .values.sum()
            if (inRange > 0) totals.merge(s.subjectId, inRange, Double::plus)
        }
        return totals.map { (id, sec) -> id to sec.roundToLong() }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
    }

    /** Focus seconds on a single local day (sessions crossing midnight are split). */
    fun totalForDay(sessions: List<SessionRecord>, day: LocalDate, zone: ZoneId): Long {
        val dayStart = day.atStartOfDay(zone).toInstant().toEpochMilli()
        val dayEnd = day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val overlapping = sessions.filter { it.startTime < dayEnd && maxOf(it.endTime, it.startTime) >= dayStart }
        return distributeByHour(overlapping, zone).filterKeys { it.toLocalDate() == day }.values.sum().roundToLong()
    }

    private fun countGoalDays(daily: Map<LocalDate, Double>, from: LocalDate, toInclusive: LocalDate, goalSec: Long): Int {
        var count = 0
        var day = from
        while (day <= toInclusive) {
            if ((daily[day] ?: 0.0) >= goalSec - 0.5) count++
            day = day.plusDays(1)
        }
        return count
    }

    fun levelFor(seconds: Long): Int = LEVEL_THRESHOLDS.count { seconds >= it }

    /**
     * Spreads each session's focused seconds over the clock hours it spans, proportionally to wall
     * time. This keeps sessions that cross an hour or midnight in the right buckets.
     */
    internal fun distributeByHour(sessions: List<SessionRecord>, zone: ZoneId): Map<LocalDateTime, Double> {
        val result = HashMap<LocalDateTime, Double>()
        for (s in sessions) {
            if (s.actualSec <= 0) continue
            val startZ = Instant.ofEpochMilli(s.startTime).atZone(zone)
            val wallMs = s.endTime - s.startTime
            if (wallMs <= 0) {
                result.merge(startZ.toLocalDateTime().truncatedTo(ChronoUnit.HOURS), s.actualSec.toDouble(), Double::plus)
                continue
            }
            var cursor = startZ.truncatedTo(ChronoUnit.HOURS)
            while (cursor.toInstant().toEpochMilli() < s.endTime) {
                val next = cursor.plusHours(1)
                val segStart = maxOf(cursor.toInstant().toEpochMilli(), s.startTime)
                val segEnd = minOf(next.toInstant().toEpochMilli(), s.endTime)
                if (segEnd > segStart) {
                    val share = s.actualSec * (segEnd - segStart).toDouble() / wallMs
                    result.merge(cursor.toLocalDateTime(), share, Double::plus)
                }
                cursor = next
            }
        }
        return result
    }

    private fun isActive(daily: Map<LocalDate, Double>, day: LocalDate) = (daily[day] ?: 0.0) >= 1.0

    private fun longestStreak(daily: Map<LocalDate, Double>, from: LocalDate, toInclusive: LocalDate): Int {
        var best = 0
        var run = 0
        var day = from
        while (day <= toInclusive) {
            if (isActive(daily, day)) {
                run++
                best = maxOf(best, run)
            } else {
                run = 0
            }
            day = day.plusDays(1)
        }
        return best
    }

    /** Consecutive active days ending today, or ending yesterday if today has nothing yet. */
    private fun currentStreak(daily: Map<LocalDate, Double>, today: LocalDate): Int {
        var day = if (isActive(daily, today)) today else today.minusDays(1)
        var count = 0
        while (isActive(daily, day)) {
            count++
            day = day.minusDays(1)
        }
        return count
    }

    private fun heatmap(
        period: Period,
        start: LocalDate,
        end: LocalDate,
        today: LocalDate,
        daily: Map<LocalDate, Double>,
        firstDayOfWeek: DayOfWeek,
    ): Heatmap {
        // DAY and WEEK show the last 12 weeks for context; MONTH and YEAR show exactly their days.
        val (gridStart, gridEnd) = when (period) {
            Period.DAY, Period.WEEK -> {
                val lastWeekStart = end.minusDays(1).with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
                lastWeekStart.minusWeeks(CONTEXT_WEEKS - 1L) to lastWeekStart.plusWeeks(1)
            }
            Period.MONTH, Period.YEAR -> start to end
        }
        val firstColumn = gridStart.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
        val columns = mutableListOf<List<HeatCell?>>()
        var weekStart = firstColumn
        while (weekStart < gridEnd) {
            columns += List(7) { i ->
                val date = weekStart.plusDays(i.toLong())
                if (date < gridStart || date >= gridEnd || date > today) {
                    null
                } else {
                    val sec = (daily[date] ?: 0.0).roundToLong()
                    HeatCell(date, sec, levelFor(sec), inPeriod = date >= start && date < end)
                }
            }
            weekStart = weekStart.plusWeeks(1)
        }
        return Heatmap(columns, firstDayOfWeek)
    }

    const val CONTEXT_WEEKS = 12
}
