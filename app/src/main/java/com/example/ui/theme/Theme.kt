package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ForgeDarkColorScheme = darkColorScheme(
    primary = PcbEmerald,
    onPrimary = Color(0xFF042218),
    primaryContainer = PcbEmeraldDark,
    onPrimaryContainer = PcbEmeraldBright,
    secondary = TraceCyan,
    onSecondary = Color(0xFF062030),
    secondaryContainer = TraceCyanMuted,
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = CopperAmber,
    onTertiary = Color(0xFF2B1700),
    tertiaryContainer = Color(0xFF452400),
    onTertiaryContainer = Color(0xFFFDE68A),
    background = ForgeBgDeep,
    onBackground = InkPrimary,
    surface = ForgeSurface,
    onSurface = InkPrimary,
    surfaceVariant = ForgeSurfaceElevated,
    onSurfaceVariant = InkSecondary,
    outline = ForgeSurfaceBorder,
    outlineVariant = Color(0xFF1E293B),
    error = SignalRose,
    onError = Color.White,
    errorContainer = Color(0xFF4C0519),
    onErrorContainer = Color(0xFFFECDD3)
)

private val ForgeLightColorScheme = lightColorScheme(
    primary = Color(0xFF059669),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = Color(0xFFD97706),
    onTertiary = Color.White,
    background = LightBg,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightInkSecondary,
    outline = Color(0xFFCBD5E1),
    error = Color(0xFFE11D48),
    onError = Color.White
)

val CircuitForgeShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun CircuitForgeTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) ForgeDarkColorScheme else ForgeLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = CircuitForgeTypography,
        shapes = CircuitForgeShapes,
        content = content
    )
}
