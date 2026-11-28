package app.pwrflow.data.repo

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.pwrflow.data.backup.BackupCodec
import app.pwrflow.data.backup.LocalData
import app.pwrflow.data.db.AppDatabase
import app.pwrflow.data.settings.AppSettings
import app.pwrflow.domain.goal.TaskRepeat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class RecurringAndPlanTest {
    private val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
        .allowMainThreadQueries().build()
    private var now = 1_000L
    private val today = LocalDate.of(2026, 11, 28)

    @After
    fun tearDown() = db.close()

    @Test
    fun recurringTaskChecksOffOnlyTheDay(): Unit = runBlocking {
        val repo = TaskRepository(db.taskDao(), clock = { now++ })
        repo.add("Demo: 40 paragraf")
        val id = repo.observeTasks().first().single().id
        repo.edit(id, "Demo: 40 paragraf", null, dueDateEpochDay = 20_800, repeat = TaskRepeat.DAILY)
        var task = db.taskDao().getById(id)!!
        assertEquals("DAILY", task.repeat)
        assertNull(task.dueDateEpochDay) // recurring tasks have no due date

        repo.setDone(id, true, today)
        task = db.taskDao().getById(id)!!
        assertFalse(task.done)
        assertEquals(today.toEpochDay(), task.lastDoneEpochDay)

        repo.setDone(id, false, today)
        assertNull(db.taskDao().getById(id)!!.lastDoneEpochDay)

        repo.edit(id, "Demo: 40 paragraf", null, null, TaskRepeat.NONE)
        repo.setDone(id, true, today)
        assertTrue(db.taskDao().getById(id)!!.done)
    }

    @Test
    fun planSetRemoveAndCopy(): Unit = runBlocking {
        val repo = StudyPlanRepository(db.studyPlanDao(), clock = { now++ })
        repo.set("mat", 1, 90)
        repo.set("fiz", 1, 45)
        repo.set("kim", 3, 30)
        repo.set("mat", 1, 120) // overwrite, not a second row
        assertEquals(3, repo.observePlan().first().size)
        assertEquals(120, repo.observePlan().first().single { it.subjectId == "mat" }.minutes)

        repo.copyDay(repo.observePlan().first(), fromDay = 1, toDays = (1..5).toList())
        val plan = repo.observePlan().first()
        assertEquals((1..5).toList(), plan.filter { it.subjectId == "mat" }.map { it.dayOfWeek }.sorted())
        assertTrue(plan.none { it.subjectId == "kim" }) // Wednesday was replaced

        repo.set("fiz", 2, 0)
        assertTrue(repo.observePlan().first().none { it.subjectId == "fiz" && it.dayOfWeek == 2 })
    }

    @Test
    fun planAndRecurringTasksSurviveBackup(): Unit = runBlocking {
        StudyPlanRepository(db.studyPlanDao(), clock = { now++ }).set("mat", 2, 60)
        val tasks = TaskRepository(db.taskDao(), clock = { now++ })
        tasks.add("Demo")
        val id = tasks.observeTasks().first().single().id
        tasks.edit(id, "Demo", null, null, TaskRepeat.WEEKLY)
        val local = LocalData(tasks = db.taskDao().getAllIncludingDeleted(), plan = db.studyPlanDao().getAllIncludingDeleted())
        val file = BackupCodec.decode(BackupCodec.encode(BackupCodec.create(AppSettings(), local, 0)))
        val merged = BackupCodec.plan(file, LocalData(), 200)
        assertEquals("WEEKLY", merged.tasksToWrite.single().repeat)
        assertEquals(60, merged.planToWrite.single().minutes)
        assertEquals("mat@2", merged.planToWrite.single().id)
        // Importing into the same data changes nothing.
        val again = BackupCodec.plan(file, local, 200)
        assertTrue(again.planToWrite.isEmpty() && again.tasksToWrite.isEmpty())
    }
}
