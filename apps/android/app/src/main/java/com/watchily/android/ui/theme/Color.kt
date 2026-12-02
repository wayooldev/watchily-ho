package com.watchily.android.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Brand + semantic colors from `src/app/globals.css` (:root / .dark) and body atmosphere.
 * Hex values are OKLCH→sRGB conversions with body/themeColor overrides for dark background.
 */
object WatchilyColors {
    // Dark (PWA product look: html.dark + body #05070d / #0b1120)
    val AtmosphereTop = Color(0xFF0B1120)
    val AtmosphereMid = Color(0xFF080C18)
    val AtmosphereBottom = Color(0xFF05070D)
    val AtmosphereGlow = Color(0xFF0A1628)

    val DarkBackground = AtmosphereBottom
    val DarkForeground = Color(0xFFF8F8F8)
    val DarkCard = Color(0xFF0E0E0E)
    val DarkSurfaceElevated = Color(0xFF1A2235)
    val DarkPrimary = Color(0xFF006FEA)
    val DarkOnPrimary = Color(0xFFF8F8F8)
    val DarkSecondary = Color(0xFF242424)
    val DarkOnSecondary = Color(0xFFF8F8F8)
    val DarkTertiary = Color(0xFFD9A514)
    val DarkOnTertiary = Color(0xFF060606)
    val DarkMuted = Color(0xFF242424)
    val DarkMutedForeground = Color(0xFF8F8F8F)
    val DarkDestructive = Color(0xFFD40924)
    val DarkBorder = Color(0x1FFFFFFF) // white @ 12%
    val DarkOutlineSoft = Color(0x14FFFFFF) // white @ 8%
    val DarkInput = Color(0x24FFFFFF) // white @ 14%
    val DarkTopBarScrim = Color(0xF2181818)

    // Light (:root in globals.css — available for previews / system light)
    val LightBackground = Color(0xFFFFFFFF)
    val LightForeground = Color(0xFF0A0A0A)
    val LightCard = Color(0xFFFFFFFF)
    val LightPrimary = Color(0xFF171717)
    val LightOnPrimary = Color(0xFFFAFAFA)
    val LightSecondary = Color(0xFFF5F5F5)
    val LightOnSecondary = Color(0xFF171717)
    val LightTertiary = Color(0xFFD9A514)
    val LightOnTertiary = Color(0xFF060606)
    val LightMuted = Color(0xFFF5F5F5)
    val LightMutedForeground = Color(0xFF737373)
    val LightDestructive = Color(0xFFE7000B)
    val LightBorder = Color(0xFFE5E5E5)

    // Scores / status (web title-tile + chips)
    val Imdb = Color(0xFFF5C518)
    val RottenTomatoes = Color(0xFFFA320A)
    val StatusFinished = Color(0xFF16A34A)
    /** PWA watch-status watching ring (`sky-400`). */
    val StatusWatching = Color(0xFF38BDF8)
    val StatusFinishedRing = Color(0xFF34D399)
    /** PWA dark Google CTA (black surface, white label). */
    val GoogleButtonBg = Color(0xFF0A0A0A)
    val GoogleButtonFg = Color(0xFFFAFAFA)
    val GoogleButtonBorder = Color(0x33FFFFFF)
    /** PWA dark --accent (amber search submit). */
    val Accent = Color(0xFFE5B00B)
    val OnAccent = Color(0xFF1A1A1A)
    val OverlayScrim = Color(0x99000000)

    // Streaming provider brand marks (not CSS theme tokens)
    val Netflix = Color(0xFFE50914)
    val Disney = Color(0xFF113CCF)
    val Prime = Color(0xFF00A8E1)
    val Hbo = Color(0xFFB535F6)
    val Crunchyroll = Color(0xFFF47521)
    val AppleTv = Color(0xFFFFFFFF)
    val Paramount = Color(0xFF0064FF)
}

val WatchilyDarkColorScheme = darkColorScheme(
    primary = WatchilyColors.DarkPrimary,
    onPrimary = WatchilyColors.DarkOnPrimary,
    primaryContainer = WatchilyColors.DarkPrimary.copy(alpha = 0.25f),
    onPrimaryContainer = WatchilyColors.DarkForeground,
    secondary = WatchilyColors.DarkSecondary,
    onSecondary = WatchilyColors.DarkOnSecondary,
    secondaryContainer = WatchilyColors.DarkMuted,
    onSecondaryContainer = WatchilyColors.DarkForeground,
    tertiary = WatchilyColors.DarkTertiary,
    onTertiary = WatchilyColors.DarkOnTertiary,
    tertiaryContainer = WatchilyColors.DarkTertiary.copy(alpha = 0.25f),
    onTertiaryContainer = WatchilyColors.DarkForeground,
    background = WatchilyColors.DarkBackground,
    onBackground = WatchilyColors.DarkForeground,
    surface = WatchilyColors.DarkCard,
    onSurface = WatchilyColors.DarkForeground,
    surfaceVariant = WatchilyColors.DarkSurfaceElevated,
    onSurfaceVariant = WatchilyColors.DarkMutedForeground,
    surfaceContainerHighest = WatchilyColors.DarkSurfaceElevated,
    error = WatchilyColors.DarkDestructive,
    onError = WatchilyColors.DarkOnPrimary,
    outline = WatchilyColors.DarkBorder,
    outlineVariant = WatchilyColors.DarkOutlineSoft,
    scrim = WatchilyColors.OverlayScrim,
)

val WatchilyLightColorScheme = lightColorScheme(
    primary = WatchilyColors.LightPrimary,
    onPrimary = WatchilyColors.LightOnPrimary,
    primaryContainer = WatchilyColors.LightPrimary.copy(alpha = 0.12f),
    onPrimaryContainer = WatchilyColors.LightForeground,
    secondary = WatchilyColors.LightSecondary,
    onSecondary = WatchilyColors.LightOnSecondary,
    secondaryContainer = WatchilyColors.LightMuted,
    onSecondaryContainer = WatchilyColors.LightForeground,
    tertiary = WatchilyColors.LightTertiary,
    onTertiary = WatchilyColors.LightOnTertiary,
    background = WatchilyColors.LightBackground,
    onBackground = WatchilyColors.LightForeground,
    surface = WatchilyColors.LightCard,
    onSurface = WatchilyColors.LightForeground,
    surfaceVariant = WatchilyColors.LightMuted,
    onSurfaceVariant = WatchilyColors.LightMutedForeground,
    error = WatchilyColors.LightDestructive,
    onError = WatchilyColors.LightOnPrimary,
    outline = WatchilyColors.LightBorder,
    outlineVariant = WatchilyColors.LightBorder,
    scrim = WatchilyColors.OverlayScrim,
)
