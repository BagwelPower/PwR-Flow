package app.pwrflow.data.repo

import app.pwrflow.data.db.TaskDao
import app.pwrflow.data.db.TaskEntity
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class TaskRepository(
    private val dao: TaskDao,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    fun observeTasks(): Flow<List<TaskEntity>> = dao.observeActive()

    suspend fun add(title: String, subjectId: String? = null, dueDateEpochDay: Long? = null) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        val now = clock()
        dao.upsert(
            TaskEntity(
                id = UUID.randomUUID().toString(),
                title = trimmed.take(MAX_TITLE_LENGTH),
                done = false,
                createdAt = now,
                updatedAt = now,
                subjectId = subjectId,
                dueDateEpochDay = dueDateEpochDay,
            ),
        )
    }

    suspend fun edit(id: String, title: String, subjectId: String?, dueDateEpochDay: Long?) {
        val trimmed = title.trim().take(MAX_TITLE_LENGTH)
        if (trimmed.isEmpty()) return
        dao.edit(id, trimmed, subjectId, dueDateEpochDay, clock())
    }

    suspend fun setDone(id: String, done: Boolean) = dao.setDone(id, done, clock())

    /** Soft delete so a future sync can propagate the deletion. */
    suspend fun delete(id: String) = dao.softDelete(id, clock())

    suspend fun undoDelete(id: String) = dao.restore(id, clock())

    companion object {
        const val MAX_TITLE_LENGTH = 200
    }
}
