package app.pwrflow.domain.exam

import java.time.LocalDate

/** One practice exam reduced to what the analysis needs. */
data class ExamPoint(val date: LocalDate, val order: Long, val sections: List<SectionResult>)

/** How one section (e.g. TYT Matematik) has gone across the exams of a type. */
data class SectionStats(
    val key: String,
    val questionCount: Int,
    /** Exams that include this section. */
    val count: Int,
    val last: Double,
    /** Net in the exam before the last one; null with a single exam. */
    val previous: Double?,
    val average: Double,
    val best: Double,
) {
    val change: Double? get() = previous?.let { last - it }

    /** Average net as a share of the questions, 0..1; used to find the weakest section. */
    val successRate: Double get() = if (questionCount == 0) 0.0 else (average / questionCount).coerceIn(0.0, 1.0)
}

object ExamAnalysis {
    /** Per-section stats in the template's order; sections that were never answered are left out. */
    fun sections(type: ExamType, exams: List<ExamPoint>): List<SectionStats> {
        val chronological = exams.sortedWith(compareBy<ExamPoint> { it.date }.thenBy { it.order })
        return type.sections.mapNotNull { section ->
            val nets = chronological.mapNotNull { e -> e.sections.firstOrNull { it.key == section.key }?.net(type) }
            if (nets.isEmpty()) return@mapNotNull null
            SectionStats(
                key = section.key,
                questionCount = section.questionCount,
                count = nets.size,
                last = nets.last(),
                previous = nets.getOrNull(nets.size - 2),
                average = nets.average(),
                best = nets.max(),
            )
        }
    }

    /** Nets of one section over time (only exams that include it). */
    fun series(type: ExamType, key: String, exams: List<ExamPoint>): List<Pair<ExamPoint, Double>> =
        exams.sortedWith(compareBy<ExamPoint> { it.date }.thenBy { it.order })
            .mapNotNull { e -> e.sections.firstOrNull { it.key == key }?.let { e to it.net(type) } }

    /**
     * The section to work on: lowest average success rate. Only meaningful with two or more
     * sections, so returns null otherwise.
     */
    fun weakest(stats: List<SectionStats>): SectionStats? =
        stats.takeIf { it.size >= 2 }?.minByOrNull { it.successRate }
}
