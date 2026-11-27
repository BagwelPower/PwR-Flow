package app.pwrflow.data.settings

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.pwrflow.data.repo.SessionRepository
import app.pwrflow.domain.gamification.StreakKeeper
import app.pwrflow.domain.gamification.StreakState
import app.pwrflow.domain.stats.SessionRecord
import app.pwrflow.domain.stats.StatsCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.ZoneId

private val Context.streakDataStore by preferencesDataStore(name = "streak")

/** Persists streak freezes (the only gamification state that cannot be derived from sessions). */
class StreakStore(context: Context, private val sessions: SessionRepository) {
    private val dataStore = context.applicationContext.streakDataStore
    private val mutex = Mutex()

    val state: Flow<StreakState> = dataStore.data.map { p ->
        StreakState(
            freezes = p[FREEZES] ?: 0,
            frozenDays = p[FROZEN].orEmpty().mapNotNull { it.toLongOrNull()?.let(LocalDate::ofEpochDay) }.toSet(),
            reconciledThrough = p[RECONCILED]?.let(LocalDate::ofEpochDay),
        )
    }.distinctUntilChanged()

    suspend fun current(): StreakState = state.first()

    suspend fun save(s: StreakState) {
        dataStore.edit { p ->
            p[FREEZES] = s.freezes
            p[FROZEN] = s.frozenDays.map { it.toEpochDay().toString() }.toSet()
            if (s.reconciledThrough == null) p.remove(RECONCILED) else p[RECONCILED] = s.reconciledThrough.toEpochDay()
        }
    }

    /** Applies freezes for missed days since the last run; safe to call often (idempotent). */
    suspend fun reconcile(zone: ZoneId = ZoneId.systemDefault(), today: LocalDate = LocalDate.now(zone)) = mutex.withLock {
        val records = sessions.observeSessions().first()
            .map { SessionRecord(it.startTime, it.endTime, it.actualDurationSec, it.completed, it.subjectId, it.manual) }
        val active = StatsCalculator.activeDays(records, zone).filterValues { it >= 60 }.keys
        val updated = StreakKeeper.reconcile(current(), active, today)
        if (updated != current()) save(updated)
    }

    private companion object {
        val FREEZES = intPreferencesKey("freezes")
        val FROZEN = stringSetPreferencesKey("frozen_days")
        val RECONCILED = longPreferencesKey("reconciled_through")
    }
}
