package app.pwrflow.service

import androidx.test.core.app.ApplicationProvider
import app.pwrflow.domain.sound.FocusSound
import app.pwrflow.domain.timer.Phase
import app.pwrflow.domain.timer.TimerState
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FocusSoundPlayerTest {
    private val focus = TimerState(Phase.FOCUS, "s", startedAt = 0, plannedDurationMs = 60_000)

    @Test
    fun playsOnlyWhileActivelyFocusing() {
        assertEquals(FocusSound.PINK, FocusSoundPlayer.soundFor(focus, FocusSound.PINK))
        assertEquals(FocusSound.NONE, FocusSoundPlayer.soundFor(focus.pause(1_000), FocusSound.PINK))
        assertEquals(FocusSound.NONE, FocusSoundPlayer.soundFor(focus.copy(phase = Phase.BREAK), FocusSound.PINK))
        assertEquals(FocusSound.NONE, FocusSoundPlayer.soundFor(null, FocusSound.PINK))
        assertEquals(FocusSound.NONE, FocusSoundPlayer.soundFor(focus, FocusSound.NONE))
    }

    @Test
    fun playSwitchAndStopNeverThrow() {
        val player = FocusSoundPlayer(ApplicationProvider.getApplicationContext())
        player.play(FocusSound.WHITE)
        player.play(FocusSound.WHITE)
        player.play(FocusSound.BROWN)
        player.play(FocusSound.NONE)
        player.stop()
        player.stop()
    }
}
