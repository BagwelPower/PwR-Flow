package app.pwrflow.data.backup

import app.pwrflow.data.db.ExamResultEntity
import app.pwrflow.data.db.FocusSessionEntity
import app.pwrflow.data.db.SubjectEntity
import app.pwrflow.data.db.StudyPlanEntity
import app.pwrflow.data.db.TaskEntity
import app.pwrflow.domain.goal.TaskRepeat
import app.pwrflow.data.settings.AppSettings
import app.pwrflow.data.settings.ThemeMode
import app.pwrflow.domain.sound.FocusSound
import app.pwrflow.domain.gamification.StreakKeeper
import app.pwrflow.domain.gamification.StreakState
import app.pwrflow.domain.profile.StudyLevel
import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Backup file format. Kept separate from the Room entities so the database schema can evolve
 * without breaking old backup files. Every field added after schema 1 has a default, so older
 * files still import.
 */
@Serializable
data class BackupFile(
    val format: String = FORMAT,
    val schemaVersion: Int = SCHEMA_VERSION,
    val exportedAt: Long,
    val settings: BackupSettings,
    val tasks: List<BackupTask>,
    val sessions: List<BackupSession>,
    val subjects: List<BackupSubject> = emptyList(),
    val exams: List<BackupExam> = emptyList(),
    val plan: List<BackupPlanEntry> = emptyList(),
    /** Streak freezes; added in 1.5, absent in older files. */
    val streak: BackupStreak? = null,
) {
    companion object {
        const val FORMAT = "pwrflow-backup"
        const val SCHEMA_VERSION = 4
    }
}

@Serializable
data class BackupSettings(
    val pomodoroMinutes: Int,
    val breakMinutes: Int,
    val selectedThemeColor: String,
    val hardMode: Boolean = false,
    val dailyGoalMinutes: Int = 0,
    val examName: String = AppSettings.DEFAULT_EXAM_NAME,
    val examDateEpochDay: Long? = null,
    val longBreakEnabled: Boolean = true,
    val longBreakMinutes: Int = AppSettings.DEFAULT_LONG_BREAK_MINUTES,
    val longBreakEvery: Int = AppSettings.DEFAULT_LONG_BREAK_EVERY,
    val reminderEnabled: Boolean = false,
    val reminderMinuteOfDay: Int = AppSettings.DEFAULT_REMINDER_MINUTE,
    val cardShowSubjects: Boolean = true,
    val studyLevel: String? = null,
    val themeMode: String? = null,
    val focusSound: String? = null,
) {
    fun applyTo(base: AppSettings) = base.copy(
        pomodoroMinutes = pomodoroMinutes,
        breakMinutes = breakMinutes,
        selectedThemeColor = selectedThemeColor.ifBlank { AppSettings.DEFAULT_THEME },
        hardMode = hardMode,
        dailyGoalMinutes = dailyGoalMinutes,
        examName = examName,
        examDateEpochDay = examDateEpochDay,
        longBreakEnabled = longBreakEnabled,
        longBreakMinutes = longBreakMinutes,
        longBreakEvery = longBreakEvery,
        reminderEnabled = reminderEnabled,
        reminderMinuteOfDay = reminderMinuteOfDay,
        cardShowSubjects = cardShowSubjects,
        studyLevel = StudyLevel.parse(studyLevel) ?: base.studyLevel,
        themeMode = ThemeMode.entries.firstOrNull { it.name == themeMode } ?: base.themeMode,
        focusSound = FocusSound.entries.firstOrNull { it.name == focusSound } ?: base.focusSound,
    )

    companion object {
        fun from(s: AppSettings) = BackupSettings(
            s.pomodoroMinutes, s.breakMinutes, s.selectedThemeColor, s.hardMode, s.dailyGoalMinutes,
            s.examName, s.examDateEpochDay, s.longBreakEnabled, s.longBreakMinutes, s.longBreakEvery,
            s.reminderEnabled, s.reminderMinuteOfDay, s.cardShowSubjects, s.studyLevel?.name, s.themeMode.name,
            s.focusSound.name,
        )
    }
}

@Serializable
data class BackupTask(
    val id: String,
    val title: String,
    val done: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val subjectId: String? = null,
    val dueDateEpochDay: Long? = null,
    val repeat: String = "NONE",
    val lastDoneEpochDay: Long? = null,
)

