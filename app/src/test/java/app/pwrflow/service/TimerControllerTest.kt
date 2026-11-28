package app.pwrflow.service

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.pwrflow.data.db.AppDatabase
import app.pwrflow.data.repo.SessionRepository
import app.pwrflow.data.settings.ActiveTimerStore
import app.pwrflow.domain.timer.Phase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class TimerControllerTest {
    private val minute = 60_000L
    private var now = 1_800_000_000_000L

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var store: ActiveTimerStore
    private lateinit var nm: NotificationManager
    private lateinit var alarmManager: AlarmManager
    private lateinit var controller: TimerController

    @Before
    fun setUp() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        store = ActiveTimerStore(context)
        store.save(null)
        store.setBreakReady(false)
        store.setCompletedInCycle(0)
        nm = context.getSystemService(NotificationManager::class.java)
        shadowOf(nm).setNotificationPolicyAccessGranted(true)
        nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
        alarmManager = context.getSystemService(AlarmManager::class.java)
        controller = TimerController(
            context = context,
            store = store,
            sessions = SessionRepository(db.sessionDao()),
            dnd = DndController(context),
            alarms = TimerAlarmScheduler(context),
            notifications = TimerNotifications(context).also { it.createChannels() },
            clock = { now },
        )
    }

    @After
    fun tearDown() = db.close()

    private suspend fun sessions() = db.sessionDao().getAllIncludingDeleted()
    private fun nextAlarm() = shadowOf(alarmManager).nextScheduledAlarm

    @Test
    fun fullFocusSessionWithPause() = runBlocking {
        val t0 = now
        controller.startFocus(25, taskId = null)

        assertEquals(NotificationManager.INTERRUPTION_FILTER_PRIORITY, nm.currentInterruptionFilter)
        val state = store.current()!!
        assertEquals(Phase.FOCUS, state.phase)
        assertEquals(t0 + 25 * minute, nextAlarm()!!.triggerAtTime)

        now = t0 + 5 * minute
        controller.pause()
        assertNull(nextAlarm())
        now = t0 + 8 * minute
        controller.resume()
        assertEquals(t0 + 28 * minute, nextAlarm()!!.triggerAtTime)

        now = t0 + 20 * minute
        assertTrue("still running", controller.completeIfDue())
        assertTrue(sessions().isEmpty())

        now = t0 + 28 * minute + 500
        assertFalse(controller.completeIfDue())

        val saved = sessions().single()
        assertEquals(state.sessionId, saved.id)
        assertTrue(saved.completed)
        assertEquals(25 * 60L, saved.actualDurationSec)
        assertEquals(3 * 60L, saved.pausedDurationSec)
        assertEquals(t0 + 28 * minute, saved.endTime)
        assertEquals(NotificationManager.INTERRUPTION_FILTER_ALL, nm.currentInterruptionFilter)
        assertNull(store.current())
        assertTrue(store.breakReady.first())
        assertNull(nextAlarm())
    }

    @Test
    fun breakDoesNotTouchDndAndIsNotRecorded() = runBlocking {
        controller.startBreak(5)
        assertEquals(NotificationManager.INTERRUPTION_FILTER_ALL, nm.currentInterruptionFilter)
        assertFalse(store.breakReady.first())
        now += 6 * minute
        controller.completeIfDue()
        assertNull(store.current())
        assertTrue(sessions().isEmpty())
    }

    @Test
    fun earlyStopIsSavedAsNotCompleted() = runBlocking {
        val t0 = now
        controller.startFocus(25, taskId = "task-1")
        now = t0 + 10 * minute
        controller.stop()
        val saved = sessions().single()
        assertFalse(saved.completed)
        assertEquals(10 * 60L, saved.actualDurationSec)
        assertEquals("task-1", saved.taskId)
        assertEquals(NotificationManager.INTERRUPTION_FILTER_ALL, nm.currentInterruptionFilter)
        assertFalse(store.breakReady.first())
    }

    @Test
    fun accidentalShortSessionIsNotRecorded() = runBlocking {
        controller.startFocus(25, null)
        now += 30_000
        controller.stop()
        assertTrue(sessions().isEmpty())
        assertNull(store.current())
    }

    @Test
    fun existingUserDndModeIsLeftAlone() = runBlocking {
        nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)
        controller.startFocus(25, null)
        assertNull(store.current()!!.dndPreviousFilter)
        now += 26 * minute
        controller.completeIfDue()
        assertEquals(NotificationManager.INTERRUPTION_FILTER_ALARMS, nm.currentInterruptionFilter)
    }

    @Test
    fun userChangingDndDuringSessionIsRespected() = runBlocking {
        controller.startFocus(25, null)
        nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_NONE)
        now += 26 * minute
        controller.completeIfDue()
        assertEquals(NotificationManager.INTERRUPTION_FILTER_NONE, nm.currentInterruptionFilter)
    }

    @Test
    fun worksWithoutDndAccess() = runBlocking {
        shadowOf(nm).setNotificationPolicyAccessGranted(false)
        controller.startFocus(25, null)
        assertNotNull(store.current())
        assertNull(store.current()!!.dndPreviousFilter)
    }

    @Test
    fun secondStartWhileRunningIsIgnored() = runBlocking {
        controller.startFocus(25, null)
        val first = store.current()
        controller.startFocus(50, null)
        assertEquals(first, store.current())
    }

    @Test
    fun longBreakCycle() = runBlocking {
        repeat(4) {
            controller.startFocus(25, null)
            now += 26 * minute
            controller.completeIfDue()
            if (it < 3) controller.skipBreak()
        }
        assertEquals(4, store.completedInCycle())
        controller.startBreak(15, long = true)
        assertTrue(store.current()!!.longBreak)
        assertEquals(0, store.completedInCycle())

        // An aborted focus session does not count towards the cycle.
        now += 16 * minute
        controller.completeIfDue()
        controller.startFocus(25, null)
        now += 5 * minute
        controller.stop()
        assertEquals(0, store.completedInCycle())
    }

    @Test
    fun skippingALongBreakResetsTheCycle() = runBlocking {
        store.setCompletedInCycle(4)
        controller.skipBreak(long = true)
        assertEquals(0, store.completedInCycle())
        controller.skipBreak(long = false)
        assertEquals(0, store.completedInCycle())
    }

    @Test
    fun testSessionRunsTheRealFlowButIsNotRecorded() = runBlocking {
        controller.startFocus(1, null, test = true)
        assertEquals(NotificationManager.INTERRUPTION_FILTER_PRIORITY, nm.currentInterruptionFilter)
        assertTrue(store.current()!!.test)
        now += 61_000
        controller.completeIfDue()
        assertNull(store.current())
        assertEquals(NotificationManager.INTERRUPTION_FILTER_ALL, nm.currentInterruptionFilter)
        assertTrue(sessions().isEmpty())
        assertFalse(store.breakReady.first())
        assertEquals(0, store.completedInCycle())
    }

    @Test
    fun oemSettingsFallBackToAppInfo() {
        org.robolectric.shadows.ShadowBuild.setManufacturer("Xiaomi")
        assertTrue(OemSettings.hasKnownScreen())
        // The MIUI screen does not exist on the test device, so the app info page is used.
        assertEquals(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, OemSettings.intent(context).action)
        org.robolectric.shadows.ShadowBuild.setManufacturer("Google")
        assertFalse(OemSettings.hasKnownScreen())
    }

    @Test
    fun hardModeAllowsTwoPauses() = runBlocking {
        controller.startFocus(25, null, maxPauses = TimerController.HARD_MODE_MAX_PAUSES)
        repeat(2) {
            now += minute
            controller.pause()
            assertTrue(store.current()!!.isPaused)
            now += minute
            controller.resume()
        }
        assertEquals(0, store.current()!!.pausesLeft)
        now += minute
        controller.pause()
        assertFalse("third pause is refused", store.current()!!.isPaused)
        assertFalse(store.current()!!.canPause)
    }

    @Test
    fun normalSessionsPauseFreely() = runBlocking {
        controller.startFocus(25, null)
        repeat(5) {
            now += minute
            controller.pause()
            assertTrue(store.current()!!.isPaused)
            now += minute
            controller.resume()
        }
        assertNull(store.current()!!.pausesLeft)
    }
}
