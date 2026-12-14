package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = NeonBlue,
    onPrimary = InkObsidian,
    primaryContainer = Color(0xFF163A59),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = NeonAmber,
    onSecondary = InkObsidian,
    secondaryContainer = Color(0xFF452B08),
    onSecondaryContainer = Color(0xFFFEF3C7),
    tertiary = NeonEmerald,
    onTertiary = InkObsidian,
    background = DarkScaffoldBg,
    onBackground = InkPrimary,
    surface = DarkSurfaceHeader,
    onSurface = InkPrimary,
    surfaceVariant = DarkSurfaceCard,
    onSurfaceVariant = Color(0xFFCBD5E1),
    surfaceContainerLow = DarkSurfaceCard,
    surfaceContainer = SurfaceLevel2,
    surfaceContainerHigh = SurfaceLevel3,
    outline = HairlineSubtle,
    outlineVariant = HairlineSubtle
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content
    )
}
