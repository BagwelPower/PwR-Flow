package app.pwrflow.widget

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import app.pwrflow.MainActivity
import app.pwrflow.PwrFlowApp
import app.pwrflow.R
import app.pwrflow.ui.formatClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Quick Settings tile: shows whether a session is running and opens the app; when idle, a tap
 * starts a focus session through the app (so permission prompts still apply).
 */
class FocusTileService : TileService() {
    private var scope: CoroutineScope? = null

    override fun onStartListening() {
        super.onStartListening()
        scope?.cancel()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).also { s ->
            s.launch {
                val state = (application as PwrFlowApp).container.timerStore.current()
                val tile = qsTile ?: return@launch
                if (state == null) {
                    tile.state = Tile.STATE_INACTIVE
                    tile.label = getString(R.string.tile_start)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) tile.subtitle = null
                } else {
                    tile.state = Tile.STATE_ACTIVE
                    tile.label = getString(R.string.app_name)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        tile.subtitle = getString(R.string.tile_remaining, formatClock(state.remainingMs(System.currentTimeMillis())))
                    }
                }
                tile.updateTile()
            }
        }
    }

    override fun onStopListening() {
        scope?.cancel()
        scope = null
        super.onStopListening()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    override fun onClick() {
        super.onClick()
        val start = qsTile?.state == Tile.STATE_INACTIVE
        val pending = FocusWidget.openApp(this, start)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(pending)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(
                android.content.Intent(this, MainActivity::class.java)
                    .setAction(if (start) MainActivity.ACTION_START_FOCUS else android.content.Intent.ACTION_MAIN)
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP),
            )
        }
    }

    companion object {
        fun requestRefresh(context: Context) {
            runCatching { requestListeningState(context, ComponentName(context, FocusTileService::class.java)) }
        }
    }
}

/** Widget and tile live outside the app UI; both are refreshed whenever the timer changes. */
object ExternalSurfaces {
    fun refresh(context: Context) {
        FocusWidget.refresh(context)
        PlanWidget.refresh(context)
        FocusTileService.requestRefresh(context)
    }
}
