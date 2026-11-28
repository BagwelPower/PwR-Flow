package app.pwrflow.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import app.pwrflow.data.db.AppDatabase
import app.pwrflow.data.repo.TaskRepository
import app.pwrflow.data.settings.SettingsStore
import app.pwrflow.data.settings.StreakStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ImportResult(val added: Int, val updated: Int, val unchanged: Int)

class BackupManager(
    private val context: Context,
    private val db: AppDatabase,
    private val settingsStore: SettingsStore,
    private val streakStore: StreakStore? = null,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    suspend fun exportTo(uri: Uri) = withContext(Dispatchers.IO) {
        val file = BackupCodec.create(settingsStore.current(), localData(), clock(), streakStore?.current())
        val stream = context.contentResolver.openOutputStream(uri, "wt") ?: error("Cannot open $uri")
        stream.bufferedWriter(Charsets.UTF_8).use { it.write(BackupCodec.encode(file)) }
    }

    suspend fun importFrom(uri: Uri): ImportResult = withContext(Dispatchers.IO) {
        val stream = context.contentResolver.openInputStream(uri) ?: throw InvalidBackupException("Cannot open file")
        val text = stream.use { input ->
            val bytes = input.readNBytesCompat(MAX_BYTES + 1)
            if (bytes.size > MAX_BYTES) throw InvalidBackupException("File is too large")
            String(bytes, Charsets.UTF_8)
        }
        val file = BackupCodec.decode(text)
        val result = db.withTransaction {
            val plan = BackupCodec.plan(file, localData(), TaskRepository.MAX_TITLE_LENGTH)
            db.taskDao().upsertAll(plan.tasksToWrite)
            db.sessionDao().upsertAll(plan.sessionsToWrite)
            db.subjectDao().upsertAll(plan.subjectsToWrite)
            db.examDao().upsertAll(plan.examsToWrite)
            db.studyPlanDao().upsertAll(plan.planToWrite)
            ImportResult(plan.added, plan.updated, plan.unchanged)
        }
        settingsStore.replace(file.settings.applyTo(settingsStore.current()))
        val incomingStreak = file.streak
        if (streakStore != null && incomingStreak != null) {
            streakStore.save(BackupStreak.merge(streakStore.current(), incomingStreak.toState()))
        }
        result
    }

    private suspend fun localData() = LocalData(
        tasks = db.taskDao().getAllIncludingDeleted(),
        sessions = db.sessionDao().getAllIncludingDeleted(),
        subjects = db.subjectDao().getAllIncludingDeleted(),
        exams = db.examDao().getAllIncludingDeleted(),
        plan = db.studyPlanDao().getAllIncludingDeleted(),
    )

    fun suggestedFileName(): String =
        "pwrflow-backup-" + java.time.LocalDate.now() + ".json"

    private fun java.io.InputStream.readNBytesCompat(limit: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (total < limit) {
            val read = read(buffer, 0, minOf(buffer.size, limit - total))
            if (read < 0) break
            out.write(buffer, 0, read)
            total += read
        }
        return out.toByteArray()
    }

    private companion object {
        const val MAX_BYTES = 20 * 1024 * 1024
    }
}
