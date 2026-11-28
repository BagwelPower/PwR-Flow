package app.pwrflow.domain.export

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * CSV that opens cleanly in Excel and Google Sheets. Where the decimal separator is a comma (e.g.
 * Turkish), Excel expects ';' between fields, so the format follows the locale.
 */
data class CsvFormat(val separator: Char, val decimalComma: Boolean) {
    companion object {
        fun forLocale(locale: Locale): CsvFormat {
            val comma = java.text.DecimalFormatSymbols.getInstance(locale).decimalSeparator == ','
            return CsvFormat(if (comma) ';' else ',', comma)
        }
    }
}

/** A cell: user text is protected against spreadsheet formula injection, numbers are written as is. */
sealed interface Cell {
    data class Text(val value: String) : Cell
    data class Number(val value: String) : Cell
}

object Csv {
    /** UTF-8 byte order mark, so Excel shows Turkish letters correctly. */
    const val BOM = "\uFEFF"

    fun text(value: String?): Cell = Cell.Text(value.orEmpty())
    fun int(value: Long): Cell = Cell.Number(value.toString())
    fun decimal(value: Double, format: CsvFormat): Cell {
        val s = String.format(Locale.ROOT, "%.2f", value).trimEnd('0').trimEnd('.')
        return Cell.Number(if (format.decimalComma) s.replace('.', ',') else s)
    }

    fun render(header: List<String>, rows: List<List<Cell>>, format: CsvFormat): String = buildString {
        append(BOM)
        appendLine(header.joinToString(format.separator.toString()) { escape(it, format) })
        rows.forEach { row ->
            appendLine(row.joinToString(format.separator.toString()) { cell ->
                when (cell) {
                    is Cell.Text -> escape(neutralize(cell.value), format)
                    is Cell.Number -> escape(cell.value, format)
                }
            })
        }
    }

    /** Text that starts like a formula would run in Excel; a leading apostrophe keeps it text. */
    private fun neutralize(value: String): String =
        if (value.isNotEmpty() && value[0] in "=+-@\t\r") "'$value" else value

    private fun escape(value: String, format: CsvFormat): String =
        if (value.any { it == format.separator || it == '"' || it == '\n' || it == '\r' }) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }
}

/** A session reduced to what the export needs. */
data class ExportSession(
    val startTime: Long,
    val endTime: Long,
    val actualSec: Long,
    val completed: Boolean,
    val manual: Boolean,
    val subject: String?,
    val task: String?,
)

/** One answered section of a practice exam. */
data class ExportExamSection(
    val date: LocalDate,
    val type: String,
    val name: String,
    val section: String,
    val correct: Int,
    val wrong: Int,
    val net: Double,
)

/** Localised words used in the files. */
data class CsvLabels(
    val sessionHeader: List<String>,
    val completed: String,
    val notCompleted: String,
    val timer: String,
    val manual: String,
    val dailyDate: String,
    val dailyTotal: String,
    val noSubject: String,
    val examHeader: List<String>,
)

object CsvExport {
    private val date = DateTimeFormatter.ISO_LOCAL_DATE
    private val time = DateTimeFormatter.ofPattern("HH:mm")

    private fun minutes(sec: Long) = (sec + 30) / 60

    /** One row per session, oldest first. */
    fun sessions(sessions: List<ExportSession>, zone: ZoneId, labels: CsvLabels, format: CsvFormat): String =
        Csv.render(
            labels.sessionHeader,
            sessions.sortedBy { it.startTime }.map { s ->
                val start = Instant.ofEpochMilli(s.startTime).atZone(zone)
                val end = Instant.ofEpochMilli(s.endTime).atZone(zone)
                listOf(
                    Csv.text(date.format(start)),
                    Csv.text(time.format(start)),
                    Csv.text(time.format(end)),
                    Csv.int(minutes(s.actualSec)),
                    Csv.text(s.subject),
                    Csv.text(s.task),
                    Csv.text(if (s.completed) labels.completed else labels.notCompleted),
                    Csv.text(if (s.manual) labels.manual else labels.timer),
                )
            },
            format,
        )

    /** One row per studied day: total minutes and one column per subject (by session start day). */
    fun daily(sessions: List<ExportSession>, subjectOrder: List<String>, zone: ZoneId, labels: CsvLabels, format: CsvFormat): String {
        val byDay = sessions.groupBy { Instant.ofEpochMilli(it.startTime).atZone(zone).toLocalDate() }.toSortedMap()
        val used = sessions.mapNotNull { it.subject }.toSet()
        val columns = subjectOrder.filter { it in used } + (used - subjectOrder.toSet()).sorted()
        val hasNoSubject = sessions.any { it.subject == null }
        val header = listOf(labels.dailyDate, labels.dailyTotal) + columns + if (hasNoSubject) listOf(labels.noSubject) else emptyList()
        val rows = byDay.map { (day, list) ->
            val perSubject = list.groupBy { it.subject }.mapValues { (_, v) -> minutes(v.sumOf { it.actualSec }) }
            listOf(Csv.text(date.format(day)), Csv.int(minutes(list.sumOf { it.actualSec })) ) +
                columns.map { Csv.int(perSubject[it] ?: 0) } +
                if (hasNoSubject) listOf(Csv.int(perSubject[null] ?: 0)) else emptyList()
        }
        return Csv.render(header, rows, format)
    }

    /** One row per exam section, ready for a pivot table. */
    fun exams(sections: List<ExportExamSection>, labels: CsvLabels, format: CsvFormat): String =
        Csv.render(
            labels.examHeader,
            sections.sortedWith(compareBy<ExportExamSection> { it.date }.thenBy { it.name }).map { s ->
                listOf(
                    Csv.text(date.format(s.date)),
                    Csv.text(s.type),
                    Csv.text(s.name),
                    Csv.text(s.section),
                    Csv.int(s.correct.toLong()),
                    Csv.int(s.wrong.toLong()),
                    Csv.decimal(s.net, format),
                )
            },
            format,
        )
}
