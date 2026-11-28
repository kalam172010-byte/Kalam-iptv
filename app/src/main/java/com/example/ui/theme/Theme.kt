package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class AppThemeMode(val key: String) {
    OBSIDIAN_NEON("obsidian_neon"),
    MIDNIGHT_CYAN("midnight_cyan"),
    TRUE_AMOLED("true_amoled");

    companion object {
        fun fromKey(key: String?): AppThemeMode =
            entries.firstOrNull { it.key == key } ?: OBSIDIAN_NEON
    }
}

@Immutable
data class KalamExtendedColors(
    val neonPurple: Color,
    val neonCyan: Color,
    val liveBadge: Color,
    val cardBorder: Color,
    val glassSurface: Color,
    val subtleText: Color
)

val LocalKalamColors = staticCompositionLocalOf {
    KalamExtendedColors(
        neonPurple = NeonPurple,
        neonCyan = NeonCyan,
        liveBadge = LiveRed,
        cardBorder = ObsidianOutline,
        glassSurface = ObsidianSurfaceHigh,
        subtleText = TextSecondary
    )
}

private val ObsidianNeonScheme = darkColorScheme(
    primary = NeonPurple,
    onPrimary = Color.White,
    primaryContainer = NeonPurpleDeep,
    onPrimaryContainer = NeonPurpleBright,
    secondary = NeonCyan,
    onSecondary = Color(0xFF03171F),
    secondaryContainer = NeonCyanDeep,
    onSecondaryContainer = NeonCyanBright,
    tertiary = NeonCyanBright,
    onTertiary = Color(0xFF041A21),
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceElevated,
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF1D243B),
    error = ErrorCoral,
    onError = Color(0xFF2B0710)
)

private val MidnightCyanScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = Color(0xFF03171F),
    primaryContainer = NeonCyanDeep,
    onPrimaryContainer = NeonCyanBright,
    secondary = NeonPurple,
    onSecondary = Color.White,
    secondaryContainer = NeonPurpleDeep,
    onSecondaryContainer = NeonPurpleBright,
    tertiary = NeonPurpleBright,
    onTertiary = Color.White,
    background = MidnightBg,
    onBackground = TextPrimary,
    surface = MidnightSurface,
    onSurface = TextPrimary,
    surfaceVariant = MidnightSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = MidnightBg,
    surfaceContainerLow = MidnightSurface,
    surfaceContainer = MidnightSurfaceHigh,
    surfaceContainerHigh = Color(0xFF1A2D4D),
    outline = MidnightOutline,
    outlineVariant = Color(0xFF162640),
    error = ErrorCoral,
    onError = Color(0xFF2B0710)
)

private val TrueAmoledScheme = darkColorScheme(
    primary = NeonPurpleBright,
    onPrimary = Color(0xFF16042B),
    primaryContainer = Color(0xFF31105E),
    onPrimaryContainer = Color(0xFFE9D5FF),
    secondary = NeonCyanBright,
    onSecondary = Color(0xFF021A21),
    secondaryContainer = Color(0xFF082E3D),
    onSecondaryContainer = Color(0xFFA5F3FC),
    tertiary = NeonCyan,
    onTertiary = Color(0xFF021A21),
    background = AmoledBg,
    onBackground = TextPrimary,
    surface = AmoledSurface,
    onSurface = TextPrimary,
    surfaceVariant = AmoledSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = AmoledBg,
    surfaceContainerLow = AmoledSurface,
    surfaceContainer = AmoledSurfaceHigh,
    surfaceContainerHigh = Color(0xFF1C2233),
    outline = AmoledOutline,
    outlineVariant = Color(0xFF181C2B),
    error = ErrorCoral,
    onError = Color(0xFF2B0710)
)

private val KalamShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KalamIptvTheme(
    themeMode: AppThemeMode = AppThemeMode.OBSIDIAN_NEON,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeMode) {
        AppThemeMode.OBSIDIAN_NEON -> ObsidianNeonScheme
        AppThemeMode.MIDNIGHT_CYAN -> MidnightCyanScheme
        AppThemeMode.TRUE_AMOLED -> TrueAmoledScheme
    }

    val extendedColors = when (themeMode) {
        AppThemeMode.OBSIDIAN_NEON -> KalamExtendedColors(
            neonPurple = NeonPurple,
            neonCyan = NeonCyan,
            liveBadge = LiveRed,
            cardBorder = ObsidianOutline,
            glassSurface = ObsidianSurfaceHigh,
            subtleText = TextSecondary
        )
        AppThemeMode.MIDNIGHT_CYAN -> KalamExtendedColors(
            neonPurple = NeonPurpleBright,
            neonCyan = NeonCyanBright,
            liveBadge = LiveRed,
            cardBorder = MidnightOutline,
            glassSurface = MidnightSurfaceHigh,
            subtleText = TextSecondary
        )
        AppThemeMode.TRUE_AMOLED -> KalamExtendedColors(
            neonPurple = NeonPurpleBright,
            neonCyan = NeonCyanBright,
            liveBadge = LiveRed,
            cardBorder = AmoledOutline,
            glassSurface = AmoledSurfaceHigh,
            subtleText = TextSecondary
        )
    }

    CompositionLocalProvider(LocalKalamColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KalamTypography,
            shapes = KalamShapes,
            content = content
        )
    }
}
