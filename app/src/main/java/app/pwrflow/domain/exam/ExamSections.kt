package app.pwrflow.domain.exam

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * Practice exam (deneme) templates.
 *
 * Sections follow the official test structure. Where a per-subject split is not published in an
 * official document (AYT tests, KPSS Genel Kültür) the section stays at the level of the whole test,
 * so no counts are guessed. [wrongPerCorrect]: how many wrong answers cancel one correct answer
 * (ÖSYM exams: 4, LGS: 3).
 */
enum class ExamType(val sections: List<ExamSection>, val wrongPerCorrect: Int = 4) {
    TYT(
        listOf(
            ExamSection("tyt_turkce", 40),
            ExamSection("tyt_sosyal", 20),
            ExamSection("tyt_matematik", 40),
            ExamSection("tyt_fen", 20),
        ),
    ),
    AYT(
        listOf(
            ExamSection("ayt_edebiyat_sosyal1", 40),
            ExamSection("ayt_sosyal2", 40),
            ExamSection("ayt_matematik", 40),
            ExamSection("ayt_fen", 40),
        ),
    ),
    YDT(listOf(ExamSection("ydt_dil", 80))),
    LGS(
        listOf(
            ExamSection("lgs_turkce", 20),
            ExamSection("lgs_inkilap", 10),
            ExamSection("lgs_din", 10),
            ExamSection("lgs_ingilizce", 10),
            ExamSection("lgs_matematik", 20),
            ExamSection("lgs_fen", 20),
        ),
        wrongPerCorrect = 3,
    ),
    KPSS(
        listOf(
            ExamSection("kpss_gy_turkce", 30),
            ExamSection("kpss_gy_matematik", 30),
            ExamSection("kpss_gk", 60),
        ),
    ),
    ALES(
        listOf(
            ExamSection("ales_sayisal", 50),
            ExamSection("ales_sozel", 50),
        ),
    ),
    OTHER(listOf(ExamSection("other_total", 200))),
    ;

    companion object {
        fun parse(value: String): ExamType = entries.firstOrNull { it.name == value } ?: OTHER
    }
}

data class ExamSection(val key: String, val questionCount: Int)

/** Answers for one section. Blank sections (not taken) are simply not stored. */
@Serializable
data class SectionResult(val key: String, val correct: Int, val wrong: Int) {
    /** Net score: [wrongPerCorrect] wrong answers cancel one correct answer (see [ExamType]). */
    fun net(wrongPerCorrect: Int): Double = correct - wrong.toDouble() / wrongPerCorrect

    fun net(type: ExamType): Double = net(type.wrongPerCorrect)
}

object ExamSections {
    private val json = Json { ignoreUnknownKeys = true }
    private val serializer = ListSerializer(SectionResult.serializer())

    fun encode(results: List<SectionResult>): String = json.encodeToString(serializer, results)

    fun decode(raw: String): List<SectionResult> = runCatching { json.decodeFromString(serializer, raw) }.getOrDefault(emptyList())

    fun totalNet(type: ExamType, results: List<SectionResult>): Double = results.sumOf { it.net(type) }

    /** Null if valid, otherwise the key of the first invalid section. */
    fun firstInvalid(type: ExamType, results: List<SectionResult>): String? {
        val limits = type.sections.associate { it.key to it.questionCount }
        return results.firstOrNull { r ->
            val max = limits[r.key] ?: return@firstOrNull true
            r.correct < 0 || r.wrong < 0 || r.correct + r.wrong > max
        }?.key
    }
}
