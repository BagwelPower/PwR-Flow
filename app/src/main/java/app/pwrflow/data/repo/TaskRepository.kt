package app.pwrflow.data.repo

import app.pwrflow.data.db.TaskDao
import app.pwrflow.data.db.TaskEntity
import app.pwrflow.domain.goal.TaskRepeat
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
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

    /** A recurring task has no due date; it comes back every day or week instead. */
    suspend fun edit(id: String, title: String, subjectId: String?, dueDateEpochDay: Long?, repeat: TaskRepeat = TaskRepeat.NONE) {
        val trimmed = title.trim().take(MAX_TITLE_LENGTH)
        if (trimmed.isEmpty()) return
        dao.edit(id, trimmed, subjectId, dueDateEpochDay.takeIf { repeat == TaskRepeat.NONE }, repeat.name, clock())
    }

    /** For recurring tasks this checks off (or un-checks) the current day or week only. */
    suspend fun setDone(id: String, done: Boolean, today: LocalDate = LocalDate.now()) {
        val task = dao.getById(id) ?: return
        if (TaskRepeat.parse(task.repeat) == TaskRepeat.NONE) {
            dao.setDone(id, done, clock())
        } else {
            dao.setLastDone(id, if (done) today.toEpochDay() else null, clock())
        }
    }

    /** Soft delete so a future sync can propagate the deletion. */
    suspend fun delete(id: String) = dao.softDelete(id, clock())

    suspend fun undoDelete(id: String) = dao.restore(id, clock())

    companion object {
        const val MAX_TITLE_LENGTH = 200
    }
}
