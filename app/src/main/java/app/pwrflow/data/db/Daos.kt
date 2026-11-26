package app.pwrflow.data.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {
    @Upsert
    suspend fun upsert(session: FocusSessionEntity)

    @Upsert
    suspend fun upsertAll(sessions: List<FocusSessionEntity>)

    @Query("SELECT * FROM focus_sessions WHERE deletedAt IS NULL ORDER BY startTime")
    fun observeAll(): Flow<List<FocusSessionEntity>>

    /** Includes tombstones; used by backup. */
    @Query("SELECT * FROM focus_sessions")
    suspend fun getAllIncludingDeleted(): List<FocusSessionEntity>

    @Query("UPDATE focus_sessions SET deletedAt = :now, updatedAt = :now WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)

    @Query("UPDATE focus_sessions SET deletedAt = NULL, updatedAt = :now WHERE id = :id")
    suspend fun restore(id: String, now: Long)
}

@Dao
interface SubjectDao {
    @Upsert
    suspend fun upsert(subject: SubjectEntity)

    @Upsert
    suspend fun upsertAll(subjects: List<SubjectEntity>)

    @Query("SELECT * FROM subjects WHERE deletedAt IS NULL ORDER BY sortOrder, name")
    fun observeActive(): Flow<List<SubjectEntity>>

    /** Includes deleted subjects so old sessions can still show their subject name. */
    @Query("SELECT * FROM subjects")
    fun observeAllIncludingDeleted(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects")
    suspend fun getAllIncludingDeleted(): List<SubjectEntity>

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM subjects")
    suspend fun maxSortOrder(): Int

    @Query("UPDATE subjects SET name = :name, updatedAt = :now WHERE id = :id")
    suspend fun rename(id: String, name: String, now: Long)

    @Query("UPDATE subjects SET deletedAt = :now, updatedAt = :now WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)
}

@Dao
interface ExamDao {
    @Upsert
    suspend fun upsert(exam: ExamResultEntity)

    @Upsert
    suspend fun upsertAll(exams: List<ExamResultEntity>)

    @Query("SELECT * FROM exam_results WHERE deletedAt IS NULL ORDER BY dateEpochDay DESC, createdAt DESC")
    fun observeActive(): Flow<List<ExamResultEntity>>

    @Query("SELECT * FROM exam_results")
    suspend fun getAllIncludingDeleted(): List<ExamResultEntity>

    @Query("UPDATE exam_results SET deletedAt = :now, updatedAt = :now WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)

    @Query("UPDATE exam_results SET deletedAt = NULL, updatedAt = :now WHERE id = :id")
    suspend fun restore(id: String, now: Long)
}

@Dao
interface TaskDao {
    @Upsert
    suspend fun upsert(task: TaskEntity)

    @Upsert
    suspend fun upsertAll(tasks: List<TaskEntity>)

    @Query("SELECT * FROM tasks WHERE deletedAt IS NULL ORDER BY done ASC, createdAt DESC")
    fun observeActive(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getById(id: String): TaskEntity?

    @Query("UPDATE tasks SET deletedAt = :now, updatedAt = :now WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)

    @Query("UPDATE tasks SET deletedAt = NULL, updatedAt = :now WHERE id = :id")
    suspend fun restore(id: String, now: Long)

    @Query("UPDATE tasks SET done = :done, updatedAt = :now WHERE id = :id")
    suspend fun setDone(id: String, done: Boolean, now: Long)

    /** Includes tombstones; used by backup. */
    @Query("SELECT * FROM tasks")
    suspend fun getAllIncludingDeleted(): List<TaskEntity>
}
