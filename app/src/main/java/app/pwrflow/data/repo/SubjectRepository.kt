package app.pwrflow.data.repo

import app.pwrflow.data.db.SubjectDao
import app.pwrflow.data.db.DefaultSubjects
import app.pwrflow.data.db.SubjectEntity
import app.pwrflow.domain.profile.StudyLevel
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

    /**
     * Switches the built-in subjects to [level]: built-in subjects of other levels are hidden (soft
     * deleted, so past sessions stay labelled), the level's ones are added or restored, keeping any
     * name the user gave them. Subjects the user created are never touched; they move after the
     * built-in ones.
     */
    suspend fun applyLevel(level: StudyLevel) {
        val now = clock()
        val existing = dao.getAllIncludingDeleted().associateBy { it.id }
        val wanted = DefaultSubjects.forLevel(level, now)
        val wantedIds = wanted.map { it.id }.toSet()
        existing.values
            .filter { it.id in DefaultSubjects.allIds && it.id !in wantedIds && it.deletedAt == null }
            .forEach { dao.softDelete(it.id, now) }
        val updated = wanted.map { w ->
            existing[w.id]?.copy(sortOrder = w.sortOrder, deletedAt = null, updatedAt = now) ?: w
        }
        val custom = existing.values
            .filter { it.id !in DefaultSubjects.allIds && it.deletedAt == null }
            .sortedBy { it.sortOrder }
            .mapIndexed { i, c -> c.copy(sortOrder = wanted.size + i, updatedAt = now) }
        dao.upsertAll(updated + custom)
    }

    /** Soft delete: past sessions keep their subject for statistics. */
    suspend fun delete(id: String) = dao.softDelete(id, clock())

    companion object {
        const val MAX_NAME_LENGTH = 40
    }
}
