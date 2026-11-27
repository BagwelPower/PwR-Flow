package app.pwrflow.domain.gamification

import java.time.LocalDate

/**
 * Streak freezes: one is earned every [EARN_EVERY] consecutive active days (at most [MAX_HELD]).
 * When a day is missed, a held freeze is used automatically and that day keeps the streak alive.
 */
data class StreakState(
    val freezes: Int = 0,
    val frozenDays: Set<LocalDate> = emptySet(),
    /** Last day already processed; null means the feature has not started yet. */
    val reconciledThrough: LocalDate? = null,
)

object StreakKeeper {
    const val EARN_EVERY = 7
    const val MAX_HELD = 2

    /** Processes every finished day since the last run (up to yesterday). Pure and idempotent. */
    fun reconcile(state: StreakState, activeDays: Set<LocalDate>, today: LocalDate): StreakState {
        val yesterday = today.minusDays(1)
        val from = state.reconciledThrough ?: return state.copy(reconciledThrough = yesterday)
        if (!from.isBefore(yesterday)) return state

        var freezes = state.freezes
        val frozen = state.frozenDays.toMutableSet()
        var streak = streakEndingAt(from, activeDays, frozen)
        var day = from.plusDays(1)
        while (!day.isAfter(yesterday)) {
            when {
                day in activeDays -> {
                    streak++
                    if (streak % EARN_EVERY == 0) freezes = minOf(MAX_HELD, freezes + 1)
                }
                day in frozen -> Unit
                streak > 0 && freezes > 0 -> {
                    freezes--
                    frozen += day
                }
                else -> streak = 0
            }
            day = day.plusDays(1)
        }
        return StreakState(freezes, frozen, yesterday)
    }

    /** Active days in the run ending at [day]; frozen days bridge the run without counting. */
    fun streakEndingAt(day: LocalDate, activeDays: Set<LocalDate>, frozen: Set<LocalDate>): Int {
        var count = 0
        var d = day
        while (true) {
            when (d) {
                in activeDays -> count++
                in frozen -> Unit
                else -> return count
            }
            d = d.minusDays(1)
        }
    }
}
