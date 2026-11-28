package app.pwrflow.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One focus (Pomodoro) session. Breaks are not persisted.
 *
 * IDs are random UUID strings and every row carries [updatedAt] / [deletedAt] so the data can be
 * synced with a server in the future (last-write-wins + tombstones) without a schema rewrite.
 * All timestamps are epoch milliseconds (UTC); day boundaries are resolved in the device time zone
 * when statistics are computed.
 */
@Entity(
    tableName = "focus_sessions",
    indices = [Index("startTime"), Index("taskId"), Index("subjectId")],
)
data class FocusSessionEntity(
    @PrimaryKey val id: String,
    val startTime: Long,
    val endTime: Long,
    val plannedDurationSec: Long,
    /** Focused time actually spent, excluding pauses. */
    val actualDurationSec: Long,
    val pausedDurationSec: Long,
    val completed: Boolean,
    val taskId: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    /** Subject (ders) this session was spent on, if any. Added in schema 2. */
    @ColumnInfo(defaultValue = "NULL") val subjectId: String? = null,
    /** True for sessions entered by hand afterwards instead of timed in the app. Added in schema 2. */
    @ColumnInfo(defaultValue = "0") val manual: Boolean = false,
)

@Entity(tableName = "tasks", indices = [Index("createdAt")])
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val done: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    /** Subject this task belongs to. Added in schema 3. */
    @ColumnInfo(defaultValue = "NULL") val subjectId: String? = null,
    /** Optional due date (local epoch day). Added in schema 3. */
    @ColumnInfo(defaultValue = "NULL") val dueDateEpochDay: Long? = null,
    /** [app.pwrflow.domain.goal.TaskRepeat] name; recurring tasks use [lastDoneEpochDay] instead of [done]. Schema 4. */
    @ColumnInfo(defaultValue = "NONE") val repeat: String = "NONE",
    /** Day a recurring task was last checked off (local epoch day). Schema 4. */
    @ColumnInfo(defaultValue = "NULL") val lastDoneEpochDay: Long? = null,
)

/**
 * Weekly study plan: minutes planned for a subject on a day of the week (1 = Monday ... 7 = Sunday).
 * The id is "subjectId@day", so there is at most one row per subject and day. Added in schema 4.
 */
@Entity(tableName = "study_plan", indices = [Index("subjectId")])
data class StudyPlanEntity(
    @PrimaryKey val id: String,
    val subjectId: String,
    val dayOfWeek: Int,
    val minutes: Int,
    val updatedAt: Long,
    val deletedAt: Long? = null,
) {
    companion object {
        fun idFor(subjectId: String, dayOfWeek: Int) = "$subjectId@$dayOfWeek"
    }
}

/** A study subject (ders), e.g. "Matematik". Users can add, rename and remove subjects. */
@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val sortOrder: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
)

/**
 * A practice exam (deneme) result. Per-section correct/wrong counts are stored as JSON in
 * [sectionsJson] (see [app.pwrflow.domain.exam.ExamSections]) so a result is always written atomically.
 */
@Entity(tableName = "exam_results", indices = [Index("dateEpochDay")])
data class ExamResultEntity(
    @PrimaryKey val id: String,
    /** TYT, AYT, YDT or OTHER. */
    val examType: String,
    val name: String,
    val dateEpochDay: Long,
    val sectionsJson: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
)
