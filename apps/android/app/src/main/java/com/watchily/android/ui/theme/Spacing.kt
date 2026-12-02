package com.watchily.android.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Spacing + component sizes used across the phone UI.
 * Literals live only here (and other files under ui/theme/).
 */
object WatchilySpacing {
    val none: Dp = 0.dp
    val xxs: Dp = 2.dp
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val smPlus: Dp = 10.dp
    val md: Dp = 12.dp
    val mdPlus: Dp = 14.dp
    val lg: Dp = 16.dp
    val xl: Dp = 20.dp
    val xxl: Dp = 24.dp
    val xxxl: Dp = 32.dp


    val radiusXs: Dp = 4.dp
    val radiusSm: Dp = 8.dp
    val radiusMd: Dp = 10.dp
    val radiusLg: Dp = 12.dp
    val radiusXl: Dp = 16.dp
    val radius2xl: Dp = 20.dp
    val borderHairline: Dp = 0.5.dp
    val border: Dp = 1.dp
    val strokeThin: Dp = 2.dp

    val topBarHeight: Dp = 56.dp
    val buttonHeight: Dp = 48.dp
    val iconSm: Dp = 20.dp
    val iconMd: Dp = 22.dp
    val iconLg: Dp = 56.dp
    val platformChip: Dp = 28.dp
    val platformIconSm: Dp = 24.dp
    val tileActionSize: Dp = 26.dp
    val tileActionIcon: Dp = 14.dp
    val tileHoverScale: Float = 1.04f
    val tileImageHoverScale: Float = 1.06f
    val posterMinWidth: Dp = 120.dp
    val posterCardMid: Dp = 136.dp
    val posterGridWidth: Dp = 160.dp
    val libraryBadgePadH: Dp = 8.dp
    val libraryBadgePadV: Dp = 2.dp
    val libraryHeaderBtn: Dp = 40.dp
    val watchNowHeight: Dp = 34.dp
    val tileGlowBlur: Dp = 28.dp
    val tileGlowRing: Dp = 2.dp
    /** Extra end padding so the next library tile peeks into view. */
    val libraryRowPeek: Dp = 40.dp
    val posterDetailWidth: Dp = 110.dp
    val posterDetailHeight: Dp = 165.dp
    /** Placeholder poster height in library section skeletons (2-col grid). */
    val librarySkeletonPosterHeight: Dp = 220.dp
    val librarySkeletonSectionTitleWidth: Dp = 140.dp
    val librarySkeletonSectionTitleHeight: Dp = 18.dp
    /** Show scroll-to-top FAB after this many LazyColumn items are scrolled past. */
    val libraryScrollTopAfterItems: Int = 2
    val scrollToTopFabPadding: Dp = 16.dp
    /** End inset when FAB sits mid-screen (CenterEnd). */
    val scrollToTopFabPaddingEnd: Dp = 16.dp
    val scoreChipRadius: Dp = 6.dp
    val backdropHeight: Dp = 200.dp
    val providerDot: Dp = 10.dp
    val dragElevation: Dp = 6.dp
    val dragElevationStrong: Dp = 8.dp
    val chipPadH: Dp = 5.dp
    val chipPadV: Dp = 2.dp
    val badgePad: Dp = 6.dp
    val authCardMinHeight: Dp = 320.dp
}
