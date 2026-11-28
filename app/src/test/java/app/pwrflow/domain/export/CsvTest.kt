package app.pwrflow.domain.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

class CsvTest {
    private val zone = ZoneId.of("Europe/Istanbul")
    private val tr = CsvFormat.forLocale(Locale.forLanguageTag("tr-TR"))
    private val en = CsvFormat.forLocale(Locale.US)
    private val labels = CsvLabels(
        sessionHeader = listOf("Tarih", "Başlangıç", "Bitiş", "Süre (dk)", "Ders", "Görev", "Durum", "Kaynak"),
        completed = "Tamamlandı", notCompleted = "Yarım", timer = "Sayaç", manual = "Elle",
        dailyDate = "Tarih", dailyTotal = "Toplam (dk)", noSubject = "Derssiz",
        examHeader = listOf("Tarih", "Tür", "Deneme", "Bölüm", "Doğru", "Yanlış", "Net"),
    )

    private fun at(day: LocalDate, h: Int, m: Int = 0) = day.atTime(h, m).atZone(zone).toInstant().toEpochMilli()
    private val d1 = LocalDate.of(2026, 11, 23)

    @Test
    fun separatorFollowsTheLocale() {
        assertEquals(';', tr.separator)
        assertTrue(tr.decimalComma)
        assertEquals(',', en.separator)
    }

    @Test
    fun sessionsAreEscapedAndFormulaSafe() {
        val s = listOf(
            ExportSession(at(d1, 14), at(d1, 14, 25), 1490, true, false, "Matematik", "=HYPERLINK(\"x\")"),
            ExportSession(at(d1, 9), at(d1, 9, 40), 2400, false, true, null, "Demo; \"tırnak\""),
        )
        val lines = CsvExport.sessions(s, zone, labels, tr).removePrefix(Csv.BOM).lines()
        assertEquals("Tarih;Başlangıç;Bitiş;Süre (dk);Ders;Görev;Durum;Kaynak", lines[0])
        assertEquals("2026-11-23;09:00;09:40;40;;\"Demo; \"\"tırnak\"\"\";Yarım;Elle", lines[1])
        assertEquals("2026-11-23;14:00;14:25;25;Matematik;\"'=HYPERLINK(\"\"x\"\")\";Tamamlandı;Sayaç", lines[2])
        assertTrue(CsvExport.sessions(s, zone, labels, tr).startsWith(Csv.BOM))
    }

    @Test
    fun dailyHasOneColumnPerSubject() {
        val s = listOf(
            ExportSession(at(d1, 9), at(d1, 10), 3600, true, false, "Fizik", null),
            ExportSession(at(d1, 11), at(d1, 11, 30), 1800, true, false, "Matematik", null),
            ExportSession(at(d1.plusDays(1), 9), at(d1.plusDays(1), 9, 20), 1200, true, false, null, null),
        )
        val lines = CsvExport.daily(s, listOf("Matematik", "Fizik", "Kimya"), zone, labels, en).removePrefix(Csv.BOM).lines()
        assertEquals("Tarih,Toplam (dk),Matematik,Fizik,Derssiz", lines[0])
        assertEquals("2026-11-23,90,30,60,0", lines[1])
        assertEquals("2026-11-24,20,0,0,20", lines[2])
    }

    @Test
    fun examNetsUseTheLocaleDecimal() {
        val rows = listOf(ExportExamSection(d1, "TYT", "Demo 1", "Türkçe", 33, 3, 32.25))
        assertEquals("2026-11-23;TYT;Demo 1;Türkçe;33;3;32,25", CsvExport.exams(rows, labels, tr).removePrefix(Csv.BOM).lines()[1])
        assertEquals("2026-11-23,TYT,Demo 1,Türkçe,33,3,32.25", CsvExport.exams(rows, labels, en).removePrefix(Csv.BOM).lines()[1])
        assertEquals("-1,5", Csv.render(listOf("x"), listOf(listOf(Csv.decimal(-1.5, tr))), tr).removePrefix(Csv.BOM).lines()[1])
        assertEquals("30", Csv.render(listOf("x"), listOf(listOf(Csv.decimal(30.0, tr))), tr).removePrefix(Csv.BOM).lines()[1])
    }
}
