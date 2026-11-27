package app.pwrflow.data.repo

import app.pwrflow.data.db.ExamDao
import app.pwrflow.data.db.ExamResultEntity
import app.pwrflow.domain.exam.ExamSections
import app.pwrflow.domain.exam.ExamType
import app.pwrflow.domain.exam.SectionResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID

data class ExamResult(
    val id: String,
    val type: ExamType,
    val name: String,
    val date: LocalDate,
    val sections: List<SectionResult>,
    val createdAt: Long,
) {
    val totalNet: Double get() = ExamSections.totalNet(type, sections)
}

class ExamRepository(
    private val dao: ExamDao,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    fun observeExams(): Flow<List<ExamResult>> = dao.observeActive().map { list ->
        list.map { e ->
            ExamResult(e.id, ExamType.parse(e.examType), e.name, LocalDate.ofEpochDay(e.dateEpochDay), ExamSections.decode(e.sectionsJson), e.createdAt)
        }
    }

    /** Creates a result, or updates it when [id] is given. Returns false for invalid input. */
    suspend fun save(id: String?, type: ExamType, name: String, date: LocalDate, sections: List<SectionResult>, createdAt: Long? = null): Boolean {
        if (sections.isEmpty() || ExamSections.firstInvalid(type, sections) != null) return false
        val now = clock()
        dao.upsert(
            ExamResultEntity(
                id = id ?: UUID.randomUUID().toString(),
                examType = type.name,
                name = name.trim().take(MAX_NAME_LENGTH).ifBlank { type.name },
                dateEpochDay = date.toEpochDay(),
                sectionsJson = ExamSections.encode(sections),
                createdAt = createdAt ?: now,
                updatedAt = now,
            ),
        )
        return true
    }

    suspend fun delete(id: String) = dao.softDelete(id, clock())

    suspend fun undoDelete(id: String) = dao.restore(id, clock())

    companion object {
        const val MAX_NAME_LENGTH = 60
    }
}
