package com.paneos.app.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Accent = Color(0xFF0067C0)

private val Light = lightColorScheme(
    primary = Accent,
    background = Color(0xFFF3F3F3),
    surface = Color(0xFFFBFBFB),
    onSurface = Color(0xFF1A1A1A)
)
private val Dark = darkColorScheme(
    primary = Color(0xFF4CC2FF),
    background = Color(0xFF202020),
    surface = Color(0xFF2B2B2B),
    onSurface = Color.White
)

@Composable
fun PaneTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Dark else Light,
        content = content
    )
}
