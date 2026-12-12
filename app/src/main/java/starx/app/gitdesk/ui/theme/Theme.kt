package starx.app.gitdesk.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import starx.app.gitdesk.domain.model.LiquidGlassMode
import starx.app.gitdesk.domain.model.LiquidGlassStyle
import starx.app.gitdesk.domain.model.ThemeMode
import starx.app.gitdesk.domain.model.ThemeStyle

val LocalIsMiuixStyle = compositionLocalOf { true }
val LocalIsDarkTheme = compositionLocalOf { false }
val LocalLiquidGlassMode = compositionLocalOf { LiquidGlassMode.LIQUID }
val LocalLiquidGlassStyle = compositionLocalOf { LiquidGlassStyle.BALANCED }
val LocalFloatingBottomBarPadding = compositionLocalOf { 0.dp }

private val DarkColorScheme = darkColorScheme(
    primary = GitHubBlueLight,
    secondary = GitHubGreenLight,
    background = GitHubDarkBg,
    surface = GitHubDarkSurface,
    surfaceVariant = GitHubDarkSurfaceVariant,
    onPrimary = Color.Black,
    onBackground = Color(0xFFE6EDF3),
    onSurface = Color(0xFFE6EDF3)
)

private val LightColorScheme = lightColorScheme(
    primary = GitHubBlue,
    secondary = GitHubGreen,
    background = GitHubLightBg,
    surface = Color.White,
    onPrimary = Color.White,
    onBackground = Color(0xFF1F2328),
    onSurface = Color(0xFF1F2328)
)

private val MiuixLightColorScheme = lightColorScheme(
    primary = Color(0xFF3482FF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE5F0FF),
    onPrimaryContainer = Color(0xFF003B99),
    secondary = Color(0xFF3482FF),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE5F0FF),
    onSecondaryContainer = Color(0xFF0052CC),
    tertiary = Color(0xFF26B36B),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE3F7EC),
    onTertiaryContainer = Color(0xFF0A5C32),
    background = Color(0xFFF7F7F7),
    onBackground = Color(0xFF1A1A1A),
    surface = Color(0xFFF7F7F7),
    onSurface = Color(0xFF1A1A1A),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFEDEDED),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFEBEBEB),
    onSurfaceVariant = Color(0xFF666666),
    outline = Color(0xFFD9D9D9),
    outlineVariant = Color(0xFFEEEEEE),
    error = Color(0xFFE53935),
    onError = Color.White
)

private val MiuixDarkColorScheme = darkColorScheme(
    primary = Color(0xFF4A90FF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF183666),
    onPrimaryContainer = Color(0xFFD6E6FF),
    secondary = Color(0xFF4A90FF),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF1C355E),
    onSecondaryContainer = Color(0xFF9AC2FF),
    tertiary = Color(0xFF36C97D),
    onTertiary = Color.Black,
    tertiaryContainer = Color(0xFF123D27),
    onTertiaryContainer = Color(0xFF9BF0C2),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF2F2F2),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFF2F2F2),
    surfaceBright = Color(0xFF2C2C2E),
    surfaceDim = Color(0xFF000000),
    surfaceContainerLowest = Color(0xFF121214),
    surfaceContainerLow = Color(0xFF1C1C1E),
    surfaceContainer = Color(0xFF141416),
    surfaceContainerHigh = Color(0xFF1C1C1E),
    surfaceContainerHighest = Color(0xFF1C1C1E),
    surfaceVariant = Color(0xFF2C2C2E),
    onSurfaceVariant = Color(0xFF9E9EA4),
    outline = Color(0xFF3A3A3C),
    outlineVariant = Color(0xFF2C2C2E),
    error = Color(0xFFFF5252),
    onError = Color.Black
)

private val MiuixShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private val DefaultShapes = Shapes()

@Composable
fun GitDeskTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    themeStyle: ThemeStyle = ThemeStyle.MIUIX,
    dynamicColor: Boolean = true,
    liquidGlassMode: LiquidGlassMode = LiquidGlassMode.LIQUID,
    liquidGlassStyle: LiquidGlassStyle = LiquidGlassStyle.BALANCED,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val isMiuix = themeStyle == ThemeStyle.MIUIX

    val colorScheme = when {
        isMiuix -> {
            if (darkTheme) MiuixDarkColorScheme else MiuixLightColorScheme
        }
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val shapes = if (isMiuix) MiuixShapes else DefaultShapes

    CompositionLocalProvider(
        LocalIsMiuixStyle provides isMiuix,
        LocalIsDarkTheme provides darkTheme,
        LocalLiquidGlassMode provides liquidGlassMode,
        LocalLiquidGlassStyle provides liquidGlassStyle
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = shapes,
            content = content
        )
    }
}
