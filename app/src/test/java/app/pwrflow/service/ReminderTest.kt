package app.pwrflow.service

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.pwrflow.AppShortcuts
import app.pwrflow.PwrFlowApp
import app.pwrflow.data.db.FocusSessionEntity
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
    fun streakAtRiskMessageWhenAStreakIsRunning(): Unit = runBlocking {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        container.timerStore.save(null)
        container.settingsStore.setReminder(true, 19 * 60)
        val zone = java.time.ZoneId.systemDefault()
        val today = java.time.LocalDate.now(zone)
        listOf(1L, 2L).forEach { daysAgo ->
            val start = today.minusDays(daysAgo).atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
            container.sessionRepository.save(
                FocusSessionEntity("r$daysAgo", start, start + 1_500_000, 1500, 1500, 0, true, null, 0, 0),
            )
        }
        ReminderScheduler.fire(app)
        val text = shadowOf(app.getSystemService(NotificationManager::class.java)).allNotifications.single()
            .extras.getCharSequence("android.text").toString()
        assertTrue(text, text.contains("2-day streak is at risk"))
    }

    @Test
    fun publishesLauncherShortcuts() {
        AppShortcuts.publish(app)
        val shortcuts = androidx.core.content.pm.ShortcutManagerCompat.getDynamicShortcuts(app).associate { it.id to it.rank }
        assertEquals(mapOf("focus" to 0, "exam" to 1), shortcuts)
    }

    @Test
    fun disabledReminderDoesNothing(): Unit = runBlocking {
        container.settingsStore.setReminder(false, 19 * 60)
        ReminderScheduler.fire(app)
        assertTrue(shadowOf(app.getSystemService(NotificationManager::class.java)).allNotifications.isEmpty())
    }
}
