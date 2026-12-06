package id.kickoff.app.ui.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.kickoff.app.data.prefs.AppSettings
import id.kickoff.app.data.prefs.DarkMode
import id.kickoff.app.data.prefs.ThemeStyle

@Composable
fun resolveDark(mode: DarkMode): Boolean {
    val system = isSystemInDarkTheme()
    return when (mode) {
        DarkMode.SYSTEM -> system
        DarkMode.LIGHT -> false
        DarkMode.DARK -> true
    }
}

private val NeonDark = darkColorScheme(
    primary = Color(0xFF39FF14),
    onPrimary = Color(0xFF002200),
    primaryContainer = Color(0xFF0F3D0A),
    onPrimaryContainer = Color(0xFFB6FFA8),
    secondary = Color(0xFF00E5FF),
    onSecondary = Color(0xFF00363D),
    secondaryContainer = Color(0xFF004E57),
    onSecondaryContainer = Color(0xFF9CF0FF),
    tertiary = Color(0xFFFF2BD6),
    onTertiary = Color(0xFF3B0030),
    tertiaryContainer = Color(0xFF5A0F4B),
    onTertiaryContainer = Color(0xFFFFD6F5),
    background = Color(0xFF080D0B),
    onBackground = Color(0xFFE6FFF2),
    surface = Color(0xFF0E1612),
    onSurface = Color(0xFFE6FFF2),
    surfaceVariant = Color(0xFF1A2A23),
    onSurfaceVariant = Color(0xFFB7D2C4),
    outline = Color(0xFF3F6455),
    outlineVariant = Color(0xFF24382F),
    surfaceContainerLowest = Color(0xFF050907),
    surfaceContainerLow = Color(0xFF0C130F),
    surfaceContainer = Color(0xFF111B16),
    surfaceContainerHigh = Color(0xFF16231D),
    surfaceContainerHighest = Color(0xFF1C2D25),
    error = Color(0xFFFF5252),
    errorContainer = Color(0xFF5C1212),
    onErrorContainer = Color(0xFFFFDAD6),
)

private val NeonLight = lightColorScheme(
    primary = Color(0xFF008F39),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB7FFC9),
    onPrimaryContainer = Color(0xFF002A0F),
    secondary = Color(0xFF00788A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFB2F0FF),
    onSecondaryContainer = Color(0xFF001F26),
    tertiary = Color(0xFFB0008F),
    tertiaryContainer = Color(0xFFFFD6F5),
    onTertiaryContainer = Color(0xFF3B0030),
    background = Color(0xFFF4FFF8),
    onBackground = Color(0xFF0B1A12),
    surface = Color(0xFFF4FFF8),
    onSurface = Color(0xFF0B1A12),
    surfaceVariant = Color(0xFFD9EBE0),
    onSurfaceVariant = Color(0xFF3B4D43),
    outline = Color(0xFF6B8577),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFEAF8EF),
    surfaceContainer = Color(0xFFE3F3E9),
    surfaceContainerHigh = Color(0xFFDCEEE2),
    surfaceContainerHighest = Color(0xFFD5E9DB),
)

private val RetroDark = darkColorScheme(
    primary = Color(0xFFFFB000),
    onPrimary = Color(0xFF1A1000),
    primaryContainer = Color(0xFF3D2A00),
    onPrimaryContainer = Color(0xFFFFDEA0),
    secondary = Color(0xFFFF4B3E),
    onSecondary = Color(0xFF2B0000),
    secondaryContainer = Color(0xFF5C0F08),
    onSecondaryContainer = Color(0xFFFFDAD5),
    tertiary = Color(0xFF7CFC00),
    tertiaryContainer = Color(0xFF1F3D00),
    onTertiaryContainer = Color(0xFFD0FFA0),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFD27A),
    surface = Color(0xFF0B0A07),
    onSurface = Color(0xFFFFD27A),
    surfaceVariant = Color(0xFF1E1A10),
    onSurfaceVariant = Color(0xFFD9B66A),
    outline = Color(0xFF8A6A1F),
    outlineVariant = Color(0xFF3D3015),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF080703),
    surfaceContainer = Color(0xFF120F08),
    surfaceContainerHigh = Color(0xFF1A160C),
    surfaceContainerHighest = Color(0xFF241E10),
    error = Color(0xFFFF4B3E),
    errorContainer = Color(0xFF5C0F08),
    onErrorContainer = Color(0xFFFFDAD5),
)

