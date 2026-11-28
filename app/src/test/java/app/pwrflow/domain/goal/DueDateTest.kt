package app.pwrflow.domain.goal

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class DueDateTest {
    private val today = LocalDate.of(2026, 11, 28)

    @Test
    fun statuses() {
        assertEquals(DueStatus.Overdue(2), dueStatus(today.minusDays(2), today))
        assertEquals(DueStatus.Today, dueStatus(today, today))
        assertEquals(DueStatus.Tomorrow, dueStatus(today.plusDays(1), today))
        assertEquals(DueStatus.InDays(5), dueStatus(today.plusDays(5), today))
        assertEquals(DueStatus.Later(today.plusDays(10)), dueStatus(today.plusDays(10), today))
    }
}
