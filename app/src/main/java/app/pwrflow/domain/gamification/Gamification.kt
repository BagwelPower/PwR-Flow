package app.pwrflow.domain.gamification

import app.pwrflow.domain.stats.SessionRecord
import app.pwrflow.domain.stats.StatsCalculator
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import kotlin.random.Random

/** XP rules. Everything is derived from stored sessions, so XP never gets out of sync with the data. */
object XpRules {
    const val PER_MINUTE = 1
    /** Only for sessions completed with the timer (not manual entries). */
    const val COMPLETED_SESSION_BONUS = 5
    const val DAILY_GOAL_BONUS = 20
    const val QUEST_XP = 10
    const val WEEKLY_QUEST_XP = 50

    fun forSession(s: SessionRecord): Int =
        (s.actualSec / 60).toInt() * PER_MINUTE + if (s.completed && !s.manual) COMPLETED_SESSION_BONUS else 0
}

data class LevelInfo(val level: Int, val totalXp: Long, val levelStartXp: Long, val nextLevelXp: Long) {
    val progress: Float get() = ((totalXp - levelStartXp).toFloat() / (nextLevelXp - levelStartXp)).coerceIn(0f, 1f)
    val xpToNext: Long get() = nextLevelXp - totalXp
}

object Levels {
    /** XP needed to reach [level]: 0, 100, 300, 600, 1000, ... (each level a bit harder). */
    fun threshold(level: Int): Long = 50L * (level - 1) * level

    fun of(totalXp: Long): LevelInfo {
        var level = 1
        while (totalXp >= threshold(level + 1)) level++
        return LevelInfo(level, totalXp, threshold(level), threshold(level + 1))
    }
}

enum class QuestKind { FOCUS_MINUTES, SESSIONS, EARLY_SESSION, TWO_SUBJECTS, LONG_SESSION }

data class Quest(val kind: QuestKind, val target: Int)

data class QuestProgress(val quest: Quest, val progress: Int) {
    val done: Boolean get() = progress >= quest.target
}

object Quests {
    const val PER_DAY = 3
    const val EARLY_BEFORE_HOUR = 10
    const val LONG_SESSION_MINUTES = 45

    /** Three quests per day, the same every time for a given date. */
    fun forDay(day: LocalDate): List<Quest> {
        val random = Random(day.toEpochDay() * 7919 + 17)
        return QuestKind.entries.shuffled(random).take(PER_DAY).map { kind ->
            when (kind) {
                QuestKind.FOCUS_MINUTES -> Quest(kind, listOf(30, 45, 60, 90).random(random))
                QuestKind.SESSIONS -> Quest(kind, listOf(2, 3).random(random))
                QuestKind.EARLY_SESSION -> Quest(kind, 1)
                QuestKind.TWO_SUBJECTS -> Quest(kind, 2)
                QuestKind.LONG_SESSION -> Quest(kind, 1)
            }
        }
    }

    /**
     * Progress on a day's quests. [daySessions] are sessions that started on that day; [dayFocusSec]
     * is the focus time that fell on that day.
     */
    fun progress(quests: List<Quest>, daySessions: List<SessionRecord>, dayFocusSec: Long, zone: ZoneId): List<QuestProgress> {
        val timedCompleted = daySessions.filter { it.completed && !it.manual }
        return quests.map { q ->
            val value = when (q.kind) {
                QuestKind.FOCUS_MINUTES -> (dayFocusSec / 60).toInt()
                QuestKind.SESSIONS -> timedCompleted.size
                QuestKind.EARLY_SESSION -> timedCompleted.count {
                    Instant.ofEpochMilli(it.startTime).atZone(zone).hour < EARLY_BEFORE_HOUR
                }
                QuestKind.TWO_SUBJECTS -> daySessions.mapNotNull { it.subjectId }.distinct().size
                QuestKind.LONG_SESSION -> timedCompleted.count { it.actualSec >= LONG_SESSION_MINUTES * 60 }
            }
            QuestProgress(q, value.coerceAtMost(q.target))
        }
    }
}

enum class WeeklyQuestKind { FOCUS_HOURS, ACTIVE_DAYS, SESSIONS, SUBJECTS, LONG_SESSIONS }

data class WeeklyQuest(val kind: WeeklyQuestKind, val target: Int)

data class WeeklyQuestProgress(val quest: WeeklyQuest, val progress: Int) {
    val done: Boolean get() = progress >= quest.target
}

/** Bigger quests that run Monday to Sunday, on top of the daily ones. */
object WeeklyQuests {
    const val PER_WEEK = 2
    const val ACTIVE_DAY_MINUTES = 30

    fun weekStart(day: LocalDate): LocalDate = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    /** Two quests per week, the same every time for a given week. */
    fun forWeek(weekStart: LocalDate): List<WeeklyQuest> {
        val random = Random(weekStart.toEpochDay() * 104_729 + 31)
        return WeeklyQuestKind.entries.shuffled(random).take(PER_WEEK).map { kind ->
            when (kind) {
                WeeklyQuestKind.FOCUS_HOURS -> WeeklyQuest(kind, listOf(4, 6, 8, 10).random(random))
                WeeklyQuestKind.ACTIVE_DAYS -> WeeklyQuest(kind, listOf(4, 5).random(random))
                WeeklyQuestKind.SESSIONS -> WeeklyQuest(kind, listOf(8, 12, 15).random(random))
                WeeklyQuestKind.SUBJECTS -> WeeklyQuest(kind, listOf(3, 4).random(random))
                WeeklyQuestKind.LONG_SESSIONS -> WeeklyQuest(kind, 3)
            }
        }
    }

