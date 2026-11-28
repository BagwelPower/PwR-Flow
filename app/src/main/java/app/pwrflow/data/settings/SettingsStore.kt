package app.pwrflow.data.settings

import android.content.Context
import androidx.annotation.VisibleForTesting
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.pwrflow.domain.goal.BackupFrequency
import app.pwrflow.domain.sound.FocusSound
import app.pwrflow.domain.profile.StudyLevel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

data class AppSettings(
    val pomodoroMinutes: Int = DEFAULT_POMODORO_MINUTES,
    val breakMinutes: Int = DEFAULT_BREAK_MINUTES,
    val selectedThemeColor: String = DEFAULT_THEME,
    val batteryPromptShown: Boolean = false,
    /** Stopping a focus session early requires solving a math problem. */
    val hardMode: Boolean = false,
    /** Daily focus goal in minutes; 0 means no goal. */
    val dailyGoalMinutes: Int = 0,
    /** Exam countdown, e.g. "YKS" on a user-chosen date; null date means no countdown. */
    val examName: String = DEFAULT_EXAM_NAME,
    val examDateEpochDay: Long? = null,
    /** Classic Pomodoro long break after every [longBreakEvery] completed focus sessions. */
    val longBreakEnabled: Boolean = true,
    val longBreakMinutes: Int = DEFAULT_LONG_BREAK_MINUTES,
    val longBreakEvery: Int = DEFAULT_LONG_BREAK_EVERY,
    /** Daily study reminder at [reminderMinuteOfDay] (minutes after midnight, local time). */
    val reminderEnabled: Boolean = false,
    val reminderMinuteOfDay: Int = DEFAULT_REMINDER_MINUTE,
    /** Whether the share card shows the per-subject breakdown. */
    val cardShowSubjects: Boolean = true,
    /** Class level / target exam; null until the user picked one (first-launch question). */
    val studyLevel: StudyLevel? = null,
    /** Automatic backup folder (SAF tree URI); device-local, never written into backups. */
    val autoBackupUri: String? = null,
    val autoBackupFrequency: BackupFrequency = BackupFrequency.WEEKLY,
    val lastAutoBackupAt: Long? = null,
    /** The last automatic backup attempt failed (e.g. folder removed or access revoked). */
    val autoBackupFailed: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Generated background sound played during focus. */
    val focusSound: FocusSound = FocusSound.NONE,
) {
    companion object {
        const val DEFAULT_POMODORO_MINUTES = 25
        const val DEFAULT_BREAK_MINUTES = 5
        const val DEFAULT_THEME = "flow"
        const val DEFAULT_EXAM_NAME = "YKS"
        const val DEFAULT_LONG_BREAK_MINUTES = 15
        const val DEFAULT_LONG_BREAK_EVERY = 4
        const val DEFAULT_REMINDER_MINUTE = 19 * 60
        val POMODORO_RANGE = 5..180
        val BREAK_RANGE = 1..60
        val LONG_BREAK_RANGE = 5..60
        val LONG_BREAK_EVERY_RANGE = 2..8
        val DAILY_GOAL_RANGE = 0..16 * 60
        const val EXAM_NAME_MAX = 24
    }
}

enum class ThemeMode { SYSTEM, LIGHT, DARK }

class SettingsStore(context: Context) {
    private val dataStore = context.applicationContext.settingsDataStore

    val settings: Flow<AppSettings> = dataStore.data.map { it.toSettings() }

    suspend fun current(): AppSettings = settings.first()

    suspend fun setPomodoroMinutes(minutes: Int) = edit { it[POMODORO] = minutes.coerceIn(AppSettings.POMODORO_RANGE) }
    suspend fun setBreakMinutes(minutes: Int) = edit { it[BREAK] = minutes.coerceIn(AppSettings.BREAK_RANGE) }
    suspend fun setThemeColor(key: String) = edit { it[THEME] = key }
    suspend fun setHardMode(enabled: Boolean) = edit { it[HARD_MODE] = enabled }
    suspend fun setBatteryPromptShown() = edit { it[BATTERY_PROMPT] = true }
    suspend fun setDailyGoalMinutes(minutes: Int) = edit { it[DAILY_GOAL] = minutes.coerceIn(AppSettings.DAILY_GOAL_RANGE) }

