package app.pwrflow.ui

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.pwrflow.data.db.AppDatabase
import app.pwrflow.data.repo.SessionRepository
import app.pwrflow.data.repo.SubjectRepository
import app.pwrflow.data.settings.SettingsStore
import app.pwrflow.domain.stats.Period
import app.pwrflow.ui.stats.StatsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class StatsViewModelTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    @Test
    fun movesToTheNewDayAfterMidnight(): Unit = runBlocking {
        val zone = ZoneId.of("Europe/Istanbul")
        val today = MutableStateFlow(LocalDate.of(2026, 11, 26))
        val vm = StatsViewModel(
            SessionRepository(db.sessionDao()), SubjectRepository(db.subjectDao()), SettingsStore(context),
            DayOfWeek.MONDAY, zone = { zone }, today = today,
        )
        vm.selectPeriod(Period.DAY)
        withTimeout(5_000) { vm.uiState.first { it.summary?.start == LocalDate.of(2026, 11, 26) } }

        today.value = LocalDate.of(2026, 11, 27)
        val state = withTimeout(5_000) { vm.uiState.first { it.summary?.start == LocalDate.of(2026, 11, 27) } }
        assertFalse(state.canGoNext)

        // Navigation uses the same date: one day back is the 26th.
        vm.previous()
        val back = withTimeout(5_000) { vm.uiState.first { it.summary?.start == LocalDate.of(2026, 11, 26) } }
        assertEquals(Period.DAY, back.period)
    }
}
