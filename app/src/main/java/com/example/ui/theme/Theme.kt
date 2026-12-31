package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val VbeatDarkColorScheme = darkColorScheme(
    primary = VbeatEmerald,
    onPrimary = Color(0xFF041208),
    primaryContainer = Color(0xFF0E3D20),
    onPrimaryContainer = VbeatEmeraldBright,
    secondary = VbeatCyan,
    onSecondary = Color(0xFF002026),
    secondaryContainer = Color(0xFF0B3540),
    onSecondaryContainer = VbeatCyan,
    tertiary = VbeatViolet,
    onTertiary = Color.White,
    background = VbeatObsidian,
    onBackground = VbeatTextPrimary,
    surface = VbeatSurfaceDark,
    onSurface = VbeatTextPrimary,
    surfaceVariant = VbeatSurfaceElevated,
    onSurfaceVariant = VbeatTextSecondary,
    outline = VbeatDivider,
    error = VbeatRose
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = VbeatDarkColorScheme,
        typography = Typography,
        content = content
    )
}
