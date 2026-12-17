package mg.sitraka.fiangonana.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

private val LightColors = lightColorScheme(
    primary = Color(0xFF1546C8), onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE7FF), onPrimaryContainer = Color(0xFF0B1F5C),
    secondary = Color(0xFF9A6A00), onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE2A8), onSecondaryContainer = Color(0xFF2B1A00),
    tertiary = Color(0xFF00696F), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFB4EEF2), onTertiaryContainer = Color(0xFF002022),
    background = Color(0xFFF3F5FB), onBackground = Color(0xFF191B24),
    surface = Color(0xFFFFFFFF), onSurface = Color(0xFF191B24),
    surfaceVariant = Color(0xFFE2E6F3), onSurfaceVariant = Color(0xFF444857),
    outline = Color(0xFF747888), error = Color(0xFFBA1A1A), onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9DBBFF), onPrimary = Color(0xFF062A7A),
    primaryContainer = Color(0xFF1F3F96), onPrimaryContainer = Color(0xFFDCE4FF),
    secondary = Color(0xFFF2BE5C), onSecondary = Color(0xFF442B00),
    secondaryContainer = Color(0xFF644000), onSecondaryContainer = Color(0xFFFFE2A8),
    tertiary = Color(0xFF58D5DC), onTertiary = Color(0xFF00373B),
    tertiaryContainer = Color(0xFF004F54), onTertiaryContainer = Color(0xFFB4EEF2),
    background = Color(0xFF0D111F), onBackground = Color(0xFFE2E3EE),
    surface = Color(0xFF151A2C), onSurface = Color(0xFFE2E3EE),
    surfaceVariant = Color(0xFF2A2F44), onSurfaceVariant = Color(0xFFC3C7DA),
    outline = Color(0xFF8D91A5), error = Color(0xFFFFB4AB), onError = Color(0xFF690005)
)

private val AppTypography = Typography().copy(
    headlineMedium = TextStyle(fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 17.sp, lineHeight = 25.sp),
    bodyMedium = TextStyle(fontSize = 16.sp, lineHeight = 23.sp),
    labelLarge = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun AppTheme(themeMode: String, textScale: Float, content: @Composable () -> Unit) {
    val dark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val view = LocalView.current
    SideEffect {
        (view.context as? Activity)?.window?.let {
            WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = false
        }
    }
    val base = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(base.density, base.fontScale * textScale)) {
        MaterialTheme(
            colorScheme = if (dark) DarkColors else LightColors,
            typography = AppTypography,
            content = content
        )
    }
}

@Composable
fun isDark(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

@Composable
fun topBarColor(): Color = if (isDark()) Color(0xFF1A2550) else Color(0xFF1B3A8C)
