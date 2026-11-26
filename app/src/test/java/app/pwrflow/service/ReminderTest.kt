package app.pwrflow.service

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.pwrflow.PwrFlowApp
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "en")
class ReminderTest {
    private val app = ApplicationProvider.getApplicationContext<PwrFlowApp>()
    private val container = app.container

    @Test
    fun firesWhenNothingStudiedAndReschedules(): Unit = runBlocking {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        container.timerStore.save(null)
        container.settingsStore.setReminder(true, 19 * 60)
        ReminderScheduler.fire(app)
        val nm = shadowOf(app.getSystemService(NotificationManager::class.java))
        val posted = nm.allNotifications.single()
        assertEquals("Time to study", posted.extras.getString("android.title"))
        val alarm = shadowOf(app.getSystemService(AlarmManager::class.java)).nextScheduledAlarm
        assertNotNull(alarm)
        assertTrue(alarm!!.triggerAtTime > System.currentTimeMillis())
    }

    @Test
    fun withoutNotificationPermissionNothingIsPostedButItStillReschedules(): Unit = runBlocking {
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        container.timerStore.save(null)
        container.settingsStore.setReminder(true, 19 * 60)
        ReminderScheduler.fire(app)
        assertTrue(shadowOf(app.getSystemService(NotificationManager::class.java)).allNotifications.isEmpty())
        assertNotNull(shadowOf(app.getSystemService(AlarmManager::class.java)).nextScheduledAlarm)
    }

    @Test
    fun disabledReminderDoesNothing(): Unit = runBlocking {
        container.settingsStore.setReminder(false, 19 * 60)
        ReminderScheduler.fire(app)
        assertTrue(shadowOf(app.getSystemService(NotificationManager::class.java)).allNotifications.isEmpty())
    }
}
