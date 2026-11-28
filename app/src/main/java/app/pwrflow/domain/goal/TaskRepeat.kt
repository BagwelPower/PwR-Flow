package app.pwrflow.domain.goal

import app.pwrflow.data.db.TaskEntity
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** How often a task comes back. A recurring task is "done" only for the current day or week. */
enum class TaskRepeat {
    NONE, DAILY, WEEKLY;

    companion object {
        fun parse(value: String?): TaskRepeat = entries.firstOrNull { it.name == value } ?: NONE
    }
}

object TaskSchedule {
    /** Whether a task counts as done on [today]. */
    fun isDone(done: Boolean, repeat: TaskRepeat, lastDoneEpochDay: Long?, today: LocalDate): Boolean = when (repeat) {
        TaskRepeat.NONE -> done
        TaskRepeat.DAILY -> lastDoneEpochDay == today.toEpochDay()
        TaskRepeat.WEEKLY -> lastDoneEpochDay?.let { LocalDate.ofEpochDay(it) }
            ?.let { weekStart(it) == weekStart(today) && !it.isAfter(today) } == true
    }

    /**
     * Tasks as they should look today: `done` reflects the current day/week for recurring tasks.
     * Open tasks first (nearest due date first, then newest), done ones after.
     */
    fun forToday(tasks: List<TaskEntity>, today: LocalDate): List<TaskEntity> =
        tasks.map { it.copy(done = isDone(it.done, TaskRepeat.parse(it.repeat), it.lastDoneEpochDay, today)) }
            .sortedWith(
                compareBy<TaskEntity> { it.done }
                    .thenBy { it.dueDateEpochDay == null }
                    .thenBy { it.dueDateEpochDay }
                    .thenByDescending { it.createdAt },
            )

    private fun weekStart(day: LocalDate) = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
}
