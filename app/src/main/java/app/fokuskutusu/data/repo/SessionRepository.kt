package app.fokuskutusu.data.repo

import app.fokuskutusu.data.db.FocusSessionEntity
import app.fokuskutusu.data.db.SessionDao
import kotlinx.coroutines.flow.Flow

class SessionRepository(private val dao: SessionDao) {
    fun observeSessions(): Flow<List<FocusSessionEntity>> = dao.observeAll()

    suspend fun save(session: FocusSessionEntity) = dao.upsert(session)
}