private val RetroLight = lightColorScheme(
    primary = Color(0xFF8A5A00),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDEA0),
    onPrimaryContainer = Color(0xFF2B1A00),
    secondary = Color(0xFFB3261E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDAD5),
    onSecondaryContainer = Color(0xFF410002),
    tertiary = Color(0xFF3B6A00),
    tertiaryContainer = Color(0xFFD0FFA0),
    onTertiaryContainer = Color(0xFF102000),
    background = Color(0xFFF4EBD0),
    onBackground = Color(0xFF1B1400),
    surface = Color(0xFFFFF6DC),
    onSurface = Color(0xFF1B1400),
    surfaceVariant = Color(0xFFEADFBA),
    onSurfaceVariant = Color(0xFF4D4220),
    outline = Color(0xFF8A7A4A),
    surfaceContainerLowest = Color(0xFFFFFBEE),
    surfaceContainerLow = Color(0xFFF8EFD2),
    surfaceContainer = Color(0xFFF1E7C6),
    surfaceContainerHigh = Color(0xFFEBDFBA),
    surfaceContainerHighest = Color(0xFFE4D7AF),
)

fun schemeFor(style: ThemeStyle, dark: Boolean, context: Context): ColorScheme = when (style) {
    ThemeStyle.DYNAMIC -> if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    ThemeStyle.NEON -> if (dark) NeonDark else NeonLight
    ThemeStyle.RETRO -> if (dark) RetroDark else RetroLight
}

private fun Typography.expressive(mono: Boolean): Typography {
    val family = if (mono) FontFamily.Monospace else FontFamily.Default
    fun TextStyle.styled(weight: FontWeight) = copy(fontFamily = family, fontWeight = weight)
    return copy(
        displaySmall = displaySmall.styled(FontWeight.Black),
        headlineLarge = headlineLarge.styled(FontWeight.ExtraBold),
        headlineMedium = headlineMedium.styled(FontWeight.ExtraBold),
        headlineSmall = headlineSmall.styled(FontWeight.Bold),
        titleLarge = titleLarge.styled(FontWeight.ExtraBold),
        titleMedium = titleMedium.styled(FontWeight.Bold),
        titleSmall = titleSmall.styled(FontWeight.Bold),
        bodyLarge = bodyLarge.styled(FontWeight.Medium),
        bodyMedium = bodyMedium.styled(FontWeight.Normal),
        bodySmall = bodySmall.styled(FontWeight.Normal),
        labelLarge = labelLarge.styled(FontWeight.Bold),
        labelMedium = labelMedium.styled(FontWeight.Bold),
        labelSmall = labelSmall.styled(FontWeight.Bold),
    )
}

private val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(40.dp),
)

private val RetroShapes = Shapes(
    extraSmall = RoundedCornerShape(0.dp),
    small = RoundedCornerShape(2.dp),
    medium = RoundedCornerShape(4.dp),
    large = RoundedCornerShape(4.dp),
    extraLarge = RoundedCornerShape(6.dp),
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KickoffTheme(settings: AppSettings, content: @Composable () -> Unit) {
    val dark = resolveDark(settings.darkMode)
    val context = LocalContext.current
    val retro = settings.themeStyle == ThemeStyle.RETRO
    MaterialExpressiveTheme(
        colorScheme = schemeFor(settings.themeStyle, dark, context),
        motionScheme = MotionScheme.expressive(),
        shapes = if (retro) RetroShapes else ExpressiveShapes,
        typography = Typography().expressive(retro),
        content = content,
    )
}
