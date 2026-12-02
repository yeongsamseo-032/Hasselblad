package com.hasselbladstyle.camera.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val HasselbladOrange = Color(0xFFFF6B00)
val HasselbladSurface = Color(0xFF141414)
val HasselbladCard = Color(0xFF1F1F22)

private val DarkPalette = darkColorScheme(
    primary = HasselbladOrange,
    background = Color.Black,
    surface = HasselbladSurface,
    onPrimary = Color.White,
    onBackground = Color.White,
    onSurface = Color.White
)

@Composable
fun HasselbladStyleCameraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkPalette,
        content = content
    )
}
