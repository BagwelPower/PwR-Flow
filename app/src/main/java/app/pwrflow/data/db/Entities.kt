package app.fokuskutusu.data.db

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
    indices = [Index("startTime"), Index("taskId")],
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
)

@Entity(tableName = "tasks", indices = [Index("createdAt")])
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val done: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
)
