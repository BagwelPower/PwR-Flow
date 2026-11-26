package app.pwrflow.domain.badges

import app.pwrflow.domain.stats.SessionRecord
import app.pwrflow.domain.stats.StatsCalculator
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class Badge(val target: Long) {
    FIRST_SESSION(1),
    SESSIONS_100(100),
    HOURS_10(10),
    HOURS_50(50),
    HOURS_100(100),
    HOURS_500(500),
    STREAK_3(3),
    STREAK_7(7),
    STREAK_30(30),
    DAY_4H(4),
    DAY_8H(8),
    EARLY_BIRD(1),
    NIGHT_OWL(1),
    FIRST_EXAM(1),
    EXAMS_10(10),
}

/** Progress is capped at the target; unlocked when progress reaches it. */
data class BadgeState(val badge: Badge, val progress: Long) {
    val unlocked: Boolean get() = progress >= badge.target
}

/**
 * Badges are derived from existing data every time (nothing extra is stored), so they survive
 * backup/restore and can never get out of sync.
 *
 * Study-time badges (hours, streaks, long days) also count manual entries; badges about timed
 * sessions (count, early bird, night owl) only count completed sessions timed in the app.
 */
object BadgeCalculator {
    private const val EARLY_BIRD_BEFORE_HOUR = 7
    private const val NIGHT_OWL_FROM_HOUR = 23
    private const val NIGHT_OWL_UNTIL_HOUR = 4

    fun evaluate(sessions: List<SessionRecord>, examCount: Int, zone: ZoneId): List<BadgeState> {
        val timed = sessions.filter { it.completed && !it.manual }
        val hourly = StatsCalculator.distributeByHour(sessions, zone)
        val daily = HashMap<LocalDate, Double>()
        hourly.forEach { (hour, sec) -> daily.merge(hour.toLocalDate(), sec, Double::plus) }
        val totalHours = (daily.values.sum() / 3600).toLong()
        val bestDayHours = ((daily.values.maxOrNull() ?: 0.0) / 3600).toLong()
        val longestStreak = longestStreak(daily.filterValues { it >= 60 }.keys)
        val startHours = timed.map { Instant.ofEpochMilli(it.startTime).atZone(zone).hour }
        val early = startHours.count { it < EARLY_BIRD_BEFORE_HOUR && it >= NIGHT_OWL_UNTIL_HOUR }.toLong()
        val night = startHours.count { it >= NIGHT_OWL_FROM_HOUR || it < NIGHT_OWL_UNTIL_HOUR }.toLong()

        return Badge.entries.map { badge ->
            val raw = when (badge) {
                Badge.FIRST_SESSION, Badge.SESSIONS_100 -> timed.size.toLong()
                Badge.HOURS_10, Badge.HOURS_50, Badge.HOURS_100, Badge.HOURS_500 -> totalHours
                Badge.STREAK_3, Badge.STREAK_7, Badge.STREAK_30 -> longestStreak.toLong()
                Badge.DAY_4H, Badge.DAY_8H -> bestDayHours
                Badge.EARLY_BIRD -> early
                Badge.NIGHT_OWL -> night
                Badge.FIRST_EXAM, Badge.EXAMS_10 -> examCount.toLong()
            }
            BadgeState(badge, raw.coerceAtMost(badge.target))
        }
    }

    private fun longestStreak(activeDays: Set<LocalDate>): Int {
        var best = 0
        for (day in activeDays) {
            if (day.minusDays(1) in activeDays) continue // not the start of a run
            var length = 1
            while (day.plusDays(length.toLong()) in activeDays) length++
            best = maxOf(best, length)
        }
        return best
    }
}
