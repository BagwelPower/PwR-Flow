package app.pwrflow.data.export

import android.content.Context
import android.net.Uri
import app.pwrflow.R
import app.pwrflow.data.db.AppDatabase
import app.pwrflow.data.repo.ExamRepository
import app.pwrflow.domain.export.CsvExport
import app.pwrflow.domain.export.CsvFormat
import app.pwrflow.domain.export.CsvLabels
import app.pwrflow.domain.export.ExportExamSection
import app.pwrflow.domain.export.ExportSession
import app.pwrflow.ui.exams.sectionLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

/** What to put in the spreadsheet. */
enum class CsvKind(val filePrefix: String) {
    SESSIONS("pwrflow-seanslar"),
    DAILY("pwrflow-gunluk"),
    EXAMS("pwrflow-denemeler"),
}

/** Writes study data as CSV for Excel / Google Sheets, into a file the user picked. */
class CsvExporter(
    private val context: Context,
    private val db: AppDatabase,
    private val exams: ExamRepository,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
) {
    fun suggestedFileName(kind: CsvKind) = "${kind.filePrefix}-${LocalDate.now(zone())}.csv"

    suspend fun build(kind: CsvKind): String = withContext(Dispatchers.Default) {
        val res = context.resources
        val locale = res.configuration.locales[0] ?: Locale.getDefault()
        val format = CsvFormat.forLocale(locale)
        val labels = CsvLabels(
            sessionHeader = res.getStringArray(R.array.csv_session_header).toList(),
            completed = res.getString(R.string.csv_completed),
            notCompleted = res.getString(R.string.csv_not_completed),
            timer = res.getString(R.string.csv_timer),
            manual = res.getString(R.string.csv_manual),
            dailyDate = res.getString(R.string.csv_date),
            dailyTotal = res.getString(R.string.csv_total_minutes),
            noSubject = res.getString(R.string.csv_no_subject),
            examHeader = res.getStringArray(R.array.csv_exam_header).toList(),
        )
        when (kind) {
            CsvKind.SESSIONS, CsvKind.DAILY -> {
                val subjects = db.subjectDao().getAllIncludingDeleted()
                val subjectNames = subjects.associate { it.id to it.name }
                val tasks = db.taskDao().getAllIncludingDeleted().associate { it.id to it.title }
                val sessions = db.sessionDao().getAllIncludingDeleted().filter { it.deletedAt == null }.map {
                    ExportSession(it.startTime, it.endTime, it.actualDurationSec, it.completed, it.manual, it.subjectId?.let(subjectNames::get), it.taskId?.let(tasks::get))
                }
                if (kind == CsvKind.SESSIONS) {
                    CsvExport.sessions(sessions, zone(), labels, format)
                } else {
                    val order = subjects.filter { it.deletedAt == null }.sortedBy { it.sortOrder }.map { it.name }
                    CsvExport.daily(sessions, order, zone(), labels, format)
                }
            }
            CsvKind.EXAMS -> {
                val rows = exams.observeExams().first().flatMap { e ->
                    e.sections.map { s ->
                        ExportExamSection(
                            e.date, e.type.name, e.name, res.getString(sectionLabel(s.key)), s.correct, s.wrong, s.net(e.type),
                        )
                    }
                }
                CsvExport.exams(rows, labels, format)
            }
        }
    }

    suspend fun exportTo(uri: Uri, kind: CsvKind) {
        val text = build(kind)
        withContext(Dispatchers.IO) {
            val stream = context.contentResolver.openOutputStream(uri, "wt") ?: error("Cannot open $uri")
            stream.bufferedWriter(Charsets.UTF_8).use { it.write(text) }
        }
    }
}
