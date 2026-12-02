package com.watchily.android.ui.title

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.watchily.android.R
import com.watchily.android.ui.components.PlatformBrandIcon
import com.watchily.android.ui.components.TitleActionsBar
import com.watchily.android.ui.theme.ThemePreviews
import com.watchily.android.ui.theme.WatchilyColors
import com.watchily.android.ui.theme.WatchilyPosterShape
import com.watchily.android.ui.theme.WatchilyShapes
import com.watchily.android.ui.theme.WatchilySpacing
import com.watchily.android.ui.theme.WatchilyTheme
import com.watchily.android.ui.util.brandPlatform
import com.watchily.android.ui.util.displayBrandLabel
import com.watchily.android.ui.util.watchTarget
import com.watchily.android.ui.watchilyAppViewModel

@Composable
fun TitleDetailScreen(
    titleId: String,
    onBack: () -> Unit,
    viewModel: TitleDetailViewModel = watchilyAppViewModel { api, app -> TitleDetailViewModel(api, app) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(titleId) { viewModel.load(titleId) }
    val title = state.title
    val scheme = MaterialTheme.colorScheme

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = WatchilySpacing.sm, vertical = WatchilySpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = scheme.onBackground,
                )
            }
            Text(
                text = title?.resolvedName() ?: stringResource(R.string.loading),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
        }

        if (state.loading && title == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = scheme.primary)
            }
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = WatchilySpacing.lg),
            ) {
                Row(Modifier.padding(top = WatchilySpacing.sm)) {
                    title?.resolvedPoster()?.let { url ->
                        AsyncImage(
                            model = url,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(WatchilySpacing.posterDetailWidth)
                                .height(WatchilySpacing.posterDetailHeight)
                                .clip(WatchilyPosterShape),
                        )
                        Spacer(Modifier.width(WatchilySpacing.lg))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = title?.resolvedName().orEmpty(),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        val meta = listOfNotNull(
                            title?.type?.replaceFirstChar { it.uppercase() },
                            title?.year?.toString(),
                        ).joinToString(" · ")
                        if (meta.isNotBlank()) {
                            Text(
                                meta,
                                color = scheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        Row(
                            Modifier.padding(top = WatchilySpacing.sm),
                            horizontalArrangement = Arrangement.spacedBy(WatchilySpacing.sm),
                        ) {
                            title?.imdbRating?.let {
                                ScoreChip("IMDb", String.format("%.1f", it), WatchilyColors.Imdb)
                            }
                            title?.rottenTomatoesRating?.let {
                                ScoreChip("RT", "$it%", WatchilyColors.RottenTomatoes)
                            }
                        }
                    }
                }
                TitleActionsBar(
                    liked = state.liked,
                    watchStatus = state.watchStatus,
                    lists = state.lists,
                    membershipListIds = state.membershipListIds,
                    onToggleLike = viewModel::toggleLike,
                    onSetWatchStatus = viewModel::setWatchStatus,
                    onToggleList = viewModel::toggleListMembership,
                    onCreateList = viewModel::createList,
                    modifier = Modifier.padding(vertical = WatchilySpacing.md),
                )
                title?.overview?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = WatchilySpacing.md),
                    )
                }
                title?.genres?.takeIf { it.isNotEmpty() }?.let { genres ->
                    Text(
                        text = genres.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = WatchilySpacing.md),
                    )
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(WatchilySpacing.smPlus),
                ) {
                    state.sources.forEach { source ->
                        val platform = source.brandPlatform()
                        val label = source.displayBrandLabel()
                        val btnColor = when {
                            platform == null -> scheme.primary
                            platform.color == WatchilyColors.AppleTv -> WatchilyColors.DarkSecondary
                            else -> platform.color
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(WatchilySpacing.watchNowHeight + WatchilySpacing.xs)
                                .clip(WatchilyShapes.large)
                                .background(
                                    Brush.linearGradient(
                                        listOf(btnColor.copy(alpha = 0.93f), btnColor.copy(alpha = 0.6f)),
                                    ),
                                )
                                .border(
                                    WatchilySpacing.border,
                                    btnColor.copy(alpha = 0.33f),
                                    WatchilyShapes.large,
                                )
                                .clickable {
                                    val target = source.watchTarget()
                                    if (!target.isNullOrBlank()) {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(target)),
                                        )
                                    }
                                }
                                .padding(horizontal = WatchilySpacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(WatchilySpacing.sm),
                        ) {
                            Icon(
                                Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(WatchilySpacing.iconSm),
                            )
                            Text(
                                text = "${stringResource(R.string.watch_now)} · $label",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                modifier = Modifier.weight(1f),
                            )
                            platform?.let {
                                PlatformBrandIcon(
                                    platform = it,
                                    size = WatchilySpacing.platformIconSm,
                                    circular = true,
                                )
                            }
                        }
                    }
                    if (state.sources.isEmpty() && !state.loading) {
                        Text(
                            stringResource(R.string.no_sources),
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
                state.error?.let {
                    Text(
                        it,
                        color = scheme.error,
                        modifier = Modifier.padding(vertical = WatchilySpacing.md),
                    )
                }
                Spacer(Modifier.height(WatchilySpacing.xxl))
            }
        }
    }
}

@Composable
private fun ScoreChip(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(WatchilySpacing.scoreChipRadius))
            .border(
                WatchilySpacing.border,
                MaterialTheme.colorScheme.outline,
                RoundedCornerShape(WatchilySpacing.scoreChipRadius),
            )
            .padding(horizontal = WatchilySpacing.sm, vertical = WatchilySpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(WatchilySpacing.xs),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = color)
        Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }
}

@ThemePreviews
@Composable
private fun TitleDetailScreenPreview() {
    WatchilyTheme {
        Surface {
            Text(
                text = "Title",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(WatchilySpacing.lg),
            )
        }
    }
}
