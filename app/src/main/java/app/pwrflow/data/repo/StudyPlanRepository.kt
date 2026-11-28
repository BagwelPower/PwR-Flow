package app.pwrflow.data.repo

import app.pwrflow.data.db.StudyPlanDao
import app.pwrflow.data.db.StudyPlanEntity
import kotlinx.coroutines.flow.Flow

/** The weekly study plan: minutes per subject and day of week. */
class StudyPlanRepository(
    private val dao: StudyPlanDao,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    fun observePlan(): Flow<List<StudyPlanEntity>> = dao.observeActive()

    /** Sets the planned minutes; 0 removes the entry. */
    suspend fun set(subjectId: String, dayOfWeek: Int, minutes: Int) {
        require(dayOfWeek in 1..7)
        val clamped = minutes.coerceIn(0, MAX_MINUTES)
        val now = clock()
        dao.upsert(
            StudyPlanEntity(
                id = StudyPlanEntity.idFor(subjectId, dayOfWeek),
                subjectId = subjectId,
                dayOfWeek = dayOfWeek,
                minutes = clamped,
                updatedAt = now,
                deletedAt = if (clamped == 0) now else null,
            ),
        )
    }

    /** Copies one day's plan to other days, replacing what they had. */
    suspend fun copyDay(from: List<StudyPlanEntity>, fromDay: Int, toDays: Collection<Int>) {
        val source = from.filter { it.dayOfWeek == fromDay && it.minutes > 0 }.associate { it.subjectId to it.minutes }
        val now = clock()
        val writes = toDays.filter { it != fromDay }.flatMap { day ->
            val existing = from.filter { it.dayOfWeek == day }.map { it.subjectId }
            (existing + source.keys).distinct().map { subject ->
                val minutes = source[subject] ?: 0
                StudyPlanEntity(StudyPlanEntity.idFor(subject, day), subject, day, minutes, now, if (minutes == 0) now else null)
            }
        }
        dao.upsertAll(writes)
    }

    companion object {
        const val MAX_MINUTES = 12 * 60
    }
}
