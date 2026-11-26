package app.fokuskutusu.ui.stats

import android.content.res.Resources
import app.fokuskutusu.R
import app.fokuskutusu.domain.stats.Period
import app.fokuskutusu.domain.stats.StatsSummary
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

fun formatDuration(res: Resources, seconds: Long): String {
    val totalMin = seconds / 60
    val h = totalMin / 60
    val m = totalMin % 60
    return when {
        h > 0 && m > 0 -> res.getString(R.string.duration_hm, h, m)
        h > 0 -> res.getString(R.string.duration_h, h)
        else -> res.getString(R.string.duration_m, m)
    }
}

fun formatHourSlot(hour: Int): String = String.format(Locale.ROOT, "%02d:00–%02d:00", hour, (hour + 1) % 24)

fun periodLabel(summary: StatsSummary, locale: Locale): String {
    val start = summary.start
    val last = summary.endExclusive.minusDays(1)
    return when (summary.period) {
        Period.DAY -> DateTimeFormatter.ofPattern("d MMMM yyyy, EEEE", locale).format(start)
        Period.WEEK -> if (start.month == last.month) {
            "${start.dayOfMonth}–${DateTimeFormatter.ofPattern("d MMM yyyy", locale).format(last)}"
        } else {
            "${DateTimeFormatter.ofPattern("d MMM", locale).format(start)} – " +
                DateTimeFormatter.ofPattern("d MMM yyyy", locale).format(last)
        }
        Period.MONTH -> DateTimeFormatter.ofPattern("MMMM yyyy", locale).format(start)
            .replaceFirstChar { it.titlecase(locale) }
        Period.YEAR -> start.year.toString()
    }
}

/** Sparse axis labels for the bar chart. */
fun barAxisLabel(summary: StatsSummary, index: Int, locale: Locale): String? = when (summary.period) {
    Period.DAY -> if (index % 6 == 0) String.format(Locale.ROOT, "%02d", index) else null
    Period.WEEK -> summary.start.plusDays(index.toLong()).dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
    Period.MONTH -> if (index % 7 == 0) (index + 1).toString() else null
    Period.YEAR -> java.time.Month.of(index + 1).getDisplayName(TextStyle.SHORT, locale)
}

/** Name of a single bar, used in the tap tooltip. */
fun barName(summary: StatsSummary, index: Int, locale: Locale): String = when (summary.period) {
    Period.DAY -> formatHourSlot(index)
    Period.WEEK, Period.MONTH -> dayName(summary.start.plusDays(index.toLong()), locale)
    Period.YEAR -> java.time.Month.of(index + 1).getDisplayName(TextStyle.FULL, locale)
        .replaceFirstChar { it.titlecase(locale) }
}

fun dayName(date: LocalDate, locale: Locale): String =
    DateTimeFormatter.ofPattern("d MMMM, EEEE", locale).format(date)
