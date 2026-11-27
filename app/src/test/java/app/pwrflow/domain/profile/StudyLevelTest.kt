package app.pwrflow.domain.profile

import app.pwrflow.data.db.DefaultSubjects
import app.pwrflow.domain.exam.ExamType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyLevelTest {
    @Test
    fun everyLevelUsesKnownSubjectsWithoutDuplicates() {
        StudyLevel.entries.forEach { level ->
            assertTrue(level.name, level.subjectKeys.all { it in DefaultSubjects.names })
            assertEquals(level.name, level.subjectKeys.size, level.subjectKeys.toSet().size)
            assertEquals(ExamType.entries.toSet(), level.orderedExamTypes.toSet())
        }
    }

    @Test
    fun examLevels() {
        assertEquals(ExamType.LGS, StudyLevel.GRADE_8.examTypes.first())
        assertEquals("LGS", StudyLevel.GRADE_8.defaultExamName)
        assertTrue("inkilap" in StudyLevel.GRADE_8.subjectKeys)
        assertEquals(ExamType.TYT, StudyLevel.GRADE_12.examTypes.first())
        assertEquals(ExamType.KPSS, StudyLevel.KPSS.examTypes.first())
        assertEquals(ExamType.OTHER, StudyLevel.GRADE_6.examTypes.first())
    }

    @Test
    fun sharedSubjectsKeepOneId() {
        val g8 = DefaultSubjects.forLevel(StudyLevel.GRADE_8, 0).first { it.name == "Matematik" }
        val g12 = DefaultSubjects.forLevel(StudyLevel.GRADE_12, 0).first { it.name == "Matematik" }
        assertEquals(g8.id, g12.id)
        // The legacy seed is unchanged, so existing installs keep their subject ids.
        assertEquals(12, DefaultSubjects.create(0).size)
        assertEquals(DefaultSubjects.idFor("matematik"), DefaultSubjects.create(0)[1].id)
    }
}
