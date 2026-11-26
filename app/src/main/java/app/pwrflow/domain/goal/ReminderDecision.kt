package app.pwrflow.domain.goal

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

sealed interface Reminder {
    /** Nothing studied yet today. */
    data object NotStarted : Reminder

    /** Some study done, but the daily goal is not reached yet. */
    data class GoalRemaining(val remainingSec: Long) : Reminder
}

object ReminderDecision {
    /** Returns the reminder to show, or null when it would only be noise. */
    fun evaluate(todaySec: Long, goalMinutes: Int, sessionRunning: Boolean): Reminder? {
        if (sessionRunning) return null
        val goalSec = goalMinutes * 60L
        return when {
            goalSec > 0 && todaySec >= goalSec -> null
            goalSec > 0 && todaySec > 0 -> Reminder.GoalRemaining(goalSec - todaySec)
            todaySec > 0 -> null
            else -> Reminder.NotStarted
        }
    }

    /** Next wall-clock moment for [minuteOfDay] strictly after [now]. */
    fun nextTrigger(minuteOfDay: Int, now: Long, zone: ZoneId): Long {
        val nowLocal = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(now), zone)
        var candidate = LocalDate.from(nowLocal).atStartOfDay().plusMinutes(minuteOfDay.toLong())
        if (!candidate.isAfter(nowLocal)) candidate = candidate.plusDays(1)
        return candidate.atZone(zone).toInstant().toEpochMilli()
    }
}
