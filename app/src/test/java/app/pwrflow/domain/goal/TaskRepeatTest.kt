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
}
