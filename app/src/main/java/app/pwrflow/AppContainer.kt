package app.pwrflow

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import app.pwrflow.data.backup.BackupManager
import app.pwrflow.data.db.AppDatabase
import app.pwrflow.data.export.CsvExporter
import app.pwrflow.data.repo.ExamRepository
import app.pwrflow.data.repo.ProfileManager
import app.pwrflow.data.repo.SessionRepository
import app.pwrflow.data.repo.SubjectRepository
import app.pwrflow.data.repo.StudyPlanRepository
import app.pwrflow.data.repo.TaskRepository
import app.pwrflow.data.settings.ActiveTimerStore
import app.pwrflow.data.settings.SettingsStore
import app.pwrflow.data.settings.StreakStore
import app.pwrflow.service.AutoBackup
import app.pwrflow.service.DndController
import app.pwrflow.service.ReminderScheduler
import app.pwrflow.service.TimerAlarmScheduler
import app.pwrflow.service.TimerController
import app.pwrflow.service.TimerNotifications

/**
 * Manual dependency container. Kept deliberately simple instead of a DI framework:
 * the object graph is small and this keeps the build fast and dependency-free.
 */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext

    /** Set when the widget or Quick Settings tile asks to start a focus session. */
    val startRequests = MutableStateFlow(false)

    /** A route to open, requested from outside the UI (launcher shortcuts). */
    val navigationRequests = MutableStateFlow<String?>(null)

    val database: AppDatabase by lazy { AppDatabase.create(appContext) }
    val sessionRepository by lazy { SessionRepository(database.sessionDao()) }
    val taskRepository by lazy { TaskRepository(database.taskDao()) }
    val subjectRepository by lazy { SubjectRepository(database.subjectDao()) }
    val examRepository by lazy { ExamRepository(database.examDao()) }
    val csvExporter by lazy { CsvExporter(appContext, database, examRepository) }
    val studyPlanRepository by lazy { StudyPlanRepository(database.studyPlanDao()) }
    val profileManager by lazy { ProfileManager(settingsStore, subjectRepository, database.sessionDao(), database.taskDao()) }
    val settingsStore by lazy { SettingsStore(appContext) }
    val timerStore by lazy { ActiveTimerStore(appContext) }
    val streakStore by lazy { StreakStore(appContext, sessionRepository) }
    val backupManager by lazy { BackupManager(appContext, database, settingsStore, streakStore) }

    val dndController by lazy { DndController(appContext) }
    val notifications by lazy { TimerNotifications(appContext) }
    val reminderScheduler by lazy { ReminderScheduler(appContext) }
    val autoBackup by lazy { AutoBackup(appContext, settingsStore, backupManager) }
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