@Serializable
data class BackupPlanEntry(
    val id: String,
    val subjectId: String,
    val dayOfWeek: Int,
    val minutes: Int,
    val updatedAt: Long,
    val deletedAt: Long? = null,
)

@Serializable
data class BackupSession(
    val id: String,
    val startTime: Long,
    val endTime: Long,
    val plannedDurationSec: Long,
    val actualDurationSec: Long,
    val pausedDurationSec: Long = 0,
    val completed: Boolean,
    val taskId: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val subjectId: String? = null,
    val manual: Boolean = false,
)

@Serializable
data class BackupSubject(
    val id: String,
    val name: String,
    val sortOrder: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
)

@Serializable
data class BackupExam(
    val id: String,
    val examType: String,
    val name: String,
    val dateEpochDay: Long,
    val sectionsJson: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
)

@Serializable
data class BackupStreak(
    val freezes: Int,
    val frozenDays: List<Long>,
    val reconciledThrough: Long? = null,
) {
    fun toState() = StreakState(
        freezes = freezes.coerceIn(0, StreakKeeper.MAX_HELD),
        frozenDays = frozenDays.map(LocalDate::ofEpochDay).toSet(),
        reconciledThrough = reconciledThrough?.let(LocalDate::ofEpochDay),
    )

    companion object {
        fun from(s: StreakState) = BackupStreak(s.freezes, s.frozenDays.map { it.toEpochDay() }.sorted(), s.reconciledThrough?.toEpochDay())

        /** Never loses anything: union of frozen days, the higher freeze count and the later checkpoint. */
        fun merge(local: StreakState, incoming: StreakState) = StreakState(
            freezes = maxOf(local.freezes, incoming.freezes),
            frozenDays = local.frozenDays + incoming.frozenDays,
            reconciledThrough = listOfNotNull(local.reconciledThrough, incoming.reconciledThrough).maxOrNull(),
        )
    }
}

class InvalidBackupException(message: String) : Exception(message)

/** Everything stored locally, including tombstones. */
data class LocalData(
    val tasks: List<TaskEntity> = emptyList(),
    val sessions: List<FocusSessionEntity> = emptyList(),
    val subjects: List<SubjectEntity> = emptyList(),
    val exams: List<ExamResultEntity> = emptyList(),
    val plan: List<StudyPlanEntity> = emptyList(),
)

data class MergePlan(
    val tasksToWrite: List<TaskEntity>,
    val sessionsToWrite: List<FocusSessionEntity>,
    val subjectsToWrite: List<SubjectEntity>,
    val examsToWrite: List<ExamResultEntity>,
    val planToWrite: List<StudyPlanEntity> = emptyList(),
    val added: Int,
    val updated: Int,
    val unchanged: Int,
)

object BackupCodec {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(file: BackupFile): String = json.encodeToString(BackupFile.serializer(), file)

    /** Parses and validates a backup. Throws [InvalidBackupException] for anything unexpected. */
    fun decode(text: String): BackupFile {
        val file = try {
            json.decodeFromString(BackupFile.serializer(), text)
        } catch (e: Exception) {
            throw InvalidBackupException("Not a valid backup file")
        }
        if (file.format != BackupFile.FORMAT) throw InvalidBackupException("Unknown format: ${file.format}")
        if (file.schemaVersion > BackupFile.SCHEMA_VERSION) {
            throw InvalidBackupException("Backup was made by a newer app version")
        }
        if (file.tasks.any { it.id.isBlank() }) throw InvalidBackupException("Task without id")
        if (file.subjects.any { it.id.isBlank() }) throw InvalidBackupException("Subject without id")
        if (file.exams.any { it.id.isBlank() }) throw InvalidBackupException("Exam without id")
        file.plan.forEach {
            if (it.subjectId.isBlank() || it.dayOfWeek !in 1..7 || it.minutes < 0) throw InvalidBackupException("Invalid plan entry")
        }
        file.sessions.forEach {
            if (it.id.isBlank()) throw InvalidBackupException("Session without id")
            if (it.actualDurationSec < 0 || it.endTime < it.startTime) {
                throw InvalidBackupException("Invalid session ${it.id}")
            }
        }
        return file
    }

