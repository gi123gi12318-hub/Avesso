package com.zaitxcode.opencut.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val EditorColors = darkColorScheme(
    primary = Color(0xFFFF642E),
    onPrimary = Color(0xFF141211),
    secondary = Color(0xFFFF642E),
    background = Color(0xFF141211),
    onBackground = Color(0xFFF5F0EB),
    surface = Color(0xFF272320),
    onSurface = Color(0xFFF5F0EB),
    surfaceVariant = Color(0xFF272320),
    onSurfaceVariant = Color(0xFFB8AEA7),
    outline = Color(0xFF393431),
    error = Color(0xFFE54C4C),
)

/** The editor is always dark; the palette is intentionally neutral. */
@Composable
fun OpenCutTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EditorColors,
        typography = Typography(),
        content = content,
    )
}
