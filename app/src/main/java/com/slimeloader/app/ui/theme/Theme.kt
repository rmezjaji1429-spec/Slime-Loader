package com.slimeloader.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val SlimeColors = darkColorScheme(
    primary = Color(0xFF45D7E8),
    secondary = Color(0xFFFFC857),
    background = Color(0xFF071522),
    surface = Color(0xFF102638),
    onPrimary = Color(0xFF06202A),
    onBackground = Color(0xFFEAF7FA),
    onSurface = Color(0xFFEAF7FA)
)

@Composable
fun SlimeLoaderTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SlimeColors,
        content = content
    )
}
