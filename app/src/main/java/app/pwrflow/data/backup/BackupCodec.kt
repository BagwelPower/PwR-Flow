package app.pwrflow.data.backup

import app.pwrflow.data.db.FocusSessionEntity
import app.pwrflow.data.db.TaskEntity
import app.pwrflow.data.settings.AppSettings
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Backup file format. Kept separate from the Room entities so the database schema can evolve
 * without breaking old backup files.
 */
@Serializable
data class BackupFile(
    val format: String = FORMAT,
    val schemaVersion: Int = SCHEMA_VERSION,
    val exportedAt: Long,
    val settings: BackupSettings,
    val tasks: List<BackupTask>,
    val sessions: List<BackupSession>,
) {
    companion object {
        const val FORMAT = "pwrflow-backup"
        const val SCHEMA_VERSION = 1
    }
}

@Serializable
data class BackupSettings(
    val pomodoroMinutes: Int,
    val breakMinutes: Int,
    val selectedThemeColor: String,
    /** Added in 1.0; older backups default to off. */
    val hardMode: Boolean = false,
)

@Serializable
data class BackupTask(
    val id: String,
    val title: String,
    val done: Boolean,
    val createdAt: Long,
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
)

class InvalidBackupException(message: String) : Exception(message)

data class MergePlan(
    val tasksToWrite: List<TaskEntity>,
    val sessionsToWrite: List<FocusSessionEntity>,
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
        file.tasks.forEach {
            if (it.id.isBlank()) throw InvalidBackupException("Task without id")
        }
        file.sessions.forEach {
            if (it.id.isBlank()) throw InvalidBackupException("Session without id")
            if (it.actualDurationSec < 0 || it.endTime < it.startTime) {
                throw InvalidBackupException("Invalid session ${it.id}")
            }
        }
        return file
    }

    fun create(
        settings: AppSettings,
        tasks: List<TaskEntity>,
        sessions: List<FocusSessionEntity>,
        now: Long,
    ) = BackupFile(
        exportedAt = now,
        settings = BackupSettings(
            settings.pomodoroMinutes, settings.breakMinutes, settings.selectedThemeColor, settings.hardMode,
        ),
        tasks = tasks.map { BackupTask(it.id, it.title, it.done, it.createdAt, it.updatedAt, it.deletedAt) },
        sessions = sessions.map {
            BackupSession(
                it.id, it.startTime, it.endTime, it.plannedDurationSec, it.actualDurationSec,
                it.pausedDurationSec, it.completed, it.taskId, it.createdAt, it.updatedAt, it.deletedAt,
            )
        },
    )

    /**
     * Non-destructive merge: a record from the backup is written only if it does not exist yet or is
     * newer (by updatedAt) than the local copy. Nothing local is ever removed. This is the same
     * last-write-wins rule a future server sync would use.
     */
    fun plan(
        file: BackupFile,
        localTasks: List<TaskEntity>,
        localSessions: List<FocusSessionEntity>,
        maxTitleLength: Int,
    ): MergePlan {
        val taskIndex = localTasks.associateBy { it.id }
        val sessionIndex = localSessions.associateBy { it.id }
        var added = 0
        var updated = 0
        var unchanged = 0

        fun <T> decide(existingUpdatedAt: Long?, incomingUpdatedAt: Long, value: () -> T): T? = when {
            existingUpdatedAt == null -> value().also { added++ }
            incomingUpdatedAt > existingUpdatedAt -> value().also { updated++ }
            else -> null.also { unchanged++ }
        }

        val tasks = file.tasks.distinctBy { it.id }.mapNotNull { t ->
            decide(taskIndex[t.id]?.updatedAt, t.updatedAt) {
                TaskEntity(t.id, t.title.take(maxTitleLength), t.done, t.createdAt, t.updatedAt, t.deletedAt)
            }
        }
        val sessions = file.sessions.distinctBy { it.id }.mapNotNull { s ->
            decide(sessionIndex[s.id]?.updatedAt, s.updatedAt) {
                FocusSessionEntity(
                    s.id, s.startTime, s.endTime, s.plannedDurationSec, s.actualDurationSec,
                    s.pausedDurationSec, s.completed, s.taskId, s.createdAt, s.updatedAt, s.deletedAt,
                )
            }
        }
        return MergePlan(tasks, sessions, added, updated, unchanged)
    }
}
