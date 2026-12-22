package com.shortsforge.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val StudioDarkColors = darkColorScheme(
    primary = Color(0xFFFF3352),
    onPrimary = Color.White,
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF061621),
    background = Color(0xFF0F1117),
    onBackground = Color(0xFFF3F4F6),
    surface = Color(0xFF171A23),
    onSurface = Color(0xFFF3F4F6),
    surfaceVariant = Color(0xFF212634),
    onSurfaceVariant = Color(0xFFB3BACB),
    error = Color(0xFFFF6B6B)
)

@Composable
fun ShortsForgeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = StudioDarkColors,
        content = content
    )
}
