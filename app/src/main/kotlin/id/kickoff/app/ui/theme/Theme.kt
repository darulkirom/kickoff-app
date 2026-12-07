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

// Skema "Expressive" (lilac + kuning + pink); dipakai untuk ThemeStyle.NEON.
private val NeonDark = darkColorScheme(
    primary = Color(0xFFCDBDFF),
    onPrimary = Color(0xFF2D1B85),
    primaryContainer = Color(0xFF4328B0),
    onPrimaryContainer = Color(0xFFE4DBFF),
    secondary = Color(0xFFFFB0D0),
    onSecondary = Color(0xFF5C1038),
    secondaryContainer = Color(0xFF76264C),
    onSecondaryContainer = Color(0xFFFFD9E6),
    tertiary = Color(0xFFFFE27A),
    onTertiary = Color(0xFF3B2F00),
    tertiaryContainer = Color(0xFFFFE27A),
    onTertiaryContainer = Color(0xFF2B2200),
    background = Color(0xFF141218),
    onBackground = Color(0xFFE6E0EA),
    surface = Color(0xFF141218),
    onSurface = Color(0xFFE6E0EA),
    surfaceVariant = Color(0xFF49454F),
    onSurfaceVariant = Color(0xFFCAC4D0),
    outline = Color(0xFF948F99),
    outlineVariant = Color(0xFF49454F),
    surfaceContainerLowest = Color(0xFF0F0D13),
    surfaceContainerLow = Color(0xFF1D1B20),
    surfaceContainer = Color(0xFF211F26),
    surfaceContainerHigh = Color(0xFF2B2930),
    surfaceContainerHighest = Color(0xFF36343B),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

private val NeonLight = lightColorScheme(
    primary = Color(0xFF5B3FD6),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE4DBFF),
    onPrimaryContainer = Color(0xFF1B0A5C),
    secondary = Color(0xFF8F3A62),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFD9E6),
    onSecondaryContainer = Color(0xFF3A0A22),
    tertiary = Color(0xFF6B5600),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE27A),
    onTertiaryContainer = Color(0xFF2B2200),
    background = Color(0xFFFDF7FF),
    onBackground = Color(0xFF1D1A22),
    surface = Color(0xFFFDF7FF),
    onSurface = Color(0xFF1D1A22),
    surfaceVariant = Color(0xFFE7E0EC),
    onSurfaceVariant = Color(0xFF49454F),
    outline = Color(0xFF7A757F),
    outlineVariant = Color(0xFFCAC4D0),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7F2FA),
    surfaceContainer = Color(0xFFF3EDF7),
    surfaceContainerHigh = Color(0xFFEDE4FA),
    surfaceContainerHighest = Color(0xFFE6E0EA),
    error = Color(0xFFB3261E),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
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
