package app.pwrflow.domain.sound

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class NoiseGeneratorTest {
    private fun samples(sound: FocusSound, n: Int = 44_100): DoubleArray {
        val g = NoiseGenerator(sound)
        return DoubleArray(n) { g.next() }
    }

    @Test
    fun colorsGetDarker() {
        val white = NoiseGenerator.roughness(samples(FocusSound.WHITE))
        val pink = NoiseGenerator.roughness(samples(FocusSound.PINK))
        val brown = NoiseGenerator.roughness(samples(FocusSound.BROWN))
        assertTrue("white=$white pink=$pink", white > pink * 1.5)
        assertTrue("pink=$pink brown=$brown", pink > brown * 2)
    }

    @Test
    fun staysInRangeAndIsNotSilent() {
        FocusSound.entries.filter { it != FocusSound.NONE }.forEach { sound ->
            val s = samples(sound, 200_000)
            val peak = s.maxOf { abs(it) }
            val mean = s.sumOf { abs(it) } / s.size
            assertTrue("$sound peak=$peak", peak <= 1.0)
            assertTrue("$sound mean=$mean", mean > 0.02)
        }
        val buffer = ShortArray(1024)
        NoiseGenerator(FocusSound.BROWN).fill(buffer, gain = 2.0) // clipping is safe
        assertTrue(buffer.any { it != 0.toShort() })
    }
}
