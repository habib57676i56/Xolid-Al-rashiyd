package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class KhutabExtendedColors(
    val glassFill: Color,
    val glassFillStrong: Color,
    val glassBorder: Color,
    val goldAccent: Color,
    val goldSoft: Color,
    val verifiedBadge: Color,
    val aiDraftBadge: Color,
    val heroGradientStart: Color,
    val heroGradientEnd: Color,
    val isDark: Boolean
)

private val DarkExtendedColors = KhutabExtendedColors(
    glassFill = Color(0xBF0E231B),
    glassFillStrong = Color(0xE0132E23),
    glassBorder = Color(0x4DD4AF37),
    goldAccent = GoldPrimary,
    goldSoft = GoldLight,
    verifiedBadge = VerifiedGreen,
    aiDraftBadge = AiAmber,
    heroGradientStart = DeepEmerald,
    heroGradientEnd = MidnightBlack,
    isDark = true
)

private val LightExtendedColors = KhutabExtendedColors(
    glassFill = Color(0xE6FFFFFF),
    glassFillStrong = Color(0xFFF5F1E6),
    glassBorder = Color(0x4D9F7D18),
    goldAccent = GoldDark,
    goldSoft = GoldPrimary,
    verifiedBadge = EmeraldPrimary,
    aiDraftBadge = Color(0xFFB57B10),
    heroGradientStart = DeepEmerald,
    heroGradientEnd = Color(0xFF14523B),
    isDark = false
)

val LocalKhutabColors = staticCompositionLocalOf { DarkExtendedColors }

private val KhutabDarkColorScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = MidnightBlack,
    primaryContainer = DeepEmerald,
    onPrimaryContainer = GoldLight,
    secondary = EmeraldBright,
    onSecondary = MidnightBlack,
    secondaryContainer = EmeraldSurfaceElevated,
    onSecondaryContainer = PearlWhite,
    tertiary = GoldLight,
    onTertiary = MidnightBlack,
    background = MidnightBlack,
    onBackground = PearlWhite,
    surface = ObsidianEmerald,
    onSurface = PearlWhite,
    surfaceVariant = EmeraldSurface,
    onSurfaceVariant = SilverMist,
    outline = Color(0x4D396152),
    error = AlertCrimson,
    onError = PearlWhite
)

private val KhutabLightColorScheme = lightColorScheme(
    primary = DeepEmerald,
    onPrimary = IvorySurface,
    primaryContainer = Color(0xFFD2EBE0),
    onPrimaryContainer = DeepForestText,
    secondary = GoldDark,
    onSecondary = IvorySurface,
    secondaryContainer = WarmSandSurface,
    onSecondaryContainer = DeepForestText,
    tertiary = EmeraldPrimary,
    onTertiary = IvorySurface,
    background = ParchmentBackground,
    onBackground = DeepForestText,
    surface = IvorySurface,
    onSurface = DeepForestText,
    surfaceVariant = WarmSandSurface,
    onSurfaceVariant = MutedSlateText,
    outline = Color(0x4D8FA89B),
    error = AlertCrimson,
    onError = IvorySurface
)

val KhutabShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun KhutabTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) KhutabDarkColorScheme else KhutabLightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalKhutabColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KhutabTypography,
            shapes = KhutabShapes,
            content = content
        )
    }
}
