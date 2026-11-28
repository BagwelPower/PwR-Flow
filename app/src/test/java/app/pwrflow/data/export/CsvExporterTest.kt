package app.pwrflow.data.export

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.pwrflow.data.db.AppDatabase
import app.pwrflow.data.db.FocusSessionEntity
import app.pwrflow.data.db.SubjectEntity
import app.pwrflow.data.repo.ExamRepository
import app.pwrflow.domain.exam.ExamType
import app.pwrflow.domain.exam.SectionResult
import app.pwrflow.domain.export.Csv
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "tr")
class CsvExporterTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    private val zone = ZoneId.of("Europe/Istanbul")
    private val day = LocalDate.of(2026, 11, 23)
    private fun at(h: Int) = day.atTime(h, 0).atZone(zone).toInstant().toEpochMilli()

    @After
    fun tearDown() = db.close()

    @Test
    fun exportsTurkishDailySessionsAndExams(): Unit = runBlocking {
        db.subjectDao().upsert(SubjectEntity("demo-mat", "Demo Matematik", 0, 0, 0))
        db.sessionDao().upsertAll(
            listOf(
                FocusSessionEntity("s1", at(9), at(10), 3600, 3600, 0, true, null, 0, 0, subjectId = "demo-mat"),
                FocusSessionEntity("s2", at(11), at(11) + 600_000, 1500, 600, 0, false, null, 0, 0, deletedAt = 5),
            ),
        )
        val exams = ExamRepository(db.examDao())
        exams.save(null, ExamType.TYT, "Demo TYT", day, listOf(SectionResult("tyt_turkce", 30, 4)))
        val exporter = CsvExporter(context, db, exams, zone = { zone })

        val daily = exporter.build(CsvKind.DAILY).removePrefix(Csv.BOM).lines()
        assertEquals("Tarih;Toplam (dk);Demo Matematik", daily[0])
        assertEquals("2026-11-23;60;60", daily[1])

        val sessions = exporter.build(CsvKind.SESSIONS).removePrefix(Csv.BOM).lines().filter { it.isNotEmpty() }
        assertEquals(2, sessions.size) // deleted session left out
        assertEquals("2026-11-23;09:00;10:00;60;Demo Matematik;;Tamamlandı;Sayaç", sessions[1])

        val examLines = exporter.build(CsvKind.EXAMS).removePrefix(Csv.BOM).lines()
        assertEquals("2026-11-23;TYT;Demo TYT;Türkçe;30;4;29", examLines[1])
        assertEquals("pwrflow-gunluk-" + LocalDate.now(zone) + ".csv", exporter.suggestedFileName(CsvKind.DAILY))
    }
}
