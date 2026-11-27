package app.pwrflow.domain.gamification

import app.pwrflow.domain.stats.SessionRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class GamificationTest {
    private val zone = ZoneId.of("Europe/Istanbul")
    private val today = LocalDate.of(2026, 11, 27)

    private fun at(day: LocalDate, h: Int) = day.atTime(h, 0).atZone(zone).toInstant().toEpochMilli()
    private fun s(day: LocalDate, h: Int, min: Long, subject: String? = null, manual: Boolean = false, completed: Boolean = true) =
        SessionRecord(at(day, h), at(day, h) + min * 60_000, min * 60, completed, subject, manual)

    @Test
    fun levels() {
        assertEquals(1, Levels.of(0).level)
        assertEquals(1, Levels.of(99).level)
        assertEquals(2, Levels.of(100).level)
        assertEquals(3, Levels.of(300).level)
        val l = Levels.of(450)
        assertEquals(3, l.level)
        assertEquals(0.5f, l.progress, 0.001f)
        assertEquals(150L, l.xpToNext)
    }

    @Test
    fun sessionXp() {
        assertEquals(30, XpRules.forSession(s(today, 9, 25)))
        assertEquals(25, XpRules.forSession(s(today, 9, 25, manual = true)))
        assertEquals(10, XpRules.forSession(s(today, 9, 10, completed = false)))
    }

    @Test
    fun questsAreStablePerDayAndDistinct() {
        val a = Quests.forDay(today)
        assertEquals(a, Quests.forDay(today))
        assertEquals(3, a.size)
        assertEquals(3, a.map { it.kind }.distinct().size)
        // Over a few weeks every quest kind shows up.
        val kinds = (0L until 30L).flatMap { Quests.forDay(today.plusDays(it)) }.map { it.kind }.toSet()
        assertEquals(QuestKind.entries.toSet(), kinds)
    }

    @Test
    fun questProgress() {
        val quests = listOf(
            Quest(QuestKind.FOCUS_MINUTES, 45), Quest(QuestKind.SESSIONS, 2), Quest(QuestKind.EARLY_SESSION, 1),
            Quest(QuestKind.TWO_SUBJECTS, 2), Quest(QuestKind.LONG_SESSION, 1),
        )
        val sessions = listOf(s(today, 9, 25, "mat"), s(today, 14, 50, "fiz"), s(today, 20, 30, manual = true))
        val p = Quests.progress(quests, sessions, 105 * 60, zone).associate { it.quest.kind to it }
        assertTrue(p.getValue(QuestKind.FOCUS_MINUTES).done)
        assertTrue(p.getValue(QuestKind.SESSIONS).done) // manual entry does not count, two timed ones do
        assertTrue(p.getValue(QuestKind.EARLY_SESSION).done)
        assertTrue(p.getValue(QuestKind.TWO_SUBJECTS).done)
        assertTrue(p.getValue(QuestKind.LONG_SESSION).done)
        val none = Quests.progress(quests, emptyList(), 0, zone)
        assertTrue(none.none { it.done })
    }

    @Test
    fun summaryAddsGoalBonusAndQuests() {
        val sessions = listOf(s(today, 9, 60), s(today.minusDays(1), 9, 25))
        val withGoal = Gamification.summarize(sessions, dailyGoalSec = 3600, today = today, zone = zone)
        val noGoal = Gamification.summarize(sessions, dailyGoalSec = 0, today = today, zone = zone)
        assertEquals(XpRules.DAILY_GOAL_BONUS.toLong(), withGoal.level.totalXp - noGoal.level.totalXp)
        assertTrue(withGoal.todayXp >= 65)
        assertEquals(3, withGoal.todayQuests.size)
    }

    @Test
    fun streakFreezeEarnedAndUsed() {
        val start = LocalDate.of(2026, 11, 1)
        val active = (0L until 7L).map { start.plusDays(it) }.toMutableSet() // Nov 1-7
        // Feature starts on Oct 31 (nothing earned retroactively before that).
        var state = StreakState(reconciledThrough = start.minusDays(1))
        state = StreakKeeper.reconcile(state, active, today = LocalDate.of(2026, 11, 8))
        assertEquals(1, state.freezes)

        // Nov 8 missed, Nov 9 active again -> the freeze covers Nov 8.
        active += LocalDate.of(2026, 11, 9)
        state = StreakKeeper.reconcile(state, active, today = LocalDate.of(2026, 11, 10))
        assertEquals(0, state.freezes)
        assertEquals(setOf(LocalDate.of(2026, 11, 8)), state.frozenDays)
        assertEquals(8, StreakKeeper.streakEndingAt(LocalDate.of(2026, 11, 9), active, state.frozenDays))

        // Running it again changes nothing.
        assertEquals(state, StreakKeeper.reconcile(state, active, today = LocalDate.of(2026, 11, 10)))

        // Two more missed days without freezes break the streak.
        state = StreakKeeper.reconcile(state, active, today = LocalDate.of(2026, 11, 12))
        assertEquals(0, StreakKeeper.streakEndingAt(LocalDate.of(2026, 11, 11), active, state.frozenDays))
    }

    @Test
    fun firstRunStartsFresh() {
        val state = StreakKeeper.reconcile(StreakState(), emptySet(), today)
        assertEquals(today.minusDays(1), state.reconciledThrough)
        assertEquals(0, state.freezes)
    }

    @Test
    fun freezesAreCapped() {
        val start = LocalDate.of(2026, 10, 1)
        val active = (0L until 30L).map { start.plusDays(it) }.toSet()
        val state = StreakKeeper.reconcile(StreakState(reconciledThrough = start.minusDays(1)), active, start.plusDays(30))
        assertEquals(StreakKeeper.MAX_HELD, state.freezes)
        assertFalse(state.frozenDays.isNotEmpty())
    }
}
