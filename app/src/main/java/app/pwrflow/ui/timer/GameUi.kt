package app.pwrflow.ui.timer

import app.pwrflow.data.db.FocusSessionEntity
import app.pwrflow.domain.gamification.Gamification
import app.pwrflow.domain.gamification.LevelInfo
import app.pwrflow.domain.gamification.Levels
import app.pwrflow.domain.gamification.QuestProgress
import app.pwrflow.domain.gamification.WeeklyQuestProgress
import app.pwrflow.domain.gamification.StreakState
import app.pwrflow.domain.gamification.XpRules
import app.pwrflow.domain.stats.SessionRecord
import app.pwrflow.domain.stats.StatsCalculator
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

enum class DayMark { ACTIVE, FROZEN, MISSED, TODAY, FUTURE }

/** What the celebration after a completed focus session shows. */
data class CelebrationInfo(
    val sessionId: String,
    val endedAt: Long,
    val minutes: Int,
    val xp: Int,
    val streakDays: Int,
    /** First session of the day: the streak just grew. */
    val streakExtended: Boolean,
    val questsDoneToday: Int,
)

/** Celebrations are only for sessions that just ended, never for old ones after an app update. */
const val CELEBRATION_WINDOW_MS = 2 * 60 * 60 * 1000L

data class GameUi(
    val level: LevelInfo = Levels.of(0),
    val todayXp: Long = 0,
    val quests: List<QuestProgress> = emptyList(),
    val streakDays: Int = 0,
    val freezes: Int = 0,
    val week: List<Pair<LocalDate, DayMark>> = emptyList(),
    val celebration: CelebrationInfo? = null,
    val weekQuests: List<WeeklyQuestProgress> = emptyList(),
    val weekDaysLeft: Int = 7,
)

object GameUiBuilder {
    fun build(
        sessions: List<FocusSessionEntity>,
        dailyGoalSec: Long,
        streak: StreakState,
        today: LocalDate,
        zone: ZoneId,
        firstDayOfWeek: DayOfWeek,
    ): GameUi {
        val records = sessions.map { SessionRecord(it.startTime, it.endTime, it.actualDurationSec, it.completed, it.subjectId, it.manual) }
        val summary = Gamification.summarize(records, dailyGoalSec, today, zone)
        val daily = StatsCalculator.activeDays(records, zone)
        val active = daily.filterValues { it >= 60 }.keys
        val streakDays = StatsCalculator.currentStreak(daily, today, streak.frozenDays)

        val weekStart = today.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
        val week = (0L until 7L).map { i ->
            val day = weekStart.plusDays(i)
            day to when {
                day in active -> DayMark.ACTIVE
                day in streak.frozenDays -> DayMark.FROZEN
                day == today -> DayMark.TODAY
                day.isAfter(today) -> DayMark.FUTURE
                else -> DayMark.MISSED
            }
        }

        val last = sessions.filter { it.completed && !it.manual }.maxByOrNull { it.endTime }
        val celebration = last?.let { s ->
            val sessionDay = Instant.ofEpochMilli(s.startTime).atZone(zone).toLocalDate()
            val earlierToday = sessions.any {
                it.id != s.id && it.endTime <= s.startTime &&
                    Instant.ofEpochMilli(it.startTime).atZone(zone).toLocalDate() == sessionDay
            }
            CelebrationInfo(
                sessionId = s.id,
                endedAt = s.endTime,
                minutes = (s.actualDurationSec / 60).toInt(),
                xp = XpRules.forSession(SessionRecord(s.startTime, s.endTime, s.actualDurationSec, s.completed, s.subjectId, s.manual)),
                streakDays = streakDays,
                streakExtended = !earlierToday && sessionDay == today,
                questsDoneToday = summary.todayQuests.count { it.done },
            )
        }
        return GameUi(
            summary.level, summary.todayXp, summary.todayQuests, streakDays, streak.freezes, week, celebration,
            summary.weekQuests, summary.weekDaysLeft,
        )
    }
}