    fun create(settings: AppSettings, data: LocalData, now: Long, streak: StreakState? = null) = BackupFile(
        exportedAt = now,
        settings = BackupSettings.from(settings),
        tasks = data.tasks.map {
            BackupTask(
                it.id, it.title, it.done, it.createdAt, it.updatedAt, it.deletedAt, it.subjectId, it.dueDateEpochDay,
                it.repeat, it.lastDoneEpochDay,
            )
        },
        sessions = data.sessions.map {
            BackupSession(
                it.id, it.startTime, it.endTime, it.plannedDurationSec, it.actualDurationSec,
                it.pausedDurationSec, it.completed, it.taskId, it.createdAt, it.updatedAt, it.deletedAt,
                it.subjectId, it.manual,
            )
        },
        subjects = data.subjects.map {
            BackupSubject(it.id, it.name, it.sortOrder, it.createdAt, it.updatedAt, it.deletedAt)
        },
        exams = data.exams.map {
            BackupExam(it.id, it.examType, it.name, it.dateEpochDay, it.sectionsJson, it.createdAt, it.updatedAt, it.deletedAt)
        },
        streak = streak?.let(BackupStreak::from),
        plan = data.plan.map { BackupPlanEntry(it.id, it.subjectId, it.dayOfWeek, it.minutes, it.updatedAt, it.deletedAt) },
    )

    /**
     * Non-destructive merge: a record from the backup is written only if it does not exist yet or is
     * newer (by updatedAt) than the local copy. Nothing local is ever removed. This is the same
     * last-write-wins rule a future server sync would use.
     */
    fun plan(file: BackupFile, local: LocalData, maxTitleLength: Int): MergePlan {
        var added = 0
        var updated = 0
        var unchanged = 0

        fun <I, O> merge(
            incoming: List<I>,
            existing: List<O>,
            id: (I) -> String,
            updatedAt: (I) -> Long,
            localId: (O) -> String,
            localUpdatedAt: (O) -> Long,
            convert: (I) -> O,
        ): List<O> {
            val index = existing.associateBy(localId)
            return incoming.distinctBy(id).mapNotNull { item ->
                val current = index[id(item)]
                when {
                    current == null -> convert(item).also { added++ }
                    updatedAt(item) > localUpdatedAt(current) -> convert(item).also { updated++ }
                    else -> null.also { unchanged++ }
                }
            }
        }

        val tasks = merge(file.tasks, local.tasks, { it.id }, { it.updatedAt }, { it.id }, { it.updatedAt }) { t ->
            TaskEntity(
                t.id, t.title.take(maxTitleLength), t.done, t.createdAt, t.updatedAt, t.deletedAt, t.subjectId, t.dueDateEpochDay,
                TaskRepeat.parse(t.repeat).name, t.lastDoneEpochDay,
            )
        }
        val sessions = merge(file.sessions, local.sessions, { it.id }, { it.updatedAt }, { it.id }, { it.updatedAt }) { s ->
            FocusSessionEntity(
                s.id, s.startTime, s.endTime, s.plannedDurationSec, s.actualDurationSec, s.pausedDurationSec,
                s.completed, s.taskId, s.createdAt, s.updatedAt, s.deletedAt, s.subjectId, s.manual,
            )
        }
        val subjects = merge(file.subjects, local.subjects, { it.id }, { it.updatedAt }, { it.id }, { it.updatedAt }) { s ->
            SubjectEntity(s.id, s.name.take(maxTitleLength), s.sortOrder, s.createdAt, s.updatedAt, s.deletedAt)
        }
        val exams = merge(file.exams, local.exams, { it.id }, { it.updatedAt }, { it.id }, { it.updatedAt }) { e ->
            ExamResultEntity(e.id, e.examType, e.name.take(maxTitleLength), e.dateEpochDay, e.sectionsJson, e.createdAt, e.updatedAt, e.deletedAt)
        }
        val plan = merge(file.plan, local.plan, { StudyPlanEntity.idFor(it.subjectId, it.dayOfWeek) }, { it.updatedAt }, { it.id }, { it.updatedAt }) { p ->
            // The id is derived, never trusted from the file, so one row per subject and day holds.
            StudyPlanEntity(StudyPlanEntity.idFor(p.subjectId, p.dayOfWeek), p.subjectId, p.dayOfWeek, p.minutes.coerceAtMost(12 * 60), p.updatedAt, p.deletedAt)
        }
        return MergePlan(tasks, sessions, subjects, exams, plan, added, updated, unchanged)
    }
}
