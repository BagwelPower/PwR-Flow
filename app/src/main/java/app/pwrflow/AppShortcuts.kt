package app.pwrflow

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat

/**
 * Launcher shortcuts (long-press the app icon). Published at runtime so they work for both the
 * release and the debug application id.
 */
object AppShortcuts {
    fun publish(context: Context) {
        runCatching {
            fun intent(action: String) = Intent(context, MainActivity::class.java)
                .setAction(action)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            val focus = ShortcutInfoCompat.Builder(context, "focus")
                .setShortLabel(context.getString(R.string.shortcut_focus))
                .setLongLabel(context.getString(R.string.shortcut_focus_long))
                .setIcon(IconCompat.createWithResource(context, R.drawable.ic_shortcut_focus))
                .setIntent(intent(MainActivity.ACTION_START_FOCUS))
                .setRank(0)
                .build()
            val exam = ShortcutInfoCompat.Builder(context, "exam")
                .setShortLabel(context.getString(R.string.shortcut_exam))
                .setLongLabel(context.getString(R.string.shortcut_exam))
                .setIcon(IconCompat.createWithResource(context, R.drawable.ic_shortcut_exam))
                .setIntent(intent(MainActivity.ACTION_ADD_EXAM))
                .setRank(1)
                .build()
            ShortcutManagerCompat.setDynamicShortcuts(context, listOf(focus, exam))
        }
    }
}
