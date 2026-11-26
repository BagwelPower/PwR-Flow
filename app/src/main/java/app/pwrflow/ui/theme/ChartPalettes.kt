package app.pwrflow.ui.theme

import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import app.pwrflow.R

/**
 * A single-hue sequential palette used by every statistics chart (heat levels 1..4, light to dark
 * on light surfaces and dim to bright on dark surfaces) plus the share card background.
 */
data class ChartPalette(
    val key: String,
    @StringRes val nameRes: Int,
    val lightRamp: List<Color>,
    val darkRamp: List<Color>,
    val cardGradient: List<Color>,
) {
    /** Main mark color for bars. */
    fun barColor(dark: Boolean): Color = if (dark) darkRamp[2] else lightRamp[2]
    fun highlightColor(dark: Boolean): Color = if (dark) darkRamp[3] else lightRamp[3]
    fun ramp(dark: Boolean): List<Color> = if (dark) darkRamp else lightRamp
}

object ChartPalettes {
    /** Brand palette: the logo orange on the logo brown. Default theme. */
    val Flow = ChartPalette(
        key = "flow",
        nameRes = R.string.palette_flow,
        lightRamp = listOf(Color(0xFFFFD9C7), Color(0xFFF4A27D), Color(0xFFD45E2C), Color(0xFFA6461B)),
        darkRamp = listOf(Color(0xFF55271A), Color(0xFF8E3B18), Color(0xFFE46C38), Color(0xFFFFB597)),
        cardGradient = listOf(Color(0xFF140D0C), Color(0xFF281D1B), Color(0xFF4A2A1F)),
    )
    val Ocean = ChartPalette(
        key = "ocean",
        nameRes = R.string.palette_ocean,
        lightRamp = listOf(Color(0xFFC6DBEF), Color(0xFF8DB8E0), Color(0xFF3F84C6), Color(0xFF1A4F86)),
        darkRamp = listOf(Color(0xFF1F3D5C), Color(0xFF2F6294), Color(0xFF4F92D1), Color(0xFF9CCBF5)),
        cardGradient = listOf(Color(0xFF071A33), Color(0xFF123A66), Color(0xFF1E5A8A)),
    )
    val Forest = ChartPalette(
        key = "forest",
        nameRes = R.string.palette_forest,
        lightRamp = listOf(Color(0xFFC7E9C0), Color(0xFF86C98A), Color(0xFF38955A), Color(0xFF175E34)),
        darkRamp = listOf(Color(0xFF1A4029), Color(0xFF25693F), Color(0xFF41A063), Color(0xFF8BDBA5)),
        cardGradient = listOf(Color(0xFF05200F), Color(0xFF0F3D22), Color(0xFF1B6B3A)),
    )
    val Sunset = ChartPalette(
        key = "sunset",
        nameRes = R.string.palette_sunset,
        lightRamp = listOf(Color(0xFFFDD9B5), Color(0xFFF8A866), Color(0xFFDD6A24), Color(0xFF9C3F0E)),
        darkRamp = listOf(Color(0xFF4D2511), Color(0xFF833F16), Color(0xFFC9661F), Color(0xFFF8AC6A)),
        cardGradient = listOf(Color(0xFF2A0C05), Color(0xFF7A2A0C), Color(0xFFC2410C)),
    )
    val Lavender = ChartPalette(
        key = "lavender",
        nameRes = R.string.palette_lavender,
        lightRamp = listOf(Color(0xFFDCD3F2), Color(0xFFB3A1E3), Color(0xFF7A5CC6), Color(0xFF4C3494)),
        darkRamp = listOf(Color(0xFF2D2354), Color(0xFF48388F), Color(0xFF765CC8), Color(0xFFB6A4F3)),
        cardGradient = listOf(Color(0xFF120A2E), Color(0xFF2E1F66), Color(0xFF5B3FB0)),
    )
    val Rose = ChartPalette(
        key = "rose",
        nameRes = R.string.palette_rose,
        lightRamp = listOf(Color(0xFFF8CFDA), Color(0xFFEE95AD), Color(0xFFCF4E75), Color(0xFF93244A)),
        darkRamp = listOf(Color(0xFF47182B), Color(0xFF782742), Color(0xFFBC4A6E), Color(0xFFF197B3)),
        cardGradient = listOf(Color(0xFF2A0614), Color(0xFF66183A), Color(0xFF9E2A50)),
    )

    val all = listOf(Flow, Ocean, Forest, Sunset, Lavender, Rose)

    fun byKey(key: String?): ChartPalette = all.firstOrNull { it.key == key } ?: Flow
}

@Composable
fun isDark(): Boolean = isSystemInDarkTheme()