    suspend fun setExam(name: String, dateEpochDay: Long?) = edit {
        it[EXAM_NAME] = name.trim().take(AppSettings.EXAM_NAME_MAX).ifBlank { AppSettings.DEFAULT_EXAM_NAME }
        if (dateEpochDay == null) it.remove(EXAM_DATE) else it[EXAM_DATE] = dateEpochDay
    }

    suspend fun setLongBreak(enabled: Boolean, minutes: Int, every: Int) = edit {
        it[LONG_BREAK_ENABLED] = enabled
        it[LONG_BREAK_MINUTES] = minutes.coerceIn(AppSettings.LONG_BREAK_RANGE)
        it[LONG_BREAK_EVERY] = every.coerceIn(AppSettings.LONG_BREAK_EVERY_RANGE)
    }

    suspend fun setReminder(enabled: Boolean, minuteOfDay: Int) = edit {
        it[REMINDER_ENABLED] = enabled
        it[REMINDER_MINUTE] = minuteOfDay.coerceIn(0, 24 * 60 - 1)
    }

    suspend fun setCardShowSubjects(show: Boolean) = edit { it[CARD_SUBJECTS] = show }

    suspend fun setFocusSound(sound: FocusSound) = edit { it[FOCUS_SOUND] = sound.name }

    /** Ids of one-time tips the user has dismissed; device-local, not part of backups. */
    val seenTips: Flow<Set<String>> get() = dataStore.data.map { it[SEEN_TIPS].orEmpty() }

    suspend fun markTipSeen(id: String) = edit { it[SEEN_TIPS] = it[SEEN_TIPS].orEmpty() + id }

    suspend fun resetTips() = edit { it.remove(SEEN_TIPS) }

    suspend fun setThemeMode(mode: ThemeMode) = edit { it[THEME_MODE] = mode.name }

    suspend fun setStudyLevel(level: StudyLevel) = edit { it[STUDY_LEVEL] = level.name }

    suspend fun setAutoBackup(uri: String?, frequency: BackupFrequency) = edit {
        // A new (or no) folder starts fresh, so the first backup into it happens right away.
        if (it[AUTO_BACKUP_URI] != uri) it.remove(LAST_AUTO_BACKUP)
        if (uri == null) it.remove(AUTO_BACKUP_URI) else it[AUTO_BACKUP_URI] = uri
        it[AUTO_BACKUP_FREQUENCY] = frequency.name
        it[AUTO_BACKUP_FAILED] = false
    }

    suspend fun setAutoBackupResult(success: Boolean, at: Long) = edit {
        if (success) it[LAST_AUTO_BACKUP] = at
        it[AUTO_BACKUP_FAILED] = !success
    }

    @VisibleForTesting
    suspend fun clearStudyLevel() = edit { it.remove(STUDY_LEVEL) }

    /** Used by backup restore. Device-local flags (battery prompt) are kept. */
    suspend fun replace(s: AppSettings) {
        edit {
            it[POMODORO] = s.pomodoroMinutes.coerceIn(AppSettings.POMODORO_RANGE)
            it[BREAK] = s.breakMinutes.coerceIn(AppSettings.BREAK_RANGE)
            it[THEME] = s.selectedThemeColor
            it[HARD_MODE] = s.hardMode
            it[DAILY_GOAL] = s.dailyGoalMinutes.coerceIn(AppSettings.DAILY_GOAL_RANGE)
            it[CARD_SUBJECTS] = s.cardShowSubjects
            it[THEME_MODE] = s.themeMode.name
            it[FOCUS_SOUND] = s.focusSound.name
            s.studyLevel?.let { level -> it[STUDY_LEVEL] = level.name }
        }
        setExam(s.examName, s.examDateEpochDay)
        setLongBreak(s.longBreakEnabled, s.longBreakMinutes, s.longBreakEvery)
        setReminder(s.reminderEnabled, s.reminderMinuteOfDay)
    }

