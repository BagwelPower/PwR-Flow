package app.pwrflow.data.settings

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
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
) {
    companion object {
        const val DEFAULT_POMODORO_MINUTES = 25
        const val DEFAULT_BREAK_MINUTES = 5
        const val DEFAULT_THEME = "flow"
        val POMODORO_RANGE = 5..180
        val BREAK_RANGE = 1..60
    }
}

class SettingsStore(context: Context) {
    private val dataStore = context.applicationContext.settingsDataStore

    val settings: Flow<AppSettings> = dataStore.data.map { it.toSettings() }

    suspend fun current(): AppSettings = settings.first()

    suspend fun setPomodoroMinutes(minutes: Int) = dataStore.edit {
        it[POMODORO] = minutes.coerceIn(AppSettings.POMODORO_RANGE)
    }

    suspend fun setBreakMinutes(minutes: Int) = dataStore.edit {
        it[BREAK] = minutes.coerceIn(AppSettings.BREAK_RANGE)
    }

    suspend fun setThemeColor(key: String) = dataStore.edit { it[THEME] = key }

    suspend fun setHardMode(enabled: Boolean) = dataStore.edit { it[HARD_MODE] = enabled }

    suspend fun setBatteryPromptShown() = dataStore.edit { it[BATTERY_PROMPT] = true }

    /** Used by backup restore. */
    suspend fun replace(settings: AppSettings) = dataStore.edit {
        it[POMODORO] = settings.pomodoroMinutes.coerceIn(AppSettings.POMODORO_RANGE)
        it[BREAK] = settings.breakMinutes.coerceIn(AppSettings.BREAK_RANGE)
        it[THEME] = settings.selectedThemeColor
        it[HARD_MODE] = settings.hardMode
    }

    private fun Preferences.toSettings() = AppSettings(
        pomodoroMinutes = this[POMODORO] ?: AppSettings.DEFAULT_POMODORO_MINUTES,
        breakMinutes = this[BREAK] ?: AppSettings.DEFAULT_BREAK_MINUTES,
        selectedThemeColor = this[THEME] ?: AppSettings.DEFAULT_THEME,
        batteryPromptShown = this[BATTERY_PROMPT] ?: false,
        hardMode = this[HARD_MODE] ?: false,
    )

    private companion object {
        val POMODORO = intPreferencesKey("pomodoro_minutes")
        val BREAK = intPreferencesKey("break_minutes")
        val THEME = stringPreferencesKey("theme_color")
        val BATTERY_PROMPT = booleanPreferencesKey("battery_prompt_shown")
        val HARD_MODE = booleanPreferencesKey("hard_mode")
    }
}
