package app.pwrflow.data.repo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class ManualSessionTest {
    private val zone = ZoneId.of("Europe/Istanbul")
    private val now = LocalDateTime.of(2026, 11, 26, 18, 0).atZone(zone).toInstant().toEpochMilli()
    private val today = LocalDate.of(2026, 11, 26)

    @Test
    fun validEntryInThePast() {
        val (start, end) = SessionRepository.validateManual(today, 9 * 60, 90, zone, now)!!
        assertEquals(LocalDateTime.of(2026, 11, 26, 9, 0).atZone(zone).toInstant().toEpochMilli(), start)
        assertEquals(90 * 60_000L, end - start)
    }

    @Test
    fun rejectsFutureAndInvalidDurations() {
        assertNull(SessionRepository.validateManual(today, 17 * 60, 90, zone, now)) // would end at 18:30
        assertNull(SessionRepository.validateManual(today.plusDays(1), 9 * 60, 30, zone, now))
        assertNull(SessionRepository.validateManual(today, 9 * 60, 0, zone, now))
        assertNull(SessionRepository.validateManual(today, 9 * 60, 13 * 60, zone, now))
        assertNull(SessionRepository.validateManual(today, 24 * 60, 30, zone, now))
    }
}
