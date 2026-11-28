package app.pwrflow.data.repo

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.pwrflow.data.db.AppDatabase
import app.pwrflow.data.db.FocusSessionEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
class EditTest {
    private val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
        .allowMainThreadQueries().build()
    private val zone = ZoneId.of("Europe/Istanbul")
    private val now = LocalDate.of(2026, 11, 28).atTime(20, 0).atZone(zone).toInstant().toEpochMilli()

    @After
    fun tearDown() = db.close()

    @Test
    fun tasksAreSortedByDueDateAndEditable(): Unit = runBlocking {
        val repo = TaskRepository(db.taskDao(), clock = { now })
        repo.add("Demo görev A")
        repo.add("Demo görev B", subjectId = "mat", dueDateEpochDay = 20_790)
        repo.add("Demo görev C", dueDateEpochDay = 20_785)
        assertEquals(listOf("Demo görev C", "Demo görev B", "Demo görev A"), repo.observeTasks().first().map { it.title })

        val a = repo.observeTasks().first().first { it.title == "Demo görev A" }
        repo.edit(a.id, "  Demo görev A2 ", "fiz", 20_780)
        val edited = repo.observeTasks().first().first { it.id == a.id }
        assertEquals("Demo görev A2", edited.title)
        assertEquals("fiz", edited.subjectId)
        assertEquals(20_780L, edited.dueDateEpochDay)
        assertEquals("Demo görev A2", repo.observeTasks().first().first().title) // now the earliest due
    }

    @Test
    fun onlyManualSessionsCanChangeTime(): Unit = runBlocking {
        val repo = SessionRepository(db.sessionDao(), clock = { now })
        db.sessionDao().upsert(FocusSessionEntity("timed", 0, 1_500_000, 1500, 1500, 0, true, null, 0, 0))
        assertTrue(repo.addManual(LocalDate.of(2026, 11, 28), 9 * 60, 60, null, zone))
        val manual = db.sessionDao().getAllIncludingDeleted().first { it.manual }

        assertFalse(repo.editManual("timed", LocalDate.of(2026, 11, 28), 10 * 60, 30, null, zone))
        assertTrue(repo.editManual(manual.id, LocalDate.of(2026, 11, 28), 10 * 60, 30, "mat", zone))
        val after = db.sessionDao().getById(manual.id)!!
        assertEquals(30 * 60L, after.actualDurationSec)
        assertEquals("mat", after.subjectId)
        assertFalse(repo.editManual(manual.id, LocalDate.of(2026, 11, 28), 19 * 60 + 50, 30, null, zone)) // would end in the future

        repo.setSubject("timed", "kim")
        assertEquals("kim", db.sessionDao().getById("timed")!!.subjectId)
        assertEquals(1500L, db.sessionDao().getById("timed")!!.actualDurationSec)
    }
}
