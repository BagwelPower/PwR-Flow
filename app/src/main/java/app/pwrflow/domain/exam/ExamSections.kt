package app.pwrflow.domain.exam

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * Practice exam (deneme) templates. Sections follow the ÖSYM test structure; AYT is kept at the
 * level of its four 40-question tests so no per-subject counts are guessed.
 */
enum class ExamType(val sections: List<ExamSection>) {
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
    /** ÖSYM rule: four wrong answers cancel one correct answer. */
    val net: Double get() = correct - wrong / 4.0
}

object ExamSections {
    private val json = Json { ignoreUnknownKeys = true }
    private val serializer = ListSerializer(SectionResult.serializer())

    fun encode(results: List<SectionResult>): String = json.encodeToString(serializer, results)

    fun decode(raw: String): List<SectionResult> = runCatching { json.decodeFromString(serializer, raw) }.getOrDefault(emptyList())

    fun totalNet(results: List<SectionResult>): Double = results.sumOf { it.net }

    /** Null if valid, otherwise the key of the first invalid section. */
    fun firstInvalid(type: ExamType, results: List<SectionResult>): String? {
        val limits = type.sections.associate { it.key to it.questionCount }
        return results.firstOrNull { r ->
            val max = limits[r.key] ?: return@firstOrNull true
            r.correct < 0 || r.wrong < 0 || r.correct + r.wrong > max
        }?.key
    }
}
