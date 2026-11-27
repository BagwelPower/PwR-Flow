package app.pwrflow

import android.app.Application
import app.pwrflow.service.ReminderScheduler

class PwrFlowApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.notifications.createChannels()
        ReminderScheduler.createChannel(this)
        AppShortcuts.publish(this)
    }
}
