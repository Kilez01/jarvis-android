package com.jarvis.assistant.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val JarvisCyan = Color(0xFF00E5FF)
val JarvisBlue = Color(0xFF0A84FF)
val JarvisDark = Color(0xFF0A0E1A)
val JarvisSurface = Color(0xFF131A2B)
val JarvisSurfaceLight = Color(0xFF1B2438)
val JarvisText = Color(0xFFE6F1FF)
val JarvisMuted = Color(0xFF7A8BA8)

private val JarvisColors = darkColorScheme(
    primary = JarvisCyan,
    onPrimary = JarvisDark,
    secondary = JarvisBlue,
    background = JarvisDark,
    onBackground = JarvisText,
    surface = JarvisSurface,
    onSurface = JarvisText,
    surfaceVariant = JarvisSurfaceLight,
    onSurfaceVariant = JarvisMuted,
    outline = JarvisCyan
)

@Composable
fun JarvisTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = JarvisColors,
        content = content
    )
}
