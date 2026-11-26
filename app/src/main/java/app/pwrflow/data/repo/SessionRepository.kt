package app.pwrflow.data.repo

import app.pwrflow.data.db.FocusSessionEntity
import app.pwrflow.data.db.SessionDao
import kotlinx.coroutines.flow.Flow

class SessionRepository(private val dao: SessionDao) {
    fun observeSessions(): Flow<List<FocusSessionEntity>> = dao.observeAll()

    suspend fun save(session: FocusSessionEntity) = dao.upsert(session)
}
