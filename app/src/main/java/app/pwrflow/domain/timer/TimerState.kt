package app.pwrflow.domain.timer

import kotlinx.serialization.Serializable

@Serializable
enum class Phase { FOCUS, BREAK }

/**
 * Persisted state of the running timer.
 *
 * Remaining time is always derived from wall-clock timestamps, never from an in-memory counter,
 * so the timer stays correct if the service or the whole process is killed and restarted.
 */
@Serializable
data class TimerState(
    val phase: Phase,
    /** UUID of the FocusSession that will be written when a focus phase ends. */
    val sessionId: String,
    val taskId: String? = null,
    val subjectId: String? = null,
    val startedAt: Long,
    val plannedDurationMs: Long,
    /** Non-null while paused: the moment the pause started. */
    val pausedAt: Long? = null,
    /** Sum of all finished pauses. */
    val totalPausedMs: Long = 0,
    /** Interruption filter that was active before we enabled DND; null if we did not touch DND. */
    val dndPreviousFilter: Int? = null,
    /** True for the long break of the Pomodoro cycle. */
    val longBreak: Boolean = false,
    /** Short device-check session: runs the real flow (DND, notification, alarm) but is not recorded. */
    val test: Boolean = false,
    /** Pauses still allowed in this session (hard mode); null means unlimited. */
    val pausesLeft: Int? = null,
) {
    val isPaused: Boolean get() = pausedAt != null

    /** Focused (non-paused) time elapsed at [now]. */
    fun activeElapsedMs(now: Long): Long {
        val reference = pausedAt ?: now
        return (reference - startedAt - totalPausedMs).coerceIn(0, plannedDurationMs)
    }

    fun remainingMs(now: Long): Long = plannedDurationMs - activeElapsedMs(now)

    fun isFinished(now: Long): Boolean = !isPaused && remainingMs(now) <= 0

    /** Wall-clock moment the timer ends if it is not paused again. Only meaningful while running. */
    fun plannedEndAt(): Long = startedAt + plannedDurationMs + totalPausedMs

    /** Total paused time at [now], including a pause that is still ongoing. */
    fun pausedMs(now: Long): Long = totalPausedMs + (pausedAt?.let { (now - it).coerceAtLeast(0) } ?: 0)

    val canPause: Boolean get() = !isPaused && (pausesLeft == null || pausesLeft > 0)

    fun pause(now: Long): TimerState =
        if (!canPause) this else copy(pausedAt = now, pausesLeft = pausesLeft?.minus(1))

    fun resume(now: Long): TimerState {
        val pausedSince = pausedAt ?: return this
        return copy(pausedAt = null, totalPausedMs = totalPausedMs + (now - pausedSince).coerceAtLeast(0))
    }
}
