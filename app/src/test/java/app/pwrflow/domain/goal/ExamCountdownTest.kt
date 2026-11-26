package app.pwrflow.domain.goal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ExamCountdownTest {
    private val today = LocalDate.of(2026, 11, 26)

    @Test
    fun countdown() {
        assertEquals(203L, daysUntilExam(LocalDate.of(2027, 6, 17), today))
        assertEquals(0L, daysUntilExam(today, today))
        assertNull(daysUntilExam(today.minusDays(1), today))
        assertNull(daysUntilExam(null, today))
    }

    @Test
    fun progress() {
        assertEquals(0.5f, goalProgress(7200, 240), 0.0001f)
        assertEquals(0f, goalProgress(7200, 0), 0.0001f)
        assertEquals(1.25f, goalProgress(18000, 240), 0.0001f)
    }
}
