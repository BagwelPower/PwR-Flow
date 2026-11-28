package app.pwrflow.domain.goal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class AutoBackupPolicyTest {
    private val day = 86_400_000L

    @Test
    fun due() {
        assertTrue(AutoBackupPolicy.isDue(null, 0, BackupFrequency.WEEKLY))
        assertFalse(AutoBackupPolicy.isDue(0, 6 * day, BackupFrequency.WEEKLY))
        assertTrue(AutoBackupPolicy.isDue(0, 7 * day, BackupFrequency.WEEKLY))
        assertTrue(AutoBackupPolicy.isDue(0, day - 30 * 60_000, BackupFrequency.DAILY)) // within slack
        assertFalse(AutoBackupPolicy.isDue(0, 12 * 3_600_000L, BackupFrequency.DAILY))
    }

    @Test
    fun fileNameIsSortable() {
        val zone = ZoneId.of("Europe/Istanbul")
        val t = LocalDateTime.of(2026, 11, 28, 3, 30).atZone(zone).toInstant().toEpochMilli()
        assertEquals("pwrflow-auto-2026-11-28-0330.json", AutoBackupPolicy.fileName(t, zone))
    }

    @Test
    fun keepsTheNewestFiveAndIgnoresOtherFiles() {
        val names = (1..8).map { "pwrflow-auto-2026-11-0$it-0330.json" } + listOf("notes.txt", "pwrflow-backup-2026-11-01.json")
        assertEquals(
            listOf("pwrflow-auto-2026-11-03-0330.json", "pwrflow-auto-2026-11-02-0330.json", "pwrflow-auto-2026-11-01-0330.json"),
            AutoBackupPolicy.toDelete(names),
        )
        assertEquals(emptyList<String>(), AutoBackupPolicy.toDelete(names.take(4)))
    }
}
