package app.pwrflow.domain.profile

import app.pwrflow.domain.exam.ExamType

/**
 * The student's class level or target exam. It decides the default subject list, which practice
 * exam types come first and the default name of the exam countdown.
 *
 * Levels without a central exam (grades 5-7, 9-10) are "school exam" levels: subjects follow the
 * school curriculum and the countdown is meant for a written exam (yazılı).
 */
enum class StudyLevel(
    val group: LevelGroup,
    val subjectKeys: List<String>,
    /** Exam types shown first in the practice exam editor; the first one is the default. */
    val examTypes: List<ExamType>,
    val defaultExamName: String,
) {
    GRADE_5(LevelGroup.MIDDLE, MIDDLE_SCHOOL, listOf(ExamType.OTHER), SCHOOL_EXAM),
    GRADE_6(LevelGroup.MIDDLE, MIDDLE_SCHOOL, listOf(ExamType.OTHER), SCHOOL_EXAM),
    GRADE_7(LevelGroup.MIDDLE, MIDDLE_SCHOOL, listOf(ExamType.OTHER), SCHOOL_EXAM),
    GRADE_8(LevelGroup.MIDDLE, LGS_SUBJECTS, listOf(ExamType.LGS, ExamType.OTHER), "LGS"),
    GRADE_9(LevelGroup.HIGH, HIGH_SCHOOL_9, listOf(ExamType.OTHER, ExamType.TYT), SCHOOL_EXAM),
    GRADE_10(LevelGroup.HIGH, HIGH_SCHOOL_10, listOf(ExamType.OTHER, ExamType.TYT), SCHOOL_EXAM),
    GRADE_11(LevelGroup.HIGH, YKS_SUBJECTS, listOf(ExamType.TYT, ExamType.AYT, ExamType.YDT, ExamType.OTHER), "YKS"),
    GRADE_12(LevelGroup.HIGH, YKS_SUBJECTS, listOf(ExamType.TYT, ExamType.AYT, ExamType.YDT, ExamType.OTHER), "YKS"),
    GRADUATE_YKS(LevelGroup.GRADUATE, YKS_SUBJECTS, listOf(ExamType.TYT, ExamType.AYT, ExamType.YDT, ExamType.OTHER), "YKS"),
    KPSS(LevelGroup.GRADUATE, KPSS_SUBJECTS, listOf(ExamType.KPSS, ExamType.OTHER), "KPSS"),
    ALES(LevelGroup.GRADUATE, ALES_SUBJECTS, listOf(ExamType.ALES, ExamType.OTHER), "ALES"),
    ;

    /** All exam types, with this level's own ones first. */
    val orderedExamTypes: List<ExamType> get() = examTypes + ExamType.entries.filter { it !in examTypes }

    companion object {
        /** Existing installs predate levels; they were built around YKS. */
        val LEGACY_DEFAULT = GRADUATE_YKS

        fun parse(value: String?): StudyLevel? = entries.firstOrNull { it.name == value }

        /** Every name a level uses as its default countdown name. */
        val defaultExamNames: Set<String> get() = entries.map { it.defaultExamName }.toSet()
    }
}

enum class LevelGroup { MIDDLE, HIGH, GRADUATE }

private const val SCHOOL_EXAM = "Yazılı"

private val MIDDLE_SCHOOL = listOf("turkce", "matematik", "fen", "sosyal", "din", "ingilizce")
private val LGS_SUBJECTS = listOf("turkce", "matematik", "fen", "inkilap", "din", "ingilizce")
private val HIGH_SCHOOL_9 = listOf("edebiyat", "matematik", "fizik", "kimya", "biyoloji", "tarih", "cografya", "din", "ingilizce")
private val HIGH_SCHOOL_10 = HIGH_SCHOOL_9 + "felsefe"
private val YKS_SUBJECTS = listOf(
    "turkce", "matematik", "geometri", "fizik", "kimya", "biyoloji",
    "tarih", "cografya", "felsefe", "din", "edebiyat", "yabanci_dil",
)
private val KPSS_SUBJECTS = listOf("turkce", "matematik", "geometri", "tarih", "cografya", "vatandaslik", "guncel")
private val ALES_SUBJECTS = listOf("matematik", "geometri", "turkce", "mantik")
