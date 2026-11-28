package app.pwrflow.service

import android.content.pm.ProviderInfo
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.provider.DocumentsContract.Root
import android.provider.DocumentsProvider
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.pwrflow.PwrFlowApp
import app.pwrflow.data.backup.BackupCodec
import app.pwrflow.data.backup.BackupManager
import app.pwrflow.data.db.AppDatabase
import app.pwrflow.data.db.TaskEntity
import app.pwrflow.domain.goal.BackupFrequency
import app.pwrflow.ui.settings.folderName
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import java.io.File

/** Minimal file-backed DocumentsProvider so the real SAF calls can be exercised. */
class FakeDocsProvider : DocumentsProvider() {
    lateinit var dir: File

    override fun onCreate(): Boolean {
        dir = File(context!!.cacheDir, "fake-docs").apply { deleteRecursively(); mkdirs() }
        return true
    }

    private fun file(id: String) = if (id == ROOT_DOC) dir else File(dir, id)

    private fun row(c: MatrixCursor, id: String) {
        val f = file(id)
        c.newRow()
            .add(Document.COLUMN_DOCUMENT_ID, id)
            .add(Document.COLUMN_DISPLAY_NAME, if (id == ROOT_DOC) "Demo klasör" else f.name)
            .add(Document.COLUMN_MIME_TYPE, if (f.isDirectory) Document.MIME_TYPE_DIR else "application/json")
            .add(Document.COLUMN_FLAGS, Document.FLAG_DIR_SUPPORTS_CREATE or Document.FLAG_SUPPORTS_DELETE or Document.FLAG_SUPPORTS_WRITE)
    }

    private val docColumns = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE, Document.COLUMN_FLAGS)

    override fun queryRoots(projection: Array<out String>?): Cursor =
        MatrixCursor(arrayOf(Root.COLUMN_ROOT_ID, Root.COLUMN_DOCUMENT_ID)).apply { addRow(arrayOf("root", ROOT_DOC)) }

    override fun queryDocument(documentId: String, projection: Array<out String>?): Cursor =
        MatrixCursor(docColumns).also { row(it, documentId) }

    override fun queryChildDocuments(parentDocumentId: String, projection: Array<out String>?, sortOrder: String?): Cursor =
        MatrixCursor(docColumns).also { c -> dir.listFiles()?.forEach { row(c, it.name) } }

    override fun openDocument(documentId: String, mode: String, signal: CancellationSignal?): ParcelFileDescriptor =
        ParcelFileDescriptor.open(file(documentId), ParcelFileDescriptor.parseMode(mode))

    override fun createDocument(parentDocumentId: String, mimeType: String, displayName: String): String {
        File(dir, displayName).createNewFile()
        return displayName
    }

    override fun deleteDocument(documentId: String) {
        file(documentId).delete()
    }

    override fun isChildDocument(parentDocumentId: String, documentId: String) = true

    companion object {
        const val AUTHORITY = "app.pwrflow.test.docs"
        const val ROOT_DOC = "root-doc"
    }
}

@RunWith(AndroidJUnit4::class)
class AutoBackupTest {
    private val app = ApplicationProvider.getApplicationContext<PwrFlowApp>()
    private lateinit var provider: FakeDocsProvider
    private lateinit var db: AppDatabase
    private var now = 1_800_000_000_000L
    private val tree: Uri = DocumentsContract.buildTreeDocumentUri(FakeDocsProvider.AUTHORITY, FakeDocsProvider.ROOT_DOC)

    @Before
    fun setUp(): Unit = runBlocking {
        val info = ProviderInfo().apply {
            authority = FakeDocsProvider.AUTHORITY
            exported = true
            grantUriPermissions = true
            readPermission = android.Manifest.permission.MANAGE_DOCUMENTS
            writePermission = android.Manifest.permission.MANAGE_DOCUMENTS
        }
        provider = Robolectric.buildContentProvider(FakeDocsProvider::class.java).create(info).get()
        db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java).allowMainThreadQueries().build()
        db.taskDao().upsert(TaskEntity("t1", "Demo görev", false, 1, 1))
        app.container.settingsStore.setAutoBackup(null, BackupFrequency.DAILY) // fresh state per test
        app.container.settingsStore.setAutoBackup(tree.toString(), BackupFrequency.DAILY)
    }

    @After
    fun tearDown() = db.close()

    private fun backup() = AutoBackup(app, app.container.settingsStore, BackupManager(app, db, app.container.settingsStore), clock = { now })

    @Test
    fun writesAValidBackupAndRespectsTheSchedule(): Unit = runBlocking {
        val auto = backup()
        assertEquals(true, auto.runIfDue())
        val files = provider.dir.listFiles()!!.map { it.name }
        assertEquals(1, files.size)
        assertTrue(files.single().startsWith("pwrflow-auto-"))
        val decoded = BackupCodec.decode(File(provider.dir, files.single()).readText())
        assertEquals("Demo görev", decoded.tasks.single().title)
        assertFalse(app.container.settingsStore.current().autoBackupFailed)

        // Not due again within the same day.
        now += 3_600_000L
        assertNull(auto.runIfDue())
        assertEquals(1, provider.dir.listFiles()!!.size)
    }

    @Test
    fun keepsOnlyTheNewestFiveAndLeavesOtherFilesAlone(): Unit = runBlocking {
        File(provider.dir, "notlarim.txt").writeText("demo")
        val auto = backup()
        repeat(7) {
            assertEquals(true, auto.runIfDue(force = true))
            now += 86_400_000L
        }
        val names = provider.dir.listFiles()!!.map { it.name }
        assertEquals(5, names.count { it.startsWith("pwrflow-auto-") })
        assertTrue("notlarim.txt" in names)
    }

    @Test
    fun showsTheFolderName() {
        assertEquals("Demo klasör", folderName(app, tree.toString()))
        assertNull(folderName(app, null))
    }

    @Test
    fun reportsFailureWhenTheFolderIsGone(): Unit = runBlocking {
        val missing = DocumentsContract.buildTreeDocumentUri("app.pwrflow.missing", "x")
        app.container.settingsStore.setAutoBackup(missing.toString(), BackupFrequency.DAILY)
        assertEquals(false, backup().runIfDue(force = true))
        assertTrue(app.container.settingsStore.current().autoBackupFailed)
    }
}
