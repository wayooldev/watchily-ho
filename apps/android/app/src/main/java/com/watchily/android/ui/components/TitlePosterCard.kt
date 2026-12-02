package com.watchily.android.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import coil.compose.AsyncImage
import com.watchily.android.R
import com.watchily.android.core.model.TitleSummary
import com.watchily.android.core.model.WatchStatuses
import com.watchily.android.ui.theme.WatchilyChipShape
import com.watchily.android.ui.theme.WatchilyColors
import com.watchily.android.ui.theme.WatchilyPosterShape
import com.watchily.android.ui.theme.WatchilySpacing
import com.watchily.android.ui.util.brandPlatform
import com.watchily.android.ui.util.forWatchNow
import com.watchily.android.ui.util.openWatchNow

@Composable
fun TitlePosterCard(
    title: TitleSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = WatchilySpacing.posterMinWidth,
    fillMaxWidth: Boolean = false,
    watchStatus: String? = null,
    bookmarked: Boolean = false,
    showActions: Boolean = false,
    showWatchNow: Boolean = false,
    userProviderIds: Collection<String> = emptyList(),
    onToggleWatching: (() -> Unit)? = null,
    onToggleFinished: (() -> Unit)? = null,
    onToggleBookmark: (() -> Unit)? = null,
    dragModifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val pending = title.sources == null && title.resolvedPoster().isNullOrBlank() &&
        title.resolvedName().isBlank()
    val watchSources = remember(title.sources, userProviderIds) {
        title.sources.orEmpty().forWatchNow(userProviderIds)
    }
    val platforms = remember(watchSources) {
        watchSources.mapNotNull { it.brandPlatform() }.distinctBy { it.id }.take(5)
    }
    val glowColor = platforms.firstOrNull()?.color ?: scheme.primary
    val watchUrl = remember(watchSources) {
        watchSources.firstOrNull()?.let { s ->
            s.resolvedAndroidUrl()?.takeIf { it.isNotBlank() }
                ?: s.url?.takeIf { it.isNotBlank() }
                ?: s.webUrl?.takeIf { it.isNotBlank() }
        }
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val hovered by interaction.collectIsHoveredAsState()
    val emphasized = pressed || hovered
    val scale by animateFloatAsState(
        targetValue = if (emphasized) WatchilySpacing.tileHoverScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "tileScale",
    )
    val imageScale by animateFloatAsState(
        targetValue = if (emphasized) WatchilySpacing.tileImageHoverScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "imageScale",
    )
    val glowAlpha by animateFloatAsState(
        targetValue = if (emphasized) 1f else 0f,
        label = "glowAlpha",
    )
    val borderColor = if (emphasized) glowColor.copy(alpha = 0.56f) else WatchilyColors.DarkBorder
    val elevation = if (emphasized) WatchilySpacing.tileGlowBlur else WatchilySpacing.none

    Column(
        modifier = modifier
            .then(if (fillMaxWidth) Modifier.fillMaxWidth() else Modifier.width(width))
            .then(dragModifier)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .drawBehind {
                if (glowAlpha > 0.01f) {
                    val pad = 10f * glowAlpha
                    drawRoundRect(
                        color = glowColor.copy(alpha = 0.28f * glowAlpha),
                        topLeft = Offset(-pad, -pad),
                        size = androidx.compose.ui.geometry.Size(
                            size.width + pad * 2,
                            size.height + pad * 2,
                        ),
                        cornerRadius = CornerRadius(28f, 28f),
                    )
                    drawRoundRect(
                        color = glowColor.copy(alpha = 0.18f * glowAlpha),
                        topLeft = Offset(-pad * 1.8f, -pad * 1.8f),
                        size = androidx.compose.ui.geometry.Size(
                            size.width + pad * 3.6f,
                            size.height + pad * 3.6f,
                        ),
                        cornerRadius = CornerRadius(36f, 36f),
                    )
                }
            }
            .shadow(
                elevation = elevation,
                shape = WatchilyPosterShape,
                ambientColor = glowColor.copy(alpha = 0.45f),
                spotColor = glowColor.copy(alpha = 0.55f),
            )
            .clip(WatchilyPosterShape)
            .border(WatchilySpacing.tileGlowRing, borderColor, WatchilyPosterShape)
            .background(scheme.surface),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .background(scheme.surfaceVariant)
                .clip(RoundedCornerShape(topStart = WatchilySpacing.radiusXl, topEnd = WatchilySpacing.radiusXl))
                .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        ) {
            val poster = title.resolvedPoster()
            if (pending) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(scheme.onSurface.copy(alpha = 0.08f)),
                )
            } else if (!poster.isNullOrBlank()) {
                AsyncImage(
                    model = poster,
                    contentDescription = title.resolvedName(),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = imageScale
                            scaleY = imageScale
                        },
                )
            } else {
                Text(
                    text = title.resolvedName().take(1).ifBlank { "?" },
                    style = MaterialTheme.typography.headlineMedium,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            if (!pending) {
                TypeBadge(
                    type = title.type,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(WatchilySpacing.badgePad),
                )
            }

            // Show actions even on enrich stubs so watch/bookmark state is visible ASAP.
            if (showActions) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(WatchilySpacing.badgePad),
                    verticalArrangement = Arrangement.spacedBy(WatchilySpacing.xs),
                    horizontalAlignment = Alignment.End,
                ) {
                    val watching = WatchStatuses.isWatching(watchStatus)
                    val finished = WatchStatuses.isFinished(watchStatus)
                    // PWA compact controls: dark chip + ring; tint the glyph when active (not fill).
                    TileActionButton(
                        selected = watching,
                        selectedColor = WatchilyColors.StatusWatching,
                        onClick = { onToggleWatching?.invoke() },
                        contentDescription = stringResource(R.string.filter_watching),
                    ) {
                        Icon(
                            Icons.Default.Visibility,
                            contentDescription = null,
                            tint = if (watching) {
                                WatchilyColors.StatusWatching
                            } else {
                                Color.White.copy(alpha = 0.85f)
                            },
                            modifier = Modifier.size(WatchilySpacing.tileActionIcon),
                        )
                    }
                    TileActionButton(
                        selected = finished,
                        selectedColor = WatchilyColors.StatusFinishedRing,
                        onClick = { onToggleFinished?.invoke() },
                        contentDescription = stringResource(R.string.filter_finished),
                    ) {
                        Icon(
                            Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = if (finished) {
                                WatchilyColors.StatusFinishedRing
                            } else {
                                Color.White.copy(alpha = 0.85f)
                            },
                            modifier = Modifier.size(WatchilySpacing.tileActionIcon),
                        )
                    }
                    TileActionButton(
                        selected = bookmarked,
                        selectedColor = scheme.primary,
                        onClick = { onToggleBookmark?.invoke() },
                        contentDescription = stringResource(R.string.action_lists),
                    ) {
                        Icon(
                            if (bookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = null,
                            tint = if (bookmarked) scheme.primary else Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(WatchilySpacing.tileActionIcon),
                        )
                    }
                }
            } else if (!pending) {
                WatchStatusChip(
                    status = watchStatus,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(WatchilySpacing.badgePad),
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f)),
                        ),
                    )
                    .padding(
                        start = WatchilySpacing.badgePad,
                        end = WatchilySpacing.badgePad,
                        bottom = WatchilySpacing.badgePad,
                        top = WatchilySpacing.xxl,
                    ),
            ) {
                title.year?.let { year ->
                    Text(
                        text = year.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onBackground.copy(alpha = 0.9f),
                        modifier = Modifier
                            .clip(WatchilyChipShape)
                            .background(WatchilyColors.OverlayScrim)
                            .padding(horizontal = WatchilySpacing.xs, vertical = WatchilySpacing.xxs),
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(WatchilySpacing.sm),
            verticalArrangement = Arrangement.spacedBy(WatchilySpacing.xs),
        ) {
            if (pending) {
                Box(
                    Modifier
                        .fillMaxWidth(0.75f)
                        .height(WatchilySpacing.md)
                        .clip(WatchilyChipShape)
                        .background(scheme.onSurface.copy(alpha = 0.12f)),
                )
            } else {
                Text(
                    text = title.resolvedName(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (platforms.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(WatchilySpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    platforms.forEach { platform ->
                        PlatformBrandIcon(
                            platform = platform,
                            size = WatchilySpacing.platformIconSm,
                            circular = true,
                        )
                    }
                }
            }
            if (showWatchNow && !watchUrl.isNullOrBlank()) {
                val btnColor = if (glowColor == WatchilyColors.AppleTv) {
                    WatchilyColors.DarkSecondary
                } else {
                    glowColor
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(WatchilySpacing.watchNowHeight)
                        .clip(RoundedCornerShape(WatchilySpacing.radiusSm))
                        .background(
                            Brush.linearGradient(
                                listOf(btnColor.copy(alpha = 0.93f), btnColor.copy(alpha = 0.6f)),
                            ),
                        )
                        .border(
                            WatchilySpacing.border,
                            btnColor.copy(alpha = 0.33f),
                            RoundedCornerShape(WatchilySpacing.radiusSm),
                        )
                        .clickable { context.openWatchNow(watchUrl) }
                        .padding(horizontal = WatchilySpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(WatchilySpacing.xs),
                ) {
                    Icon(
                        Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(WatchilySpacing.iconSm),
                    )
                    Text(
                        text = stringResource(R.string.watch_now),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                    )
                    Spacer(Modifier.weight(1f))
                    platforms.firstOrNull()?.let { platform ->
                        PlatformBrandIcon(
                            platform = platform,
                            size = WatchilySpacing.iconSm,
                            circular = true,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TypeBadge(type: String?, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val normalized = type.orEmpty().lowercase()
    val isSeries = normalized == "series" || normalized == "tv_series" || normalized == "show"
    val display = if (isSeries) {
        stringResource(R.string.type_series)
    } else {
        stringResource(R.string.type_movie)
    }
    Text(
        text = display,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = if (isSeries) scheme.onPrimary else scheme.onBackground.copy(alpha = 0.9f),
        modifier = modifier
            .clip(WatchilyChipShape)
            .background(if (isSeries) scheme.primary else WatchilyColors.OverlayScrim)
            .padding(horizontal = WatchilySpacing.xs + WatchilySpacing.xxs, vertical = WatchilySpacing.xxs),
    )
}

@Composable
private fun TileActionButton(
    selected: Boolean,
    selectedColor: Color,
    onClick: () -> Unit,
    contentDescription: String,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(WatchilySpacing.tileActionSize)
            .semantics { this.contentDescription = contentDescription }
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.6f))
            .border(
                width = if (selected) WatchilySpacing.strokeThin else WatchilySpacing.border,
                color = if (selected) selectedColor.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.22f),
                shape = CircleShape,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
fun TitlePosterGridItem(
    title: TitleSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    watchStatus: String? = null,
    bookmarked: Boolean = false,
    showActions: Boolean = false,
    showWatchNow: Boolean = false,
    onToggleWatching: (() -> Unit)? = null,
    onToggleFinished: (() -> Unit)? = null,
    onToggleBookmark: (() -> Unit)? = null,
) {
    TitlePosterCard(
        title = title,
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        width = WatchilySpacing.posterGridWidth,
        watchStatus = watchStatus,
        bookmarked = bookmarked,
        showActions = showActions,
        showWatchNow = showWatchNow,
        onToggleWatching = onToggleWatching,
        onToggleFinished = onToggleFinished,
        onToggleBookmark = onToggleBookmark,
    )
}
