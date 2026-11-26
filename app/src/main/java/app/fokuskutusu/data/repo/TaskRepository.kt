package app.fokuskutusu.data.repo

import app.fokuskutusu.data.db.TaskDao
import app.fokuskutusu.data.db.TaskEntity
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class TaskRepository(
    private val dao: TaskDao,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    fun observeTasks(): Flow<List<TaskEntity>> = dao.observeActive()

    suspend fun add(title: String) {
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
            ),
        )
    }

    suspend fun setDone(id: String, done: Boolean) = dao.setDone(id, done, clock())

    /** Soft delete so a future sync can propagate the deletion. */
    suspend fun delete(id: String) = dao.softDelete(id, clock())

    suspend fun undoDelete(id: String) = dao.restore(id, clock())

    companion object {
        const val MAX_TITLE_LENGTH = 200
    }
}