    private suspend fun edit(block: (MutablePreferences) -> Unit) {
        dataStore.edit { block(it) }
    }

    private fun Preferences.toSettings() = AppSettings(
        pomodoroMinutes = this[POMODORO] ?: AppSettings.DEFAULT_POMODORO_MINUTES,
        breakMinutes = this[BREAK] ?: AppSettings.DEFAULT_BREAK_MINUTES,
        selectedThemeColor = this[THEME] ?: AppSettings.DEFAULT_THEME,
        batteryPromptShown = this[BATTERY_PROMPT] ?: false,
        hardMode = this[HARD_MODE] ?: false,
        dailyGoalMinutes = this[DAILY_GOAL] ?: 0,
        examName = this[EXAM_NAME] ?: AppSettings.DEFAULT_EXAM_NAME,
        examDateEpochDay = this[EXAM_DATE],
        longBreakEnabled = this[LONG_BREAK_ENABLED] ?: true,
        longBreakMinutes = this[LONG_BREAK_MINUTES] ?: AppSettings.DEFAULT_LONG_BREAK_MINUTES,
        longBreakEvery = this[LONG_BREAK_EVERY] ?: AppSettings.DEFAULT_LONG_BREAK_EVERY,
        reminderEnabled = this[REMINDER_ENABLED] ?: false,
        reminderMinuteOfDay = this[REMINDER_MINUTE] ?: AppSettings.DEFAULT_REMINDER_MINUTE,
        cardShowSubjects = this[CARD_SUBJECTS] ?: true,
        studyLevel = StudyLevel.parse(this[STUDY_LEVEL]),
        autoBackupUri = this[AUTO_BACKUP_URI],
        autoBackupFrequency = BackupFrequency.entries.firstOrNull { f -> f.name == this[AUTO_BACKUP_FREQUENCY] } ?: BackupFrequency.WEEKLY,
        lastAutoBackupAt = this[LAST_AUTO_BACKUP],
        autoBackupFailed = this[AUTO_BACKUP_FAILED] ?: false,
        themeMode = ThemeMode.entries.firstOrNull { m -> m.name == this[THEME_MODE] } ?: ThemeMode.SYSTEM,
        focusSound = FocusSound.entries.firstOrNull { f -> f.name == this[FOCUS_SOUND] } ?: FocusSound.NONE,
    )

    private companion object {
        val POMODORO = intPreferencesKey("pomodoro_minutes")
        val BREAK = intPreferencesKey("break_minutes")
        val THEME = stringPreferencesKey("theme_color")
        val BATTERY_PROMPT = booleanPreferencesKey("battery_prompt_shown")
        val HARD_MODE = booleanPreferencesKey("hard_mode")
        val DAILY_GOAL = intPreferencesKey("daily_goal_minutes")
        val EXAM_NAME = stringPreferencesKey("exam_name")
        val EXAM_DATE = longPreferencesKey("exam_date_epoch_day")
        val LONG_BREAK_ENABLED = booleanPreferencesKey("long_break_enabled")
        val LONG_BREAK_MINUTES = intPreferencesKey("long_break_minutes")
        val LONG_BREAK_EVERY = intPreferencesKey("long_break_every")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute_of_day")
        val CARD_SUBJECTS = booleanPreferencesKey("card_show_subjects")
        val STUDY_LEVEL = stringPreferencesKey("study_level")
        val AUTO_BACKUP_URI = stringPreferencesKey("auto_backup_uri")
        val AUTO_BACKUP_FREQUENCY = stringPreferencesKey("auto_backup_frequency")
        val LAST_AUTO_BACKUP = longPreferencesKey("last_auto_backup_at")
        val AUTO_BACKUP_FAILED = booleanPreferencesKey("auto_backup_failed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FOCUS_SOUND = stringPreferencesKey("focus_sound")
        val SEEN_TIPS = stringSetPreferencesKey("seen_tips")
    }
}
