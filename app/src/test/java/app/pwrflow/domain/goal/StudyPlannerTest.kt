package app.pwrflow.domain.goal

import app.pwrflow.data.db.StudyPlanEntity
import app.pwrflow.domain.stats.SessionRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class StudyPlannerTest {
    private val zone = ZoneId.of("Europe/Istanbul")
    private val monday = LocalDate.of(2026, 11, 23)

    private fun plan(subject: String, day: Int, min: Int) = StudyPlanEntity(StudyPlanEntity.idFor(subject, day), subject, day, min, 0)
    private fun s(day: LocalDate, min: Long, subject: String?) =
        day.atTime(10, 0).atZone(zone).toInstant().toEpochMilli().let { SessionRecord(it, it + min * 60_000, min * 60, true, subject, false) }

    private val entries = listOf(plan("mat", 1, 90), plan("fiz", 1, 30), plan("mat", 3, 60), plan("kim", 2, 45))
    private val order = listOf("fiz", "mat", "kim")

    @Test
    fun todayComparesPlanWithSessionsOfThatDay() {
        val sessions = listOf(s(monday, 50, "mat"), s(monday, 45, "mat"), s(monday, 10, "fiz"), s(monday.plusDays(2), 60, "mat"), s(monday, 30, null))
        val rows = StudyPlanner.forDay(entries, sessions, monday, zone, order)
        assertEquals(listOf("fiz", "mat"), rows.map { it.subjectId })
        assertEquals(PlanRow("mat", 90, 95), rows[1])
        assertTrue(rows[1].done)
        assertEquals(10, rows[0].doneMin)
        assertEquals(1f / 3, rows[0].progress, 0.001f)
    }

    @Test
    fun weekSumsAllDaysAndSkipsDeletedSubjects() {
        val sessions = listOf(s(monday, 60, "mat"), s(monday.plusDays(6), 30, "mat"), s(monday.plusDays(7), 120, "mat"))
        val rows = StudyPlanner.forWeek(entries + plan("eski", 4, 30), sessions, monday.plusDays(3), zone, order)
        assertEquals(listOf("fiz", "mat", "kim"), rows.map { it.subjectId })
        assertEquals(PlanRow("mat", 150, 90), rows[1])
    }
}
