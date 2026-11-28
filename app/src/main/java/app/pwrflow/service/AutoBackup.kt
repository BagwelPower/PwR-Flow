package app.pwrflow.service

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.DocumentsContract
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import app.pwrflow.MainActivity
import app.pwrflow.PwrFlowApp
import app.pwrflow.R
import app.pwrflow.data.backup.BackupManager
import app.pwrflow.data.settings.SettingsStore
import app.pwrflow.domain.goal.AutoBackupPolicy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId

/**
 * Writes a backup into a user-chosen folder (Storage Access Framework) on a schedule and keeps the
 * newest [AutoBackupPolicy.KEEP] of its own files. No network access involved: if the folder belongs
 * to a cloud app (e.g. Drive), that app does the uploading.
 */
class AutoBackup(
    private val context: Context,
    private val settings: SettingsStore,
    private val backup: BackupManager,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val mutex = Mutex()
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    /** Runs a backup if one is due (or [force]). Returns true on success, null if nothing was done. */
    suspend fun runIfDue(force: Boolean = false): Boolean? = mutex.withLock {
        val s = settings.current()
        val tree = s.autoBackupUri?.let(Uri::parse) ?: return@withLock null
        if (!force && !AutoBackupPolicy.isDue(s.lastAutoBackupAt, clock(), s.autoBackupFrequency)) return@withLock null
        val ok = runCatching { writeInto(tree) }.isSuccess
        settings.setAutoBackupResult(ok, clock())
        if (!ok && !force) notifyFailure()
        ok
    }

    private suspend fun writeInto(tree: Uri) = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val name = AutoBackupPolicy.fileName(clock(), ZoneId.systemDefault())
        val doc = DocumentsContract.createDocument(resolver, parent, "application/json", name) ?: error("create failed")
        try {
            backup.exportTo(doc)
        } catch (e: Exception) {
            runCatching { DocumentsContract.deleteDocument(resolver, doc) }
            throw e
        }
        // Cleaning up old files is best-effort: the new backup is already safely written.
        runCatching { prune(tree) }
    }

    private fun prune(tree: Uri) {
        val resolver = context.contentResolver
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val byName = HashMap<String, String>()
        resolver.query(
            children,
            arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME),
            null as Bundle?,
            null,
        )?.use { c ->
            // Read by column name: providers do not have to honour the projection order.
            val idCol = c.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameCol = c.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            if (idCol < 0 || nameCol < 0) return
            while (c.moveToNext()) byName[c.getString(nameCol)] = c.getString(idCol)
        }
        AutoBackupPolicy.toDelete(byName.keys.toList()).forEach { name ->
            byName[name]?.let { id -> runCatching { DocumentsContract.deleteDocument(resolver, DocumentsContract.buildDocumentUriUsingTree(tree, id)) } }
        }
    }

    /** Nightly check around 03:30; inexact on purpose (no exact-alarm permission needed). */
    suspend fun schedule() {
        val pi = PendingIntent.getBroadcast(
            context, REQUEST_CODE, Intent(context, AutoBackupReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (settings.current().autoBackupUri == null) {
            alarmManager.cancel(pi)
            return
        }
        val zone = ZoneId.systemDefault()
        var at = LocalDate.now(zone).atTime(3, 30).atZone(zone).toInstant().toEpochMilli()
        if (at <= clock()) at += 86_400_000L
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
    }

    private fun notifyFailure() {
        val canPost = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!canPost) return
        val open = PendingIntent.getActivity(
            context, 3, Intent(context, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle(context.getString(R.string.auto_backup_failed_title))
            .setContentText(context.getString(R.string.auto_backup_failed_text))
            .setStyle(NotificationCompat.BigTextStyle().bigText(context.getString(R.string.auto_backup_failed_text)))
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        context.getSystemService(NotificationManager::class.java).notify(NOTIF_ID, n)
    }

    private companion object {
        const val REQUEST_CODE = 4001
        const val NOTIF_ID = 5
    }
}

class AutoBackupReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val container = (context.applicationContext as PwrFlowApp).container
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                container.autoBackup.runIfDue()
                container.autoBackup.schedule()
            } finally {
                pending.finish()
            }
        }
    }
}
