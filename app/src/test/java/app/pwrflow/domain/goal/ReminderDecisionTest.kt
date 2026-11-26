package app.pwrflow.domain.goal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class ReminderDecisionTest {
    @Test
    fun withoutGoal() {
        assertEquals(Reminder.NotStarted, ReminderDecision.evaluate(0, 0, false))
        assertNull(ReminderDecision.evaluate(600, 0, false))
    }

    @Test
    fun withGoal() {
        assertEquals(Reminder.NotStarted, ReminderDecision.evaluate(0, 240, false))
        assertEquals(Reminder.GoalRemaining(3 * 3600L), ReminderDecision.evaluate(3600, 240, false))
        assertNull(ReminderDecision.evaluate(4 * 3600, 240, false))
    }

    @Test
    fun neverWhileASessionRuns() {
        assertNull(ReminderDecision.evaluate(0, 240, true))
    }

    @Test
    fun nextTrigger() {
        val zone = ZoneId.of("Europe/Istanbul")
        fun at(h: Int, m: Int, day: Int = 26) = LocalDateTime.of(2026, 11, day, h, m).atZone(zone).toInstant().toEpochMilli()
        assertEquals(at(19, 0), ReminderDecision.nextTrigger(19 * 60, at(18, 30), zone))
        assertEquals(at(19, 0, 27), ReminderDecision.nextTrigger(19 * 60, at(19, 0), zone))
        assertEquals(at(19, 0, 27), ReminderDecision.nextTrigger(19 * 60, at(22, 0), zone))
    }
}
