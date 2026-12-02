package com.watchily.android.ui.theme

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/**
 * Watchily Material 3 theme.
 *
 * @param dynamicColor Android 12+ wallpaper colors. Defaults to false to preserve brand identity.
 */
@Composable
fun WatchilyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> WatchilyDarkColorScheme
        else -> WatchilyLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = WatchilyTypography,
        shapes = WatchilyShapes,
        content = content,
    )
}

/** PWA body vertical atmosphere (dark). Use on welcome / full-bleed surfaces. */
fun watchilyAtmosphereBrush(): Brush = Brush.verticalGradient(
    listOf(
        WatchilyColors.AtmosphereTop,
        WatchilyColors.AtmosphereMid,
        WatchilyColors.AtmosphereBottom,
    ),
)

fun watchilyTopBarBrush(): Brush = Brush.verticalGradient(
    listOf(
        WatchilyColors.DarkTopBarScrim,
        WatchilyColors.DarkBackground.copy(alpha = 0.98f),
    ),
)

/**
 * Matches `globals.css` body: base gradient + blue/purple/teal radial glows.
 */
fun Modifier.watchilyAtmosphereBackground(): Modifier = this
    .background(watchilyAtmosphereBrush())
    .drawBehind {
        val w = size.width
        val h = size.height
        // Match globals.css body radials + a mid glow behind the welcome hero.
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x613878FF), Color.Transparent),
                center = Offset(w * 0.5f, h * -0.05f),
                radius = w * 0.95f,
            ),
            radius = w * 0.95f,
            center = Offset(w * 0.5f, h * -0.05f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x4D3878FF), Color.Transparent),
                center = Offset(w * 0.45f, h * 0.28f),
                radius = w * 0.85f,
            ),
            radius = w * 0.85f,
            center = Offset(w * 0.45f, h * 0.28f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x47823CDC), Color.Transparent),
                center = Offset(w * -0.05f, h * 0.15f),
                radius = w * 0.75f,
            ),
            radius = w * 0.75f,
            center = Offset(w * -0.05f, h * 0.15f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x3814A0DC), Color.Transparent),
                center = Offset(w * 1.05f, h * 0.1f),
                radius = w * 0.7f,
            ),
            radius = w * 0.7f,
            center = Offset(w * 1.05f, h * 0.1f),
        )
    }

@Composable
fun WatchilyAtmosphereBox(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .watchilyAtmosphereBackground(),
        content = content,
    )
}
