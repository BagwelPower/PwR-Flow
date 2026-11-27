package app.pwrflow.domain.stats

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class StatsCalculatorTest {
    private val zone = ZoneId.of("Europe/Istanbul")
    private val today = LocalDate.of(2026, 11, 26) // Thursday
    private val monday = DayOfWeek.MONDAY

    private fun at(y: Int, m: Int, d: Int, h: Int, min: Int = 0) =
        LocalDateTime.of(y, m, d, h, min).atZone(zone).toInstant().toEpochMilli()

    /** A focus session without pauses. */
    private fun session(startMs: Long, minutes: Long, completed: Boolean = true) =
        SessionRecord(startMs, startMs + minutes * 60_000, minutes * 60, completed)

    private fun compute(sessions: List<SessionRecord>, period: Period, anchor: LocalDate = today) =
        StatsCalculator.compute(sessions, period, anchor, today, zone, monday)

    @Test
    fun weekRangeStartsOnFirstDayOfWeek() {
        val (start, end) = StatsCalculator.periodRange(Period.WEEK, today, monday)
        assertEquals(LocalDate.of(2026, 11, 23), start)
        assertEquals(LocalDate.of(2026, 11, 30), end)
    }

    @Test
    fun sessionCrossingHourIsSplitProportionally() {
        val s = session(at(2026, 11, 26, 14, 30), 60)
        val r = compute(listOf(s), Period.DAY)
        assertEquals(1800L, r.bars[14])
        assertEquals(1800L, r.bars[15])
        assertEquals(3600L, r.totalSec)
    }

    @Test
    fun sessionCrossingMidnightCountsForBothDays() {
        val s = session(at(2026, 11, 25, 23, 30), 60)
        val week = compute(listOf(s), Period.WEEK)
        // Wednesday (index 2) and Thursday (index 3)
        assertEquals(1800L, week.bars[2])
        assertEquals(1800L, week.bars[3])
    }

    @Test
    fun pausesDoNotInflateFocusTime() {
        // 25 focused minutes spread over 35 wall minutes.
        val start = at(2026, 11, 26, 10)
        val s = SessionRecord(start, start + 35 * 60_000, 25 * 60, true)
        assertEquals(1500L, compute(listOf(s), Period.DAY).totalSec)
    }

    @Test
    fun countsSessionsAndCompletion() {
        val r = compute(
            listOf(
                session(at(2026, 11, 26, 9), 25),
                session(at(2026, 11, 26, 10), 10, completed = false),
                session(at(2026, 11, 20, 10), 25), // previous week
            ),
            Period.WEEK,
        )
        assertEquals(2, r.sessionCount)
        assertEquals(1, r.completedCount)
        assertEquals(35 * 60L, r.totalSec)
    }

    @Test
    fun streaks() {
        val sessions = listOf(20, 21, 22, 24, 25, 26).map { session(at(2026, 11, it, 9), 25) }
        val month = compute(sessions, Period.MONTH)
        assertEquals(3, month.longestStreakDays)
        assertEquals(3, month.currentStreakDays)
    }

    @Test
    fun currentStreakSurvivesUntilTodayHasData() {
        val sessions = listOf(24, 25).map { session(at(2026, 11, it, 9), 25) }
        assertEquals(2, compute(sessions, Period.DAY).currentStreakDays)
    }

    @Test
    fun bestHourAndEmptyState() {
        val r = compute(
            listOf(session(at(2026, 11, 26, 9), 20), session(at(2026, 11, 25, 20), 50)),
            Period.WEEK,
        )
        assertEquals(20, r.bestHour)
        assertNull(compute(emptyList(), Period.WEEK).bestHour)
        assertEquals(0, compute(emptyList(), Period.WEEK).totalSec)
    }

    @Test
    fun yearBarsAreMonthly() {
        val r = compute(
            listOf(session(at(2026, 1, 5, 9), 30), session(at(2026, 11, 2, 9), 60)),
            Period.YEAR,
        )
        assertEquals(12, r.bars.size)
        assertEquals(1800L, r.bars[0])
        assertEquals(3600L, r.bars[10])
    }

    @Test
    fun dailyAverageUsesElapsedDaysOnly() {
        // Monday..Thursday elapsed = 4 days; 4 hours in total.
        val r = compute(listOf(session(at(2026, 11, 23, 9), 240)), Period.WEEK)
        assertEquals(3600L, r.dailyAverageSec)
    }

    @Test
    fun heatmapShapeAndLevels() {
        val sessions = listOf(session(at(2026, 11, 26, 9), 150))
        val week = compute(sessions, Period.WEEK).heatmap
        assertEquals(StatsCalculator.CONTEXT_WEEKS, week.columns.size)
        assertTrue(week.columns.all { it.size == 7 })
        val cell = week.columns.last()[3]!!
        assertEquals(LocalDate.of(2026, 11, 26), cell.date)
        assertEquals(3, cell.level) // 2.5h
        assertTrue(cell.inPeriod)
        assertNull(week.columns.last()[4]) // Friday is in the future

        val year = compute(sessions, Period.YEAR).heatmap
        assertTrue(year.columns.size in 53..54)
        assertNull(year.columns.first()[0]) // 2026-01-01 is a Thursday; Monday-Wednesday are hidden
    }

    @Test
    fun levels() {
        assertEquals(0, StatsCalculator.levelFor(0))
        assertEquals(1, StatsCalculator.levelFor(60))
        assertEquals(2, StatsCalculator.levelFor(3600))
        assertEquals(3, StatsCalculator.levelFor(7200))
        assertEquals(4, StatsCalculator.levelFor(5 * 3600))
    }

    @Test
    fun subjectTotalsAreSortedAndClippedToThePeriod() {
        fun withSubject(start: Long, minutes: Long, subject: String?) =
            session(start, minutes).copy(subjectId = subject)
        val r = compute(
            listOf(
                withSubject(at(2026, 11, 26, 9), 30, "mat"),
                withSubject(at(2026, 11, 25, 9), 60, "fiz"),
                withSubject(at(2026, 11, 24, 9), 45, "mat"),
                withSubject(at(2026, 11, 24, 12), 20, null),
                withSubject(at(2026, 11, 22, 23, 30), 60, "fiz"), // only 30 min fall into this week
                withSubject(at(2026, 11, 10, 9), 300, "kim"), // previous weeks
            ),
            Period.WEEK,
        )
        assertEquals(listOf("mat" to 4500L, "fiz" to 5400L, null to 1200L).sortedByDescending { it.second }, r.subjectTotals)
    }

    @Test
    fun goalDaysAndDayTotals() {
        val sessions = listOf(
            session(at(2026, 11, 23, 9), 120), // Mon: 2h, reaches 2h goal
            session(at(2026, 11, 24, 9), 60), // Tue: 1h
            session(at(2026, 11, 25, 23), 120), // Wed 1h + Thu 1h (crosses midnight)
            session(at(2026, 11, 26, 9), 60), // Thu: +1h = 2h
        )
        val week = StatsCalculator.compute(sessions, Period.WEEK, today, today, zone, monday, dailyGoalSec = 7200)
        assertEquals(2, week.goalDays)
        assertEquals(4, week.elapsedDays)
        assertEquals(0, compute(sessions, Period.WEEK).goalDays)
        assertEquals(7200L, StatsCalculator.totalForDay(sessions, today, zone))
    }

    @Test
    fun comparisonUsesTheSameStretchOfThePreviousPeriod() {
        val sessions = listOf(
            session(at(2026, 11, 16, 9), 60), // last week Monday
            session(at(2026, 11, 19, 9), 60), // last week Thursday
            session(at(2026, 11, 21, 9), 300), // last week Saturday: after "Thursday", not compared
            session(at(2026, 11, 24, 9), 90), // this week
        )
        val week = compute(sessions, Period.WEEK)
        assertEquals(5400L, week.totalSec)
        assertEquals(7200L, week.previousTotalSec)

        // A finished period is compared with the whole previous one.
        val lastWeek = compute(sessions, Period.WEEK, anchor = LocalDate.of(2026, 11, 19))
        assertEquals(0L, lastWeek.previousTotalSec)
    }

    @Test
    fun dayComparisonStopsAtTheCurrentHour() {
        val sessions = listOf(session(at(2026, 11, 25, 9), 60), session(at(2026, 11, 25, 20), 60))
        val r = StatsCalculator.compute(sessions, Period.DAY, today, today, zone, monday, nowHour = 12)
        assertEquals(3600L, r.previousTotalSec)
    }

    @Test
    fun hourOfDayAndStreakBridge() {
        val sessions = listOf(session(at(2026, 11, 26, 14), 30), session(at(2026, 11, 24, 14, 30), 60), session(at(2026, 11, 23, 9), 30))
        val r = compute(sessions, Period.WEEK)
        assertEquals(1800L + 1800L, r.hourOfDay[14])
        assertEquals(1800L, r.hourOfDay[15])
        assertEquals(1, r.currentStreakDays) // 25th missing
        val bridged = StatsCalculator.compute(sessions, Period.WEEK, today, today, zone, monday, streakBridge = setOf(LocalDate.of(2026, 11, 25)))
        assertEquals(3, bridged.currentStreakDays) // 23, 24, (25 frozen), 26
    }
}
