package com.watchily.tv.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme

private val Gold = Color(0xFFE5B00B)
private val Bg = Color(0xFF0B1120)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun WatchilyTvTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme =
            darkColorScheme(
                primary = Gold,
                onPrimary = Color.Black,
                background = Bg,
                surface = Color(0xFF1A1A1E),
                onBackground = Color.White,
                onSurface = Color.White,
            ),
        content = content,
    )
}
