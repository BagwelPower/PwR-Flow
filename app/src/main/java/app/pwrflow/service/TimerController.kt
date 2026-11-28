package app.pwrflow.service

import android.content.Context
import app.pwrflow.data.db.FocusSessionEntity
import app.pwrflow.data.repo.SessionRepository
import app.pwrflow.data.settings.ActiveTimerStore
import app.pwrflow.domain.timer.Phase
import app.pwrflow.domain.timer.TimerState
import app.pwrflow.widget.ExternalSurfaces
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

/**
 * Single owner of timer transitions. Called from the UI, the foreground service, the end-of-session
 * alarm and the boot receiver; a mutex guarantees a session is finalized exactly once.
 */
class TimerController(
    private val context: Context,
    private val store: ActiveTimerStore,
    private val sessions: SessionRepository,
    private val dnd: DndController,
    private val alarms: TimerAlarmScheduler,
    private val notifications: TimerNotifications,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val mutex = Mutex()

    val state: Flow<TimerState?> = store.state
    val breakReady: Flow<Boolean> = store.breakReady
    val completedInCycle: Flow<Int> = store.completedInCycle

    suspend fun startFocus(
        minutes: Int,
        taskId: String?,
        subjectId: String? = null,
        test: Boolean = false,
        /** Hard mode limits pauses per session; null = unlimited. */
        maxPauses: Int? = null,
    ) = mutex.withLock {
        if (store.current() != null) return@withLock
        val now = clock()
        val state = TimerState(
            phase = Phase.FOCUS,
            sessionId = UUID.randomUUID().toString(),
            taskId = taskId,
            subjectId = subjectId,
            startedAt = now,
            test = test,
            pausesLeft = maxPauses,
            plannedDurationMs = minutes * 60_000L,
            dndPreviousFilter = dnd.enterFocusMode(),
        )
        begin(state)
    }

    /** Starts a break; a long break also starts a new Pomodoro cycle. */
    suspend fun startBreak(minutes: Int, long: Boolean = false) = mutex.withLock {
        if (store.current() != null) return@withLock
        val now = clock()
        if (long) store.setCompletedInCycle(0)
        begin(
            TimerState(
                phase = Phase.BREAK,
                sessionId = UUID.randomUUID().toString(),
                startedAt = now,
                plannedDurationMs = minutes * 60_000L,
                longBreak = long,
            ),
        )
    }

    /** Skipping a due long break also starts a new cycle, so it is not offered again right away. */
    suspend fun skipBreak(long: Boolean = false) = mutex.withLock {
        if (long) store.setCompletedInCycle(0)
        store.setBreakReady(false)
    }

    suspend fun pause() = mutex.withLock {
        val state = store.current() ?: return@withLock
        if (!state.canPause) return@withLock
        alarms.cancel()
        store.save(state.pause(clock()))
        ExternalSurfaces.refresh(context)
    }

    suspend fun resume() = mutex.withLock {
        val state = store.current() ?: return@withLock
        if (!state.isPaused) return@withLock
        val resumed = state.resume(clock())
        store.save(resumed)
        alarms.schedule(resumed.plannedEndAt())
        ExternalSurfaces.refresh(context)
    }

    /** User pressed "Stop" before the time was up. A focus session is saved as not completed. */
    suspend fun stop() = mutex.withLock {
        val state = store.current() ?: return@withLock
        val now = clock()
        if (state.isFinished(now)) {
            finish(state, now, completed = true)
        } else {
            finish(state, now, completed = false)
        }
    }

    /** Finishes the timer if its time is up. Returns true if a timer is still running afterwards. */
    suspend fun completeIfDue(): Boolean = mutex.withLock {
        val state = store.current() ?: return@withLock false
        val now = clock()
        if (state.isFinished(now)) {
            finish(state, now, completed = true)
            false
        } else {
            true
        }
    }

    /**
     * Called when the app process comes back (app opened, device rebooted, app updated): finishes
     * an overdue timer, or re-arms the alarm and the foreground service for a running one.
     */
    suspend fun restore() {
        val stillRunning = completeIfDue()
        if (!stillRunning) return
        val state = store.current() ?: return
        if (!state.isPaused) alarms.schedule(state.plannedEndAt())
        FocusTimerService.start(context)
    }

    private suspend fun begin(state: TimerState) {
        store.setBreakReady(false)
        store.save(state)
        alarms.schedule(state.plannedEndAt())
        FocusTimerService.start(context)
        ExternalSurfaces.refresh(context)
    }

    private suspend fun finish(state: TimerState, now: Long, completed: Boolean) {
        alarms.cancel()
        val endTime = state.pausedAt ?: if (completed) minOf(now, state.plannedEndAt()) else now
        when (state.phase) {
            Phase.FOCUS -> if (state.test) {
                // Device check: everything a real session does except recording it.
                dnd.restore(state.dndPreviousFilter)
                store.save(null)
                if (completed) notifications.showTestCompleted()
            } else {
                dnd.restore(state.dndPreviousFilter)
                val activeMs = if (completed) state.plannedDurationMs else state.activeElapsedMs(now)
                // Very short aborted sessions (accidental taps) are not recorded.
                if (completed || activeMs >= MIN_RECORDED_MS) {
                    sessions.save(
                        FocusSessionEntity(
                            id = state.sessionId,
                            startTime = state.startedAt,
                            endTime = endTime,
                            plannedDurationSec = state.plannedDurationMs / 1000,
                            actualDurationSec = activeMs / 1000,
                            pausedDurationSec = state.pausedMs(endTime) / 1000,
                            completed = completed,
                            taskId = state.taskId,
                            createdAt = now,
                            updatedAt = now,
                            subjectId = state.subjectId,
                        ),
                    )
                }
                store.save(null)
                if (completed) {
                    store.setCompletedInCycle(store.completedInCycle() + 1)
                    store.setBreakReady(true)
                    notifications.showFocusCompleted(state.plannedDurationMs / 60_000)
                }
            }
            Phase.BREAK -> {
                store.save(null)
                if (completed) notifications.showBreakCompleted()
            }
        }
        ExternalSurfaces.refresh(context)
    }

    companion object {
        const val MIN_RECORDED_MS = 60_000L
        const val HARD_MODE_MAX_PAUSES = 2
    }
}
