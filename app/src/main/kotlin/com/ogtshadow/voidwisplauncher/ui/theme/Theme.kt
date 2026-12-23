package com.ogtshadow.voidwisplauncher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val VoidWispColorScheme = darkColorScheme(
    primary = Color(0xFF8BE9FD),
    onPrimary = Color(0xFF001014),
    background = Color.Black,
    onBackground = Color(0xFFE8F1F3),
    surface = Color.Black,
    onSurface = Color(0xFFE8F1F3)
)

@Composable
fun VoidWispTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VoidWispColorScheme,
        content = content
    )
}
