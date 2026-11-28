package app.pwrflow.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/*
 * Brand colors from the PwR Flow logo: orange #E46C38, cream #FFF1E4, brown #281D1B.
 * The raw logo orange is too light for white button text (3.2:1), so the light theme uses a
 * deeper tone of the same hue for primary and the dark theme a lighter one (both >= 5.5:1).
 */
private val LightColors = lightColorScheme(
    primary = Color(0xFFA6461B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDBCC),
    onPrimaryContainer = Color(0xFF390C00),
    secondary = Color(0xFF77574A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDBCE),
    onSecondaryContainer = Color(0xFF2C160C),
    tertiary = Color(0xFF6B5E2F),
    onTertiary = Color.White,
    background = Color(0xFFFFF8F4),
    onBackground = Color(0xFF231917),
    surface = Color(0xFFFFF8F4),
    onSurface = Color(0xFF231917),
    surfaceVariant = Color(0xFFF5DED6),
    onSurfaceVariant = Color(0xFF53433E),
    surfaceContainer = Color(0xFFF8EBE4),
    surfaceContainerHigh = Color(0xFFF2E4DD),
    outline = Color(0xFF85736C),
    error = Color(0xFFBA1A1A),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFFB597),
    onPrimary = Color(0xFF5A1C00),
    primaryContainer = Color(0xFF833512),
    onPrimaryContainer = Color(0xFFFFDBCC),
    secondary = Color(0xFFE7BDAD),
    onSecondary = Color(0xFF442A1F),
    secondaryContainer = Color(0xFF5D4034),
    onSecondaryContainer = Color(0xFFFFDBCE),
    tertiary = Color(0xFFD7C68D),
    onTertiary = Color(0xFF3A3005),
    background = Color(0xFF1E1614),
    onBackground = Color(0xFFF1DFD9),
    surface = Color(0xFF1E1614),
    onSurface = Color(0xFFF1DFD9),
    surfaceVariant = Color(0xFF53433E),
    onSurfaceVariant = Color(0xFFD8C2BA),
    surfaceContainer = Color(0xFF2A1F1C),
    surfaceContainerHigh = Color(0xFF352925),
    outline = Color(0xFFA08D86),
    error = Color(0xFFFFB4AB),
)

/** Whether the app is currently drawn dark (follows the in-app theme choice, not only the system). */
val LocalDarkTheme = staticCompositionLocalOf { false }

@Composable
fun PwrFlowTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = Typography(),
            content = content,
        )
    }
}
