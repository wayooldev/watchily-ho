package com.watchily.android.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.watchily.android.R
import com.watchily.android.ui.theme.WatchilyColors
import com.watchily.android.ui.theme.WatchilySpacing

data class PlatformChip(
    val id: String,
    val label: String,
    val short: String,
    val color: Color,
    @DrawableRes val iconRes: Int,
)

val HeaderPlatforms = listOf(
    PlatformChip("netflix", "Netflix", "N", WatchilyColors.Netflix, R.drawable.ic_platform_netflix),
    PlatformChip("disney_plus", "Disney+", "D+", WatchilyColors.Disney, R.drawable.ic_platform_disney),
    PlatformChip("amazon_prime", "Prime Video", "P", WatchilyColors.Prime, R.drawable.ic_platform_prime),
    PlatformChip("hbo_max", "HBO Max", "H", WatchilyColors.Hbo, R.drawable.ic_platform_hbo),
)

val SettingsPlatforms = listOf(
    PlatformChip("netflix", "Netflix", "N", WatchilyColors.Netflix, R.drawable.ic_platform_netflix),
    PlatformChip("disney_plus", "Disney+", "D+", WatchilyColors.Disney, R.drawable.ic_platform_disney),
    PlatformChip("hbo_max", "HBO Max", "H", WatchilyColors.Hbo, R.drawable.ic_platform_hbo),
    PlatformChip("amazon_prime", "Prime Video", "Pr", WatchilyColors.Prime, R.drawable.ic_platform_prime),
    PlatformChip("apple_tv_plus", "Apple TV+", "", WatchilyColors.AppleTv, R.drawable.ic_platform_apple_tv),
    PlatformChip("paramount_plus", "Paramount+", "P+", WatchilyColors.Paramount, R.drawable.ic_platform_paramount),
    PlatformChip("crunchyroll", "Crunchyroll", "C", WatchilyColors.Crunchyroll, R.drawable.ic_platform_crunchyroll),
)

fun providerColor(name: String?): Color {
    return matchPlatform(name)?.color ?: WatchilyColors.DarkPrimary
}

/** Match a source/provider display name to a known brand chip. */
fun matchPlatform(name: String?): PlatformChip? {
    val n = name.orEmpty().lowercase()
    return when {
        "netflix" in n -> SettingsPlatforms.first { it.id == "netflix" }
        "disney" in n -> SettingsPlatforms.first { it.id == "disney_plus" }
        "hbo" in n || Regex("""\bmax\b""").containsMatchIn(n) ->
            SettingsPlatforms.first { it.id == "hbo_max" }
        "prime" in n || "amazon" in n -> SettingsPlatforms.first { it.id == "amazon_prime" }
        "apple" in n -> SettingsPlatforms.first { it.id == "apple_tv_plus" }
        "crunchy" in n -> SettingsPlatforms.first { it.id == "crunchyroll" }
        "paramount" in n -> SettingsPlatforms.first { it.id == "paramount_plus" }
        else -> null
    }
}

fun platformById(id: String): PlatformChip? =
    SettingsPlatforms.firstOrNull { it.id == id }

@Composable
fun PlatformBrandIcon(
    platform: PlatformChip,
    modifier: Modifier = Modifier,
    size: Dp = WatchilySpacing.platformIconSm,
    circular: Boolean = false,
) {
    val shape = if (circular) CircleShape else RoundedCornerShape(WatchilySpacing.radiusSm)
    val isLightMark = platform.color == WatchilyColors.AppleTv
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                if (isLightMark) {
                    Color.White.copy(alpha = 0.12f)
                } else {
                    platform.color.copy(alpha = 0.18f)
                },
            )
            .border(
                WatchilySpacing.border,
                if (isLightMark) Color.White.copy(alpha = 0.35f) else platform.color.copy(alpha = 0.45f),
                shape,
            )
            .padding(WatchilySpacing.xxs),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(platform.iconRes),
            contentDescription = platform.label,
            modifier = Modifier.size(size * 0.72f),
            // Drawables already carry brand fill; avoid tinting except Apple (white on dark).
            colorFilter = if (isLightMark) ColorFilter.tint(Color.White) else null,
        )
    }
}

@Composable
fun PlatformStrip(
    platforms: List<PlatformChip> = HeaderPlatforms,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(WatchilySpacing.xs + WatchilySpacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        platforms.forEach { p ->
            PlatformBrandIcon(
                platform = p,
                size = WatchilySpacing.platformChip,
            )
        }
    }
}
