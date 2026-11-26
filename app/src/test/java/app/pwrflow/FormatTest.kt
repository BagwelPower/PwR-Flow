package app.fokuskutusu

import app.fokuskutusu.ui.formatClock
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatTest {
    @Test
    fun formatsClock() {
        assertEquals("25:00", formatClock(25 * 60_000L))
        assertEquals("14:32", formatClock(14 * 60_000L + 31_001))
        assertEquals("00:00", formatClock(0))
        assertEquals("1:00:00", formatClock(3_600_000))
    }
}
