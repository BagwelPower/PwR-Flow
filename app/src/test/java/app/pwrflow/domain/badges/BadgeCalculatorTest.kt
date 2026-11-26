package app.pwrflow.domain.badges

import app.pwrflow.domain.stats.SessionRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class BadgeCalculatorTest {
    private val zone = ZoneId.of("Europe/Istanbul")

    private fun at(day: Int, h: Int, m: Int = 0) = LocalDateTime.of(2026, 11, day, h, m).atZone(zone).toInstant().toEpochMilli()
    private fun s(day: Int, h: Int, minutes: Long, manual: Boolean = false, completed: Boolean = true) =
        SessionRecord(at(day, h), at(day, h) + minutes * 60_000, minutes * 60, completed, manual = manual)

    private fun List<BadgeState>.of(b: Badge) = first { it.badge == b }

    @Test
    fun emptyHasNothingUnlocked() {
        assertTrue(BadgeCalculator.evaluate(emptyList(), 0, zone).none { it.unlocked })
    }

    @Test
    fun hoursStreaksAndLongDays() {
        val sessions = listOf(
            s(1, 9, 300), // 5h on day 1
            s(2, 9, 60),
            s(3, 9, 60),
            s(5, 9, 60), // gap on day 4
            s(6, 9, 30, manual = true),
        )
        val r = BadgeCalculator.evaluate(sessions, 0, zone)
        assertEquals(8L, r.of(Badge.HOURS_10).progress) // 5+1+1+1+0.5 = 8.5h
        assertTrue(r.of(Badge.STREAK_3).unlocked)
        assertEquals(3L, r.of(Badge.STREAK_7).progress)
        assertTrue(r.of(Badge.DAY_4H).unlocked)
        assertFalse(r.of(Badge.DAY_8H).unlocked)
    }

    @Test
    fun manualAndAbortedSessionsDoNotEarnTimedBadges() {
        val r = BadgeCalculator.evaluate(listOf(s(1, 6, 25, manual = true), s(1, 23, 10, completed = false)), 0, zone)
        assertFalse(r.of(Badge.FIRST_SESSION).unlocked)
        assertFalse(r.of(Badge.EARLY_BIRD).unlocked)
        assertFalse(r.of(Badge.NIGHT_OWL).unlocked)
    }

    @Test
    fun timeOfDayAndExamBadges() {
        val r = BadgeCalculator.evaluate(listOf(s(1, 6, 25), s(2, 23, 25), s(3, 2, 25)), 1, zone)
        assertTrue(r.of(Badge.FIRST_SESSION).unlocked)
        assertTrue(r.of(Badge.EARLY_BIRD).unlocked)
        assertTrue(r.of(Badge.NIGHT_OWL).unlocked)
        assertTrue(r.of(Badge.FIRST_EXAM).unlocked)
        assertEquals(1L, r.of(Badge.EXAMS_10).progress)
    }
}
