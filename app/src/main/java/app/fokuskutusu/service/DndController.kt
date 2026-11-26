package app.fokuskutusu.service

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings

/**
 * Turns "Do Not Disturb" on in Priority mode during focus sessions and restores the user's
 * previous mode afterwards.
 */
class DndController(private val context: Context) {
    private val nm = context.getSystemService(NotificationManager::class.java)

    fun hasAccess(): Boolean = nm.isNotificationPolicyAccessGranted

    /**
     * Enables Priority-only DND. Returns the filter that was active before, or null if DND was
     * not changed (no permission, or the user already had a DND mode active — we leave it alone).
     */
    fun enterFocusMode(): Int? {
        if (!hasAccess()) return null
        val current = nm.currentInterruptionFilter
        if (current != NotificationManager.INTERRUPTION_FILTER_ALL) return null
        return runCatching {
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
            current
        }.getOrNull()
    }

    /**
     * Restores [previousFilter], but only if the filter is still the one we set. If the user changed
     * DND manually during the session we respect their choice.
     */
    fun restore(previousFilter: Int?) {
        if (previousFilter == null || !hasAccess()) return
        if (nm.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_PRIORITY) {
            runCatching { nm.setInterruptionFilter(previousFilter) }
        }
    }

    fun accessSettingsIntent(): Intent =
        Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
