package app.pwrflow.domain.goal

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

enum class BackupFrequency(val days: Int) { DAILY(1), WEEKLY(7) }

/** Rules for automatic backups; pure so they can be unit tested. */
object AutoBackupPolicy {
    const val PREFIX = "pwrflow-auto-"
    const val KEEP = 5

    /** An hour of slack so a nightly alarm a bit early still counts as "a day later". */
    private const val SLACK_MS = 60 * 60 * 1000L

    fun isDue(lastSuccessAt: Long?, now: Long, frequency: BackupFrequency): Boolean =
        lastSuccessAt == null || now - lastSuccessAt >= frequency.days * 86_400_000L - SLACK_MS

    /** Sortable file name, e.g. pwrflow-auto-2026-11-28-0330.json. */
    fun fileName(now: Long, zone: ZoneId): String =
        PREFIX + DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmm").format(Instant.ofEpochMilli(now).atZone(zone)) + ".json"

    /** Our own automatic backups beyond the newest [KEEP]; other files in the folder are never touched. */
    fun toDelete(names: List<String>): List<String> =
        names.filter { it.startsWith(PREFIX) && it.endsWith(".json") }
            .sortedDescending()
            .drop(KEEP)
}
