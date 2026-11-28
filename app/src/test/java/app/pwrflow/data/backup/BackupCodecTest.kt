package app.pwrflow.data.backup

import app.pwrflow.data.db.ExamResultEntity
import app.pwrflow.data.db.FocusSessionEntity
import app.pwrflow.data.db.SubjectEntity
import app.pwrflow.data.db.TaskEntity
import app.pwrflow.data.settings.AppSettings
import app.pwrflow.domain.sound.FocusSound
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {
    private val task = TaskEntity("t1", "Demo görev", false, 10, 10)
    private val session = FocusSessionEntity("s1", 1_000, 1_501_000, 1500, 1500, 0, true, "t1", 1_501_000, 1_501_000)
    private val deletedTask = TaskEntity("t2", "Silinmiş demo", true, 5, 20, deletedAt = 20)

    @Test
    fun roundTrip() {
        val file = BackupCodec.create(AppSettings(pomodoroMinutes = 50), LocalData(listOf(task, deletedTask), listOf(session)), 99)
        val decoded = BackupCodec.decode(BackupCodec.encode(file))
        assertEquals(file, decoded)
        assertEquals(50, decoded.settings.pomodoroMinutes)
        assertEquals(20L, decoded.tasks[1].deletedAt)
    }

    @Test
    fun mergeAddsMissingAndKeepsNewerLocalCopies() {
        val file = BackupCodec.create(AppSettings(), LocalData(listOf(task.copy(title = "Old title", updatedAt = 5), deletedTask), listOf(session)), 0)
        val plan = BackupCodec.plan(file, LocalData(tasks = listOf(task)), 200)
        assertEquals(listOf("t2"), plan.tasksToWrite.map { it.id })
        assertEquals(listOf("s1"), plan.sessionsToWrite.map { it.id })
        assertEquals(2, plan.added)
        assertEquals(0, plan.updated)
        assertEquals(1, plan.unchanged)
    }

    @Test
    fun mergeOverwritesOlderLocalCopies() {
        val file = BackupCodec.create(AppSettings(), LocalData(listOf(task.copy(done = true, updatedAt = 50))), 0)
        val plan = BackupCodec.plan(file, LocalData(tasks = listOf(task)), 200)
        assertTrue(plan.tasksToWrite.single().done)
        assertEquals(1, plan.updated)
    }

    @Test
    fun importingTheSameBackupTwiceChangesNothing() {
        val file = BackupCodec.create(AppSettings(), LocalData(listOf(task), listOf(session)), 0)
        val plan = BackupCodec.plan(file, LocalData(listOf(task), listOf(session)), 200)
        assertTrue(plan.tasksToWrite.isEmpty() && plan.sessionsToWrite.isEmpty())
        assertEquals(2, plan.unchanged)
    }

    @Test
    fun hardModeRoundTripsAndOldBackupsDefaultToOff() {
        val on = BackupCodec.create(AppSettings(hardMode = true), LocalData(emptyList(), emptyList()), 0)
        assertTrue(BackupCodec.decode(BackupCodec.encode(on)).settings.hardMode)
        val oldFormat = """{"format":"pwrflow-backup","schemaVersion":1,"exportedAt":0,""" +
            """"settings":{"pomodoroMinutes":25,"breakMinutes":5,"selectedThemeColor":"flow"},"tasks":[],"sessions":[]}"""
        assertEquals(false, BackupCodec.decode(oldFormat).settings.hardMode)
    }

    @Test
    fun schema1BackupStillImports() {
        val v1 = """{"format":"pwrflow-backup","schemaVersion":1,"exportedAt":0,""" +
            """"settings":{"pomodoroMinutes":30,"breakMinutes":5,"selectedThemeColor":"ocean"},"tasks":[],""" +
            """"sessions":[{"id":"s1","startTime":0,"endTime":1500000,"plannedDurationSec":1500,""" +
            """"actualDurationSec":1500,"completed":true,"createdAt":1,"updatedAt":1}]}"""
        val file = BackupCodec.decode(v1)
        val plan = BackupCodec.plan(file, LocalData(), 200)
        val s = plan.sessionsToWrite.single()
        assertEquals(null, s.subjectId)
        assertEquals(false, s.manual)
        val settings = file.settings.applyTo(AppSettings())
        assertEquals(30, settings.pomodoroMinutes)
        assertEquals(0, settings.dailyGoalMinutes)
        assertTrue(settings.longBreakEnabled)
    }

    @Test
    fun schema2RoundTripsSubjectsExamsAndSettings() {
        val subject = SubjectEntity("sub1", "Matematik", 0, 1, 1)
        val exam = ExamResultEntity("e1", "TYT", "Demo deneme", 20_000, "[]", 1, 1)
        val settings = AppSettings(dailyGoalMinutes = 240, examDateEpochDay = 20_600, reminderEnabled = true, cardShowSubjects = false)
        val file = BackupCodec.create(
            settings,
            LocalData(sessions = listOf(session.copy(subjectId = "sub1", manual = true)), subjects = listOf(subject), exams = listOf(exam)),
            0,
        )
        val decoded = BackupCodec.decode(BackupCodec.encode(file))
        val plan = BackupCodec.plan(decoded, LocalData(), 200)
        assertEquals(listOf(subject), plan.subjectsToWrite)
        assertEquals(listOf(exam), plan.examsToWrite)
        assertEquals("sub1", plan.sessionsToWrite.single().subjectId)
        assertTrue(plan.sessionsToWrite.single().manual)
        assertEquals(settings, decoded.settings.applyTo(AppSettings()))
    }

    @Test
    fun streakRoundTripsAndMergesWithoutLoss() {
        val state = app.pwrflow.domain.gamification.StreakState(1, setOf(java.time.LocalDate.of(2026, 11, 8)), java.time.LocalDate.of(2026, 11, 26))
        val decoded = BackupCodec.decode(BackupCodec.encode(BackupCodec.create(AppSettings(), LocalData(), 0, state)))
        assertEquals(state, decoded.streak!!.toState())
        val local = app.pwrflow.domain.gamification.StreakState(2, setOf(java.time.LocalDate.of(2026, 10, 1)), java.time.LocalDate.of(2026, 11, 20))
        val merged = BackupStreak.merge(local, state)
        assertEquals(2, merged.freezes)
        assertEquals(2, merged.frozenDays.size)
        assertEquals(java.time.LocalDate.of(2026, 11, 26), merged.reconciledThrough)
        // Files from before 1.5 have no streak section.
        assertEquals(null, BackupCodec.decode(BackupCodec.encode(BackupCodec.create(AppSettings(), LocalData(), 0))).streak)
    }

    @Test
    fun taskSubjectAndDueDateRoundTrip() {
        val t = task.copy(subjectId = "sub1", dueDateEpochDay = 20_800)
        val decoded = BackupCodec.decode(BackupCodec.encode(BackupCodec.create(AppSettings(), LocalData(tasks = listOf(t)), 0)))
        assertEquals(t, BackupCodec.plan(decoded, LocalData(), 200).tasksToWrite.single())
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
        val text = BackupCodec.encode(BackupCodec.create(AppSettings(), LocalData(emptyList(), emptyList()), 0))
            .replace("\"schemaVersion\": ${BackupFile.SCHEMA_VERSION}", "\"schemaVersion\": 99")
        BackupCodec.decode(text)
    }

    @Test(expected = InvalidBackupException::class)
    fun rejectsNegativeDurations() {
        val bad = session.copy(actualDurationSec = -1)
        BackupCodec.decode(BackupCodec.encode(BackupCodec.create(AppSettings(), LocalData(emptyList(), listOf(bad)), 0)))
    }
}
