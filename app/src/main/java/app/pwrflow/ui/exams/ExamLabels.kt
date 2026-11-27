package app.pwrflow.ui.exams

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.pwrflow.R
import app.pwrflow.domain.exam.ExamType
import java.text.NumberFormat

@StringRes
fun sectionLabel(key: String): Int = when (key) {
    "tyt_turkce" -> R.string.exam_tyt_turkce
    "tyt_sosyal" -> R.string.exam_tyt_sosyal
    "tyt_matematik" -> R.string.exam_tyt_matematik
    "tyt_fen" -> R.string.exam_tyt_fen
    "ayt_edebiyat_sosyal1" -> R.string.exam_ayt_edebiyat_sosyal1
    "ayt_sosyal2" -> R.string.exam_ayt_sosyal2
    "ayt_matematik" -> R.string.exam_ayt_matematik
    "ayt_fen" -> R.string.exam_ayt_fen
    "ydt_dil" -> R.string.exam_ydt_dil
    "lgs_turkce" -> R.string.exam_lgs_turkce
    "lgs_inkilap" -> R.string.exam_lgs_inkilap
    "lgs_din" -> R.string.exam_lgs_din
    "lgs_ingilizce" -> R.string.exam_lgs_ingilizce
    "lgs_matematik" -> R.string.exam_lgs_matematik
    "lgs_fen" -> R.string.exam_lgs_fen
    "kpss_gy_turkce" -> R.string.exam_kpss_gy_turkce
    "kpss_gy_matematik" -> R.string.exam_kpss_gy_matematik
    "kpss_gk" -> R.string.exam_kpss_gk
    "ales_sayisal" -> R.string.exam_ales_sayisal
    "ales_sozel" -> R.string.exam_ales_sozel
    else -> R.string.exam_other_total
}

@Composable
fun typeLabel(type: ExamType): String = when (type) {
    ExamType.OTHER -> stringResource(R.string.exam_type_other)
    else -> type.name
}

/** Nets have quarter steps (e.g. 72.25); show up to two decimals in the user's locale. */
fun formatNet(value: Double): String = NumberFormat.getNumberInstance().apply {
    minimumFractionDigits = 0
    maximumFractionDigits = 2
}.format(value)
