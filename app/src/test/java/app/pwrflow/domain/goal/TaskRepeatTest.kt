package app.pwrflow.domain.goal

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TaskRepeatTest {
    private val thursday = LocalDate.of(2026, 11, 26)

    @Test
    fun oneOffTasksUseTheDoneFlag() {
        assertTrue(TaskSchedule.isDone(true, TaskRepeat.NONE, null, thursday))
        assertFalse(TaskSchedule.isDone(false, TaskRepeat.NONE, thursday.toEpochDay(), thursday))
    }

    @Test
    fun dailyTasksResetEachDay() {
        assertTrue(TaskSchedule.isDone(false, TaskRepeat.DAILY, thursday.toEpochDay(), thursday))
        assertFalse(TaskSchedule.isDone(true, TaskRepeat.DAILY, thursday.toEpochDay(), thursday.plusDays(1)))
        assertFalse(TaskSchedule.isDone(false, TaskRepeat.DAILY, null, thursday))
    }

    @Test
    fun weeklyTasksResetOnMonday() {
        val monday = LocalDate.of(2026, 11, 23)
        assertTrue(TaskSchedule.isDone(false, TaskRepeat.WEEKLY, monday.toEpochDay(), thursday))
        assertTrue(TaskSchedule.isDone(false, TaskRepeat.WEEKLY, monday.toEpochDay(), monday.plusDays(6)))
        assertFalse(TaskSchedule.isDone(false, TaskRepeat.WEEKLY, monday.toEpochDay(), monday.plusDays(7)))
        assertFalse(TaskSchedule.isDone(false, TaskRepeat.WEEKLY, monday.minusDays(1).toEpochDay(), monday))
    }

    @Test
    fun unknownValuesFallBackToNone() {
        assertTrue(TaskRepeat.parse("HOURLY") == TaskRepeat.NONE)
        assertTrue(TaskRepeat.parse(null) == TaskRepeat.NONE)
    }

    @Test
    fun forTodayReopensYesterdaysDailyTaskAndSortsDoneLast() {
        val tasks = listOf(
            app.pwrflow.data.db.TaskEntity("done", "A", true, 3, 3),
            app.pwrflow.data.db.TaskEntity("daily-old", "B", false, 2, 2, repeat = "DAILY", lastDoneEpochDay = thursday.minusDays(1).toEpochDay()),
            app.pwrflow.data.db.TaskEntity("daily-today", "C", false, 1, 1, repeat = "DAILY", lastDoneEpochDay = thursday.toEpochDay()),
            app.pwrflow.data.db.TaskEntity("open", "D", false, 0, 0),
        )
        val shown = TaskSchedule.forToday(tasks, thursday)
        assertTrue(shown.first { it.id == "daily-today" }.done)
        assertFalse(shown.first { it.id == "daily-old" }.done)
        assertTrue(shown.takeWhile { !it.done }.map { it.id }.toSet() == setOf("daily-old", "open"))
    }
}
