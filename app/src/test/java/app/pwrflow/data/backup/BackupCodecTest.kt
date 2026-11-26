package app.pwrflow.data.backup

import app.pwrflow.data.db.FocusSessionEntity
import app.pwrflow.data.db.TaskEntity
import app.pwrflow.data.settings.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {
    private val task = TaskEntity("t1", "Demo görev", false, 10, 10)
    private val session = FocusSessionEntity("s1", 1_000, 1_501_000, 1500, 1500, 0, true, "t1", 1_501_000, 1_501_000)
    private val deletedTask = TaskEntity("t2", "Silinmiş demo", true, 5, 20, deletedAt = 20)

    @Test
    fun roundTrip() {
        val file = BackupCodec.create(AppSettings(pomodoroMinutes = 50), listOf(task, deletedTask), listOf(session), now = 99)
        val decoded = BackupCodec.decode(BackupCodec.encode(file))
        assertEquals(file, decoded)
        assertEquals(50, decoded.settings.pomodoroMinutes)
        assertEquals(20L, decoded.tasks[1].deletedAt)
    }

    @Test
    fun mergeAddsMissingAndKeepsNewerLocalCopies() {
        val file = BackupCodec.create(AppSettings(), listOf(task.copy(title = "Old title", updatedAt = 5), deletedTask), listOf(session), 0)
        val plan = BackupCodec.plan(file, localTasks = listOf(task), localSessions = emptyList(), maxTitleLength = 200)
        assertEquals(listOf("t2"), plan.tasksToWrite.map { it.id })
        assertEquals(listOf("s1"), plan.sessionsToWrite.map { it.id })
        assertEquals(2, plan.added)
        assertEquals(0, plan.updated)
        assertEquals(1, plan.unchanged)
    }

    @Test
    fun mergeOverwritesOlderLocalCopies() {
        val file = BackupCodec.create(AppSettings(), listOf(task.copy(done = true, updatedAt = 50)), emptyList(), 0)
        val plan = BackupCodec.plan(file, listOf(task), emptyList(), 200)
        assertTrue(plan.tasksToWrite.single().done)
        assertEquals(1, plan.updated)
    }

    @Test
    fun importingTheSameBackupTwiceChangesNothing() {
        val file = BackupCodec.create(AppSettings(), listOf(task), listOf(session), 0)
        val plan = BackupCodec.plan(file, listOf(task), listOf(session), 200)
        assertTrue(plan.tasksToWrite.isEmpty() && plan.sessionsToWrite.isEmpty())
        assertEquals(2, plan.unchanged)
    }

    @Test
    fun hardModeRoundTripsAndOldBackupsDefaultToOff() {
        val on = BackupCodec.create(AppSettings(hardMode = true), emptyList(), emptyList(), 0)
        assertTrue(BackupCodec.decode(BackupCodec.encode(on)).settings.hardMode)
        val oldFormat = """{"format":"pwrflow-backup","schemaVersion":1,"exportedAt":0,""" +
            """"settings":{"pomodoroMinutes":25,"breakMinutes":5,"selectedThemeColor":"flow"},"tasks":[],"sessions":[]}"""
        assertEquals(false, BackupCodec.decode(oldFormat).settings.hardMode)
    }

    @Test(expected = InvalidBackupException::class)
    fun rejectsGarbage() {
        BackupCodec.decode("{ not json")
    }

    @Test(expected = InvalidBackupException::class)
    fun rejectsOtherJson() {
        BackupCodec.decode("""{"format":"something-else","exportedAt":0,"settings":{"pomodoroMinutes":25,"breakMinutes":5,"selectedThemeColor":"ocean"},"tasks":[],"sessions":[]}""")
    }

    @Test(expected = InvalidBackupException::class)
    fun rejectsNewerSchema() {
        val text = BackupCodec.encode(BackupCodec.create(AppSettings(), emptyList(), emptyList(), 0))
            .replace("\"schemaVersion\": 1", "\"schemaVersion\": 99")
        BackupCodec.decode(text)
    }

    @Test(expected = InvalidBackupException::class)
    fun rejectsNegativeDurations() {
        val bad = session.copy(actualDurationSec = -1)
        BackupCodec.decode(BackupCodec.encode(BackupCodec.create(AppSettings(), emptyList(), listOf(bad), 0)))
    }
}
