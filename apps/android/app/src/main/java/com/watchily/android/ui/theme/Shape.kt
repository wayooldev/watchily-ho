package com.watchily.android.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes

/**
 * Radii from `globals.css`: --radius 0.75rem (12px) and derived sm/md/lg/xl.
 */
val WatchilyShapes = Shapes(
    extraSmall = RoundedCornerShape(WatchilySpacing.radiusXs),
    small = RoundedCornerShape(WatchilySpacing.radiusSm),
    medium = RoundedCornerShape(WatchilySpacing.radiusMd),
    large = RoundedCornerShape(WatchilySpacing.radiusLg),
    extraLarge = RoundedCornerShape(WatchilySpacing.radiusXl),
)

val WatchilyPillShape = CircleShape
val WatchilyChipShape = RoundedCornerShape(WatchilySpacing.radiusXs)
/** Outer title tile card — matches PWA `rounded-xl`. */
val WatchilyPosterShape = RoundedCornerShape(WatchilySpacing.radiusXl)
/** Inner poster crop (top of card). */
val WatchilyPosterImageShape = RoundedCornerShape(
    topStart = WatchilySpacing.radiusXl,
    topEnd = WatchilySpacing.radiusXl,
)
