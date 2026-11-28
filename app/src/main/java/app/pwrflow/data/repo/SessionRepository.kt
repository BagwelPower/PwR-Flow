package app.pwrflow.data.repo

import app.pwrflow.data.db.FocusSessionEntity
import app.pwrflow.data.db.SessionDao
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

class SessionRepository(
    private val dao: SessionDao,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    fun observeSessions(): Flow<List<FocusSessionEntity>> = dao.observeAll()

    suspend fun save(session: FocusSessionEntity) = dao.upsert(session)

    /** Soft delete so a future sync can propagate the deletion; can be undone. */
    suspend fun delete(id: String) = dao.softDelete(id, clock())

    suspend fun undoDelete(id: String) = dao.restore(id, clock())

    /** Any session can be moved to another subject. */
    suspend fun setSubject(id: String, subjectId: String?) {
        val s = dao.getById(id) ?: return
        dao.upsert(s.copy(subjectId = subjectId, updatedAt = clock()))
    }

    /**
     * Only manual entries can change time and duration; timed sessions keep what the timer measured.
     * Returns false for invalid input or a timed session.
     */
    suspend fun editManual(
        id: String,
        date: LocalDate,
        startMinuteOfDay: Int,
        durationMinutes: Int,
        subjectId: String?,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Boolean {
        val s = dao.getById(id)?.takeIf { it.manual } ?: return false
        val (start, end) = validateManual(date, startMinuteOfDay, durationMinutes, zone, clock()) ?: return false
        dao.upsert(
            s.copy(
                startTime = start, endTime = end,
                plannedDurationSec = durationMinutes * 60L, actualDurationSec = durationMinutes * 60L,
                subjectId = subjectId, updatedAt = clock(),
            ),
        )
        return true
    }

    /**
     * Records study time done away from the app (e.g. at school). Counts in all statistics, marked
     * as manual. Returns false when the entry is invalid (bad duration or ending in the future).
     */
    suspend fun addManual(
        date: LocalDate,
        startMinuteOfDay: Int,
        durationMinutes: Int,
        subjectId: String?,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Boolean {
        val entry = validateManual(date, startMinuteOfDay, durationMinutes, zone, clock()) ?: return false
        val now = clock()
        dao.upsert(
            FocusSessionEntity(
                id = UUID.randomUUID().toString(),
                startTime = entry.first,
                endTime = entry.second,
                plannedDurationSec = durationMinutes * 60L,
                actualDurationSec = durationMinutes * 60L,
                pausedDurationSec = 0,
                completed = true,
                taskId = null,
                createdAt = now,
                updatedAt = now,
                subjectId = subjectId,
                manual = true,
            ),
        )
        return true
    }

    companion object {
        val MANUAL_DURATION_RANGE = 1..12 * 60

        /** Start/end epoch millis for a manual entry, or null if it is not allowed. */
        fun validateManual(
            date: LocalDate,
            startMinuteOfDay: Int,
            durationMinutes: Int,
            zone: ZoneId,
            now: Long,
        ): Pair<Long, Long>? {
            if (durationMinutes !in MANUAL_DURATION_RANGE || startMinuteOfDay !in 0 until 24 * 60) return null
            val start = date.atStartOfDay(zone).plusMinutes(startMinuteOfDay.toLong()).toInstant().toEpochMilli()
            val end = start + durationMinutes * 60_000L
            return (start to end).takeIf { end <= now }
        }
    }
}
