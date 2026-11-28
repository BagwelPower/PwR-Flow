package app.pwrflow.domain.sound

import kotlin.math.abs
import kotlin.random.Random

/** Background sounds for focus sessions; generated on the fly, so no audio files or licences are needed. */
enum class FocusSound { NONE, WHITE, PINK, BROWN }

/**
 * Streaming noise generator producing 16-bit mono PCM.
 * - White: flat spectrum (hiss).
 * - Pink: -3 dB/octave (Paul Kellet's filter), softer, like steady rain.
 * - Brown: -6 dB/octave (leaky integrator), deep rumble, like a waterfall.
 */
class NoiseGenerator(private val sound: FocusSound, seed: Long = 42) {
    private val random = Random(seed)
    private var b0 = 0.0; private var b1 = 0.0; private var b2 = 0.0
    private var b3 = 0.0; private var b4 = 0.0; private var b5 = 0.0; private var b6 = 0.0
    private var brown = 0.0

    private fun white() = random.nextDouble() * 2 - 1

    /** Next sample, always within -1..1 (no clicks from overshoot). */
    fun next(): Double = raw().coerceIn(-1.0, 1.0)

    private fun raw(): Double = when (sound) {
        FocusSound.NONE -> 0.0
        FocusSound.WHITE -> white() * 0.5
        FocusSound.PINK -> {
            val w = white()
            b0 = 0.99886 * b0 + w * 0.0555179
            b1 = 0.99332 * b1 + w * 0.0750759
            b2 = 0.96900 * b2 + w * 0.1538520
            b3 = 0.86650 * b3 + w * 0.3104856
            b4 = 0.55000 * b4 + w * 0.5329522
            b5 = -0.7616 * b5 - w * 0.0168980
            val out = b0 + b1 + b2 + b3 + b4 + b5 + b6 + w * 0.5362
            b6 = w * 0.115926
            out * 0.11
        }
        FocusSound.BROWN -> {
            brown = (brown + 0.02 * white()) / 1.02
            brown * 3.5
        }
    }

    fun fill(buffer: ShortArray, gain: Double = 1.0) {
        for (i in buffer.indices) {
            val v = (next() * gain).coerceIn(-1.0, 1.0)
            buffer[i] = (v * Short.MAX_VALUE).toInt().toShort()
        }
    }

    companion object {
        /** High-frequency content relative to total energy (mean |x[n]-x[n-1]| / mean |x|). */
        fun roughness(samples: DoubleArray): Double {
            var diff = 0.0
            var level = 0.0
            for (i in 1 until samples.size) {
                diff += abs(samples[i] - samples[i - 1])
                level += abs(samples[i])
            }
            return diff / level
        }
    }
}
