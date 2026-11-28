package app.pwrflow.data.db

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val dbName = "migration-test.db"

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java)

    @Test
    fun migrate1To2KeepsDataAndAddsDefaults(): Unit = runBlocking {
        helper.createDatabase(dbName, 1).apply {
            execSQL(
                "INSERT INTO focus_sessions (id, startTime, endTime, plannedDurationSec, actualDurationSec, " +
                    "pausedDurationSec, completed, taskId, createdAt, updatedAt, deletedAt) " +
                    "VALUES ('s1', 1000, 1501000, 1500, 1500, 0, 1, 't1', 1, 1, NULL)",
            )
            execSQL("INSERT INTO tasks (id, title, done, createdAt, updatedAt, deletedAt) VALUES ('t1', 'Demo', 0, 1, 1, NULL)")
            close()
        }

        // Validates each migrated schema against the exported JSON (throws on any mismatch).
        helper.runMigrationsAndValidate(dbName, 2, true, Migrations.MIGRATION_1_2).close()
        helper.runMigrationsAndValidate(dbName, 3, true, Migrations.MIGRATION_2_3).close()
        helper.runMigrationsAndValidate(dbName, 4, true, Migrations.MIGRATION_3_4).close()

        val db = Room.databaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java, dbName)
            .addMigrations(Migrations.MIGRATION_1_2, Migrations.MIGRATION_2_3, Migrations.MIGRATION_3_4)
            .allowMainThreadQueries()
            .build()
        val session = db.sessionDao().getAllIncludingDeleted().single()
        assertEquals(1500L, session.actualDurationSec)
        assertEquals("t1", session.taskId)
        assertNull(session.subjectId)
        assertFalse(session.manual)
        val task = db.taskDao().getAllIncludingDeleted().single()
        assertEquals("Demo", task.title)
        assertNull(task.subjectId)
        assertNull(task.dueDateEpochDay)
        assertEquals("NONE", task.repeat)
        assertNull(task.lastDoneEpochDay)
        assertEquals(emptyList<StudyPlanEntity>(), db.studyPlanDao().getAllIncludingDeleted())
        val subjects = db.subjectDao().observeActive().first()
        assertEquals(12, subjects.size)
        assertEquals("Türkçe", subjects.first().name)
        assertEquals(DefaultSubjects.idFor("matematik"), subjects[1].id)
        db.close()
    }

    @Test
    fun freshInstallIsSeededWithDefaultSubjects(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context.deleteDatabase(AppDatabase.NAME)
        val db = AppDatabase.create(context)
        assertEquals(12, db.subjectDao().observeActive().first().size)
        db.close()
        context.deleteDatabase(AppDatabase.NAME)
    }
}
