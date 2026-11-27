package app.pwrflow.data.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.pwrflow.domain.timer.TimerState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

private val Context.timerDataStore by preferencesDataStore(name = "active_timer")

/** Persists the running timer so it survives service / process death. */
class ActiveTimerStore(context: Context) {
    private val dataStore = context.applicationContext.timerDataStore
    private val json = Json { ignoreUnknownKeys = true }

    val state: Flow<TimerState?> = dataStore.data
        .map { prefs -> prefs[STATE]?.let { decode(it) } }
        .distinctUntilChanged()

    /** True after a focus phase completed and the user has not yet started or skipped the break. */
    val breakReady: Flow<Boolean> = dataStore.data
        .map { it[BREAK_READY] ?: false }
        .distinctUntilChanged()

    suspend fun current(): TimerState? = state.first()

    suspend fun save(state: TimerState?) = dataStore.edit { prefs ->
        if (state == null) prefs.remove(STATE) else prefs[STATE] = json.encodeToString(TimerState.serializer(), state)
    }

    suspend fun setBreakReady(ready: Boolean) = dataStore.edit { it[BREAK_READY] = ready }

    /** Completed focus sessions since the last long break (drives the long-break cycle). */
    val completedInCycle: Flow<Int> = dataStore.data
        .map { it[COMPLETED_IN_CYCLE] ?: 0 }
        .distinctUntilChanged()

    suspend fun completedInCycle(): Int = completedInCycle.first()

    /** Id of the last session whose celebration was shown, so it is shown only once. */
    val celebratedSession: Flow<String?> = dataStore.data.map { it[CELEBRATED] }.distinctUntilChanged()

    suspend fun setCelebrated(sessionId: String) = dataStore.edit { it[CELEBRATED] = sessionId }

    suspend fun setCompletedInCycle(count: Int) = dataStore.edit { it[COMPLETED_IN_CYCLE] = count.coerceAtLeast(0) }

    private fun decode(raw: String): TimerState? =
        runCatching { json.decodeFromString(TimerState.serializer(), raw) }.getOrNull()

    private companion object {
        val STATE = stringPreferencesKey("state")
        val BREAK_READY = booleanPreferencesKey("break_ready")
        val COMPLETED_IN_CYCLE = intPreferencesKey("completed_in_cycle")
        val CELEBRATED = stringPreferencesKey("celebrated_session")
    }
}
