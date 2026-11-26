package app.pwrflow.data.repo

import app.pwrflow.data.db.SubjectDao
import app.pwrflow.data.db.SubjectEntity
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class SubjectRepository(
    private val dao: SubjectDao,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    fun observeSubjects(): Flow<List<SubjectEntity>> = dao.observeActive()

    /** Includes deleted subjects so history and stats can still name them. */
    fun observeAllSubjects(): Flow<List<SubjectEntity>> = dao.observeAllIncludingDeleted()

    suspend fun add(name: String) {
        val trimmed = name.trim().take(MAX_NAME_LENGTH)
        if (trimmed.isEmpty()) return
        val now = clock()
        dao.upsert(SubjectEntity(UUID.randomUUID().toString(), trimmed, dao.maxSortOrder() + 1, now, now))
    }

    suspend fun rename(id: String, name: String) {
        val trimmed = name.trim().take(MAX_NAME_LENGTH)
        if (trimmed.isNotEmpty()) dao.rename(id, trimmed, clock())
    }

    /** Soft delete: past sessions keep their subject for statistics. */
    suspend fun delete(id: String) = dao.softDelete(id, clock())

    companion object {
        const val MAX_NAME_LENGTH = 40
    }
}
