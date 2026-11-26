package app.fokuskutusu.domain.timer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerStateTest {
    private val start = 1_000_000L
    private val minute = 60_000L
    private val state = TimerState(
        phase = Phase.FOCUS,
        sessionId = "s",
        startedAt = start,
        plannedDurationMs = 25 * minute,
    )

    @Test
    fun remainingIsDerivedFromWallClock() {
        assertEquals(25 * minute, state.remainingMs(start))
        assertEquals(15 * minute, state.remainingMs(start + 10 * minute))
        assertEquals(0, state.remainingMs(start + 30 * minute))
    }

    @Test
    fun pausingFreezesRemainingTime() {
        val paused = state.pause(start + 5 * minute)
        assertEquals(20 * minute, paused.remainingMs(start + 5 * minute))
        assertEquals(20 * minute, paused.remainingMs(start + 50 * minute))
        assertFalse(paused.isFinished(start + 50 * minute))
    }

    @Test
    fun resumingShiftsTheEndTimeByThePause() {
        val resumed = state.pause(start + 5 * minute).resume(start + 8 * minute)
        assertEquals(3 * minute, resumed.totalPausedMs)
        assertEquals(start + 28 * minute, resumed.plannedEndAt())
        assertEquals(10 * minute, resumed.remainingMs(start + 18 * minute))
        assertTrue(resumed.isFinished(start + 28 * minute))
        assertFalse(resumed.isFinished(start + 27 * minute))
    }

    @Test
    fun pausedTimeIncludesOngoingPause() {
        val paused = state.pause(start + 5 * minute)
        assertEquals(2 * minute, paused.pausedMs(start + 7 * minute))
    }

    @Test
    fun pauseAndResumeAreIdempotent() {
        val paused = state.pause(start + minute)
        assertEquals(paused, paused.pause(start + 2 * minute))
        assertEquals(state, state.resume(start + 2 * minute))
    }

    @Test
    fun clockGoingBackwardsNeverYieldsNegativeElapsed() {
        assertEquals(0, state.activeElapsedMs(start - minute))
        assertEquals(25 * minute, state.remainingMs(start - minute))
    }
}
