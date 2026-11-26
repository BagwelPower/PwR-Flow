package app.pwrflow.domain.goal

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Days left until the exam, or null when no date is set or the exam is already over. */
fun daysUntilExam(examDate: LocalDate?, today: LocalDate): Long? {
    if (examDate == null) return null
    val days = ChronoUnit.DAYS.between(today, examDate)
    return days.takeIf { it >= 0 }
}

/** Progress towards the daily goal in 0..1 (can exceed 1 when the goal is passed). */
fun goalProgress(todaySec: Long, goalMinutes: Int): Float =
    if (goalMinutes <= 0) 0f else todaySec / (goalMinutes * 60f)
