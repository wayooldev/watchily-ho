package com.watchily.android.ui.search

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.watchily.android.R
import com.watchily.android.core.model.WatchStatuses
import com.watchily.android.ui.components.BookmarkListsDialog
import com.watchily.android.ui.components.TitlePosterCard
import com.watchily.android.ui.theme.ThemePreviews
import com.watchily.android.ui.theme.WatchilyColors
import com.watchily.android.ui.theme.WatchilyShapes
import com.watchily.android.ui.theme.WatchilySpacing
import com.watchily.android.ui.theme.WatchilyTheme
import com.watchily.android.ui.watchilyAppViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

@Composable
fun SearchScreen(
    onOpenTitle: (String) -> Unit,
    scrollToTopTick: Int = 0,
    viewModel: SearchViewModel = watchilyAppViewModel { api, app -> SearchViewModel(api, app) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme
    LaunchedEffect(Unit) { viewModel.loadPopular() }

    val showScrollTop by remember {
        derivedStateOf {
            gridState.firstVisibleItemIndex >= WatchilySpacing.libraryScrollTopAfterItems
        }
    }
    LaunchedEffect(scrollToTopTick) {
        if (scrollToTopTick > 0) {
            gridState.animateScrollToItem(0)
        }
    }

    LaunchedEffect(gridState, state.hasMore, state.loadingMore, state.query) {
        snapshotFlow {
            val info = gridState.layoutInfo
            val total = info.totalItemsCount
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && last >= total - 4
        }
            .distinctUntilChanged()
            .filter { it }
            .collect { viewModel.loadMore() }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = WatchilySpacing.lg, vertical = WatchilySpacing.md),
                horizontalArrangement = Arrangement.spacedBy(WatchilySpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = state.draftQuery,
                    onValueChange = viewModel::onDraftChange,
                    modifier = Modifier
                        .weight(1f)
                        .height(WatchilySpacing.buttonHeight + WatchilySpacing.sm),
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.search_placeholder)) },
                    shape = WatchilyShapes.large,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = scheme.primary.copy(alpha = 0.55f),
                        unfocusedBorderColor = scheme.outline,
                        focusedContainerColor = scheme.onBackground.copy(alpha = 0.05f),
                        unfocusedContainerColor = scheme.onBackground.copy(alpha = 0.05f),
                    ),
                )
                IconButton(
                    onClick = viewModel::submitSearch,
                    modifier = Modifier
                        .size(WatchilySpacing.buttonHeight)
                        .clip(WatchilyShapes.large)
                        .background(WatchilyColors.Accent),
                    colors = IconButtonDefaults.iconButtonColors(
                        contentColor = WatchilyColors.OnAccent,
                    ),
                ) {
                    Icon(Icons.Default.Search, contentDescription = stringResource(R.string.nav_search))
                }
                IconButton(
                    onClick = viewModel::toggleFilters,
                    modifier = Modifier
                        .size(WatchilySpacing.buttonHeight)
                        .clip(WatchilyShapes.large)
                        .border(WatchilySpacing.border, scheme.outline, WatchilyShapes.large)
                        .background(scheme.surface.copy(alpha = 0.4f)),
                ) {
                    Icon(
                        Icons.Default.Tune,
                        contentDescription = stringResource(R.string.library_filters),
                        tint = if (state.filtersOpen || state.typeFilter != TypeFilter.All) {
                            scheme.primary
                        } else {
                            scheme.onSurfaceVariant
                        },
                    )
                }
            }

            if (state.filtersOpen) {
                Row(
                    Modifier.padding(horizontal = WatchilySpacing.lg, vertical = WatchilySpacing.xs),
                    horizontalArrangement = Arrangement.spacedBy(WatchilySpacing.sm),
                ) {
                    FilterChip(
                        selected = state.typeFilter == TypeFilter.Movies || state.typeFilter == TypeFilter.All,
                        onClick = {
                            viewModel.setTypeFilter(
                                if (state.typeFilter == TypeFilter.Movies) TypeFilter.All else TypeFilter.Movies,
                            )
                        },
                        label = { Text(stringResource(R.string.filter_movies)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = scheme.primary.copy(alpha = 0.25f),
                        ),
                    )
                    FilterChip(
                        selected = state.typeFilter == TypeFilter.Series || state.typeFilter == TypeFilter.All,
                        onClick = {
                            viewModel.setTypeFilter(
                                if (state.typeFilter == TypeFilter.Series) TypeFilter.All else TypeFilter.Series,
                            )
                        },
                        label = { Text(stringResource(R.string.filter_series)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = scheme.primary.copy(alpha = 0.25f),
                        ),
                    )
                }
            }

            if (state.query.isNotBlank()) {
                Text(
                    text = stringResource(R.string.search_results_for, state.query),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = WatchilySpacing.lg, vertical = WatchilySpacing.xs),
                )
            }

            when {
                state.loading && state.results.isEmpty() ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = scheme.primary)
                    }
                else ->
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = WatchilySpacing.posterMinWidth),
                        state = gridState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(WatchilySpacing.lg),
                        horizontalArrangement = Arrangement.spacedBy(WatchilySpacing.md),
                        verticalArrangement = Arrangement.spacedBy(WatchilySpacing.lg),
                    ) {
                        items(state.results, key = { it.resolvedId() }) { title ->
                            val id = title.resolvedId()
                            TitlePosterCard(
                                title = title,
                                onClick = { onOpenTitle(id) },
                                modifier = Modifier.fillMaxWidth(),
                                width = WatchilySpacing.posterCardMid,
                                watchStatus = WatchStatuses.forTitle(title, state.watchStatuses),
                                bookmarked = state.membershipByTitle[id].orEmpty().isNotEmpty(),
                                showActions = true,
                                onToggleWatching = { viewModel.toggleWatching(id) },
                                onToggleFinished = { viewModel.toggleFinished(id) },
                                onToggleBookmark = { viewModel.openBookmark(id) },
                            )
                        }
                        if (state.results.isEmpty() && !state.loading) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Text(
                                    text = stringResource(R.string.search_no_results),
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (state.loadingMore) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(WatchilySpacing.md),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(WatchilySpacing.iconMd),
                                        strokeWidth = WatchilySpacing.strokeThin,
                                    )
                                }
                            }
                        }
                    }
            }
            state.error?.let {
                Text(
                    it,
                    color = scheme.error,
                    modifier = Modifier.padding(WatchilySpacing.lg),
                )
            }
        }

        AnimatedVisibility(
            visible = showScrollTop,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = WatchilySpacing.scrollToTopFabPaddingEnd),
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
        ) {
            SmallFloatingActionButton(
                onClick = { scope.launch { gridState.animateScrollToItem(0) } },
                containerColor = scheme.primary,
                contentColor = scheme.onPrimary,
            ) {
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowUp,
                    contentDescription = stringResource(R.string.scroll_to_top),
                )
            }
        }

        state.bookmarkTitleId?.let { titleId ->
            BookmarkListsDialog(
                lists = state.lists,
                membership = state.membershipByTitle[titleId].orEmpty(),
                onToggle = { listId, add -> viewModel.toggleListMembership(titleId, listId, add) },
                onDismiss = viewModel::dismissBookmark,
            )
        }
    }
}

@ThemePreviews
@Composable
private fun SearchScreenPreview() {
    WatchilyTheme {
        Text(
            text = "Search",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(WatchilySpacing.lg),
        )
    }
}
