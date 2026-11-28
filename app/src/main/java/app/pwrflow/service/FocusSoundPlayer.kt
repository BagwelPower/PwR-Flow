package app.pwrflow.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import app.pwrflow.domain.sound.FocusSound
import app.pwrflow.domain.sound.NoiseGenerator
import app.pwrflow.domain.timer.Phase
import app.pwrflow.domain.timer.TimerState

/**
 * Plays a generated background sound during focus. Respects audio focus: it stops when a call or
 * another app takes over, and loudness follows the phone's media volume.
 */
class FocusSoundPlayer(context: Context) {
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()
    private var focusRequest: AudioFocusRequest? = null
    private var thread: Thread? = null
    @Volatile private var running = false
    @Volatile private var current: FocusSound = FocusSound.NONE

    @Synchronized
    fun play(sound: FocusSound) {
        if (sound == FocusSound.NONE) return stop()
        if (running && sound == current) return
        stop()
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(attributes)
            .setOnAudioFocusChangeListener { change ->
                if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) stop()
            }
            .build()
        if (audioManager.requestAudioFocus(request) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return
        focusRequest = request
        current = sound
        running = true
        thread = Thread({ loop(sound) }, "focus-sound").apply { start() }
    }

    @Synchronized
    fun stop() {
        running = false
        thread?.join(500)
        thread = null
        current = FocusSound.NONE
        focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        focusRequest = null
    }

    private fun loop(sound: FocusSound) {
        val minBuffer = AudioTrack.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val track = AudioTrack.Builder()
            .setAudioAttributes(attributes)
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .build(),
            )
            .setBufferSizeInBytes(maxOf(minBuffer, CHUNK * 2 * 4))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        val generator = NoiseGenerator(sound, seed = System.nanoTime())
        val buffer = ShortArray(CHUNK)
        try {
            track.play()
            var gain = 0.0
            while (running) {
                // Short fade-in so the sound does not start abruptly.
                gain = minOf(TARGET_GAIN, gain + TARGET_GAIN / 20)
                generator.fill(buffer, gain)
                if (track.write(buffer, 0, buffer.size) < 0) break
            }
        } catch (_: Exception) {
            // Audio is a nice-to-have; never let it crash the timer service.
        } finally {
            runCatching { track.stop() }
            track.release()
        }
    }

    companion object {
        /** What should be audible: the chosen sound only while actively focusing. */
        fun soundFor(state: TimerState?, chosen: FocusSound): FocusSound =
            if (state != null && state.phase == Phase.FOCUS && !state.isPaused) chosen else FocusSound.NONE

        private const val SAMPLE_RATE = 22_050
        private const val CHUNK = 2_048
        private const val TARGET_GAIN = 0.6
    }
}
