package app.pwrflow.domain.goal

import java.time.LocalDate
import java.time.temporal.ChronoUnit

sealed interface DueStatus {
    data class Overdue(val days: Long) : DueStatus
    data object Today : DueStatus
    data object Tomorrow : DueStatus
    data class InDays(val days: Long) : DueStatus
    /** More than a week away: show the date itself. */
    data class Later(val date: LocalDate) : DueStatus
}

fun dueStatus(due: LocalDate, today: LocalDate): DueStatus {
    val days = ChronoUnit.DAYS.between(today, due)
    return when {
        days < 0 -> DueStatus.Overdue(-days)
        days == 0L -> DueStatus.Today
        days == 1L -> DueStatus.Tomorrow
        days <= 7 -> DueStatus.InDays(days)
        else -> DueStatus.Later(due)
    }
}
