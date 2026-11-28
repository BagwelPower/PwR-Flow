package app.pwrflow.domain.exam

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ExamAnalysisTest {
    private val d = LocalDate.of(2026, 10, 1)

    private fun exam(day: Long, vararg s: SectionResult) = ExamPoint(d.plusDays(day), day, s.toList())

    @Test
    fun statsPerSectionInTemplateOrder() {
        val exams = listOf(
            // Out of order on purpose: analysis sorts by date.
            exam(10, SectionResult("tyt_matematik", 30, 8), SectionResult("tyt_turkce", 32, 4)),
            exam(0, SectionResult("tyt_matematik", 20, 4), SectionResult("tyt_turkce", 30, 0)),
            exam(5, SectionResult("tyt_turkce", 28, 8)),
        )
        val stats = ExamAnalysis.sections(ExamType.TYT, exams)
        assertEquals(listOf("tyt_turkce", "tyt_matematik"), stats.map { it.key })
        val turkce = stats[0]
        assertEquals(3, turkce.count)
        assertEquals(31.0, turkce.last, 0.001)
        assertEquals(26.0, turkce.previous!!, 0.001)
        assertEquals(5.0, turkce.change!!, 0.001)
        assertEquals(29.0, turkce.average, 0.001)
        assertEquals(31.0, turkce.best, 0.001)
        val mat = stats[1]
        assertEquals(2, mat.count)
        assertEquals(19.0, mat.previous!!, 0.001)
        assertEquals(28.0, mat.last, 0.001)
        // Matematik: 23.5/40 = 0.59, Türkçe: 29/40 = 0.73
        assertEquals("tyt_matematik", ExamAnalysis.weakest(stats)!!.key)
    }

    @Test
    fun lgsUsesThreeWrongRule() {
        val stats = ExamAnalysis.sections(ExamType.LGS, listOf(exam(0, SectionResult("lgs_fen", 15, 3))))
        assertEquals(14.0, stats.single().last, 0.001)
        assertNull(stats.single().previous)
        assertNull(ExamAnalysis.weakest(stats))
    }

    @Test
    fun seriesSkipsExamsWithoutTheSection() {
        val exams = listOf(exam(0, SectionResult("tyt_fen", 10, 0)), exam(1, SectionResult("tyt_turkce", 10, 0)), exam(2, SectionResult("tyt_fen", 12, 4)))
        assertEquals(listOf(10.0, 11.0), ExamAnalysis.series(ExamType.TYT, "tyt_fen", exams).map { it.second })
    }
}
