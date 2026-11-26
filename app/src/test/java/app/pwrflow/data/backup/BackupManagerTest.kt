package app.fokuskutusu.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.fokuskutusu.data.db.AppDatabase
import app.fokuskutusu.data.db.FocusSessionEntity
import app.fokuskutusu.data.db.TaskEntity
import app.fokuskutusu.data.settings.SettingsStore
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class BackupManagerTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun newDb() = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()

    @Test
    fun exportThenImportIntoEmptyDatabase() = runBlocking {
        val settings = SettingsStore(context)
        settings.setPomodoroMinutes(45)
        val source = newDb()
        source.taskDao().upsert(TaskEntity("t1", "Demo görev", false, 1, 1))
        source.taskDao().upsert(TaskEntity("t2", "Silinen demo", false, 1, 5, deletedAt = 5))
        source.sessionDao().upsert(FocusSessionEntity("s1", 0, 1_500_000, 1500, 1500, 0, true, "t1", 1, 1))

        val file = File(context.cacheDir, "backup.json")
        BackupManager(context, source, settings).exportTo(Uri.fromFile(file))
        assertEquals(true, file.readText().contains("\"format\": \"fokuskutusu-backup\""))

        settings.setPomodoroMinutes(25)
        val target = newDb()
        val result = BackupManager(context, target, settings).importFrom(Uri.fromFile(file))
        assertEquals(3, result.added)
        assertEquals(listOf("t1"), target.taskDao().getAllIncludingDeleted().filter { it.deletedAt == null }.map { it.id })
        assertEquals(1500L, target.sessionDao().getAllIncludingDeleted().single().actualDurationSec)
        assertEquals(45, settings.current().pomodoroMinutes)

        // Importing again is a no-op.
        val again = BackupManager(context, target, settings).importFrom(Uri.fromFile(file))
        assertEquals(0, again.added + again.updated)
        source.close()
        target.close()
    }
}
