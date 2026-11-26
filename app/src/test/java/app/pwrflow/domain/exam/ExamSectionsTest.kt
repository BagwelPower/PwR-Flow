package app.pwrflow.domain.exam

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExamSectionsTest {
    @Test
    fun netFollowsFourWrongOneCorrect() {
        assertEquals(30.0, SectionResult("tyt_turkce", 32, 8).net, 0.0)
        assertEquals(17.75, SectionResult("tyt_fen", 18, 1).net, 0.0)
        assertEquals(-1.0, SectionResult("tyt_fen", 0, 4).net, 0.0)
    }

    @Test
    fun totalAndRoundTrip() {
        val results = listOf(SectionResult("tyt_turkce", 32, 8), SectionResult("tyt_matematik", 25, 3))
        assertEquals(30.0 + 24.25, ExamSections.totalNet(results), 0.0)
        assertEquals(results, ExamSections.decode(ExamSections.encode(results)))
        assertEquals(emptyList<SectionResult>(), ExamSections.decode("not json"))
    }

    @Test
    fun validation() {
        assertNull(ExamSections.firstInvalid(ExamType.TYT, listOf(SectionResult("tyt_sosyal", 15, 5))))
        assertEquals("tyt_sosyal", ExamSections.firstInvalid(ExamType.TYT, listOf(SectionResult("tyt_sosyal", 15, 6))))
        assertEquals("ayt_fen", ExamSections.firstInvalid(ExamType.TYT, listOf(SectionResult("ayt_fen", 1, 0))))
    }

    @Test
    fun templates() {
        assertEquals(120, ExamType.TYT.sections.sumOf { it.questionCount })
        assertEquals(160, ExamType.AYT.sections.sumOf { it.questionCount })
        assertEquals(80, ExamType.YDT.sections.sumOf { it.questionCount })
        assertEquals(ExamType.OTHER, ExamType.parse("???"))
    }
}
