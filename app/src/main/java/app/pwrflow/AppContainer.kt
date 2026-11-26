package app.fokuskutusu

import android.content.Context
import app.fokuskutusu.data.backup.BackupManager
import app.fokuskutusu.data.db.AppDatabase
import app.fokuskutusu.data.repo.SessionRepository
import app.fokuskutusu.data.repo.TaskRepository
import app.fokuskutusu.data.settings.ActiveTimerStore
import app.fokuskutusu.data.settings.SettingsStore
import app.fokuskutusu.service.DndController
import app.fokuskutusu.service.TimerAlarmScheduler
import app.fokuskutusu.service.TimerController
import app.fokuskutusu.service.TimerNotifications

/**
 * Manual dependency container. Kept deliberately simple instead of a DI framework:
 * the object graph is small and this keeps the build fast and dependency-free.
 */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext

    val database: AppDatabase by lazy { AppDatabase.create(appContext) }
    val sessionRepository by lazy { SessionRepository(database.sessionDao()) }
    val taskRepository by lazy { TaskRepository(database.taskDao()) }
    val settingsStore by lazy { SettingsStore(appContext) }
    val timerStore by lazy { ActiveTimerStore(appContext) }
    val backupManager by lazy { BackupManager(appContext, database, settingsStore) }

    val dndController by lazy { DndController(appContext) }
    val notifications by lazy { TimerNotifications(appContext) }
    val timerController by lazy {
        TimerController(
            context = appContext,
            store = timerStore,
            sessions = sessionRepository,
            dnd = dndController,
            alarms = TimerAlarmScheduler(appContext),
            notifications = notifications,
        )
    }
}