    /**
     * Progress for one week. [weekSessions] started in that week; [focusByDay] is focus seconds per
     * day (only that week's days are read).
     */
    fun progress(
        quests: List<WeeklyQuest>,
        weekStart: LocalDate,
        weekSessions: List<SessionRecord>,
        focusByDay: Map<LocalDate, Double>,
    ): List<WeeklyQuestProgress> {
        val days = (0L until 7L).map { weekStart.plusDays(it) }
        val focusSec = days.sumOf { focusByDay[it] ?: 0.0 }
        val timedCompleted = weekSessions.filter { it.completed && !it.manual }
        return quests.map { q ->
            val value = when (q.kind) {
                WeeklyQuestKind.FOCUS_HOURS -> (focusSec / 3600).toInt()
                WeeklyQuestKind.ACTIVE_DAYS -> days.count { (focusByDay[it] ?: 0.0) >= ACTIVE_DAY_MINUTES * 60 }
                WeeklyQuestKind.SESSIONS -> timedCompleted.size
                WeeklyQuestKind.SUBJECTS -> weekSessions.mapNotNull { it.subjectId }.distinct().size
                WeeklyQuestKind.LONG_SESSIONS -> timedCompleted.count { it.actualSec >= Quests.LONG_SESSION_MINUTES * 60 }
            }
            WeeklyQuestProgress(q, value.coerceAtMost(q.target))
        }
    }
}

data class GamificationSummary(
    val level: LevelInfo,
    val todayXp: Long,
    val todayQuests: List<QuestProgress>,
    val weekQuests: List<WeeklyQuestProgress> = emptyList(),
    /** Days left in the quest week, today included (1..7). */
    val weekDaysLeft: Int = 7,
)

object Gamification {
    fun summarize(sessions: List<SessionRecord>, dailyGoalSec: Long, today: LocalDate, zone: ZoneId): GamificationSummary {
        val byDay = sessions.groupBy { Instant.ofEpochMilli(it.startTime).atZone(zone).toLocalDate() }
        val focusByDay = StatsCalculator.activeDays(sessions, zone)
        val days = (byDay.keys + focusByDay.keys + today).toSortedSet()
        var total = 0L
        var todayXp = 0L
        var todayQuests = emptyList<QuestProgress>()
        for (day in days) {
            val daySessions = byDay[day].orEmpty()
            val focusSec = (focusByDay[day] ?: 0.0).toLong()
            val quests = Quests.progress(Quests.forDay(day), daySessions, focusSec, zone)
            val xp = daySessions.sumOf { XpRules.forSession(it).toLong() } +
                (if (dailyGoalSec > 0 && focusSec >= dailyGoalSec) XpRules.DAILY_GOAL_BONUS else 0) +
                quests.count { it.done } * XpRules.QUEST_XP
            total += xp
            if (day == today) {
                todayXp = xp
                todayQuests = quests
            }
        }
        // Weekly quests: every week that has any data, plus the current one.
        val thisWeek = WeeklyQuests.weekStart(today)
        var weekQuests = emptyList<WeeklyQuestProgress>()
        val sessionsByWeek = sessions.groupBy { WeeklyQuests.weekStart(Instant.ofEpochMilli(it.startTime).atZone(zone).toLocalDate()) }
        for (week in (days.map(WeeklyQuests::weekStart) + thisWeek).toSortedSet()) {
            val progress = WeeklyQuests.progress(WeeklyQuests.forWeek(week), week, sessionsByWeek[week].orEmpty(), focusByDay)
            val xp = progress.count { it.done } * XpRules.WEEKLY_QUEST_XP
            total += xp
            if (week == thisWeek) {
                todayXp += progress.count { it.done && completedOn(it, today, week, sessionsByWeek[week].orEmpty(), focusByDay, zone) } *
                    XpRules.WEEKLY_QUEST_XP
                weekQuests = progress
            }
        }
        val daysLeft = (7 - (today.toEpochDay() - thisWeek.toEpochDay())).toInt()
        return GamificationSummary(Levels.of(total), todayXp, todayQuests, weekQuests, daysLeft)
    }

    /** A weekly quest counts toward "today's XP" on the day it was finished. */
    private fun completedOn(
        p: WeeklyQuestProgress,
        today: LocalDate,
        week: LocalDate,
        weekSessions: List<SessionRecord>,
        focusByDay: Map<LocalDate, Double>,
        zone: ZoneId,
    ): Boolean {
        if (today == week) return true
        val untilYesterday = weekSessions.filter { Instant.ofEpochMilli(it.startTime).atZone(zone).toLocalDate().isBefore(today) }
        val focusUntilYesterday = focusByDay.filterKeys { it.isBefore(today) }
        return !WeeklyQuests.progress(listOf(p.quest), week, untilYesterday, focusUntilYesterday).single().done
    }
}
