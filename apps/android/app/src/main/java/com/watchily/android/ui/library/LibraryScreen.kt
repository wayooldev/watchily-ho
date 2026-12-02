package com.watchily.android.ui.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import com.watchily.android.R
import com.watchily.android.core.model.WatchStatuses
import com.watchily.android.ui.components.BookmarkListsDialog
import com.watchily.android.ui.components.PlatformBrandIcon
import com.watchily.android.ui.components.TitlePosterCard
import com.watchily.android.ui.components.platformById
import com.watchily.android.ui.theme.ThemePreviews
import com.watchily.android.ui.theme.WatchilyColors
import com.watchily.android.ui.theme.WatchilyShapes
import com.watchily.android.ui.theme.WatchilySpacing
import com.watchily.android.ui.theme.WatchilyTheme
import com.watchily.android.ui.watchilyAppViewModel
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryScreen(
    onOpenTitle: (String) -> Unit,
    onOpenList: (String) -> Unit,
    scrollToTopTick: Int = 0,
    viewModel: LibraryViewModel = watchilyAppViewModel { api, app -> LibraryViewModel(api, app) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val reorderableState = rememberReorderableLazyListState(listState) { from, to ->
        val fromIndex = state.sections.indexOfFirst { it.list.id == from.key }
        val toIndex = state.sections.indexOfFirst { it.list.id == to.key }
        if (fromIndex >= 0 && toIndex >= 0) {
            viewModel.moveList(fromIndex, toIndex)
        }
    }
    val showScrollTop by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex >= WatchilySpacing.libraryScrollTopAfterItems
        }
    }
    LaunchedEffect(scrollToTopTick) {
        if (scrollToTopTick > 0) {
            listState.animateScrollToItem(0)
        }
    }

    val showFatalError = state.error != null && state.sections.isEmpty() && !state.loading && !state.refreshing
    if (showFatalError) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(WatchilySpacing.lg),
            verticalArrangement = Arrangement.spacedBy(WatchilySpacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = state.error ?: stringResource(R.string.error_generic),
                color = MaterialTheme.colorScheme.error,
            )
            Button(onClick = viewModel::load) {
                Text(stringResource(R.string.retry))
            }
        }
        return
    }

    val pullRefreshState = rememberPullToRefreshState()
    val scheme = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize()) {
    PullToRefreshBox(
        isRefreshing = state.refreshing,
        onRefresh = viewModel::refresh,
        state = pullRefreshState,
        modifier = Modifier.fillMaxSize(),
    ) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = WatchilySpacing.xxl),
        verticalArrangement = Arrangement.spacedBy(WatchilySpacing.md),
    ) {
        item(key = "header") {
            LibraryHeader(
                titleCount = state.totalUniqueTitles,
                filtersOpen = state.filtersOpen,
                onAddList = viewModel::openCreateList,
                onToggleFilters = viewModel::toggleFilters,
            )
        }
        item(key = "filters") {
            AnimatedVisibility(
                visible = state.filtersOpen,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                FilterPanel(state = state, viewModel = viewModel)
            }
        }
        when {
            state.sections.isEmpty() && state.loading -> {
                items(2, key = { "skeleton-section-$it" }) {
                    LibrarySectionSkeleton()
                }
            }
            state.sections.isEmpty() && !state.loading -> {
                item(key = "empty") {
                    Text(
                        text = stringResource(R.string.library_empty),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(WatchilySpacing.lg),
                    )
                }
            }
            else -> {
                if (state.enriching) {
                    item(key = "enriching") {
                        Text(
                            text = stringResource(R.string.library_updating),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = WatchilySpacing.lg),
                        )
                    }
                }
                items(state.sections, key = { it.list.id }) { section ->
                    ReorderableItem(reorderableState, key = section.list.id) { isDragging ->
                        val elevation by animateDpAsState(
                            if (isDragging) WatchilySpacing.dragElevationStrong else WatchilySpacing.none,
                            label = "listDrag",
                        )
                        val collapsed = section.list.id in state.collapsed
                        LibrarySectionCard(
                            section = section,
                            collapsed = collapsed,
                            elevation = elevation,
                            listDragModifier = Modifier.draggableHandle(),
                            itemsLoaded = state.itemsLoadedFor(section.list.id),
                            watchStatuses = state.watchStatuses,
                            membershipByTitle = state.membershipByTitle,
                            userProviderIds = state.userProviderIds,
                            canDragTitles = state.titleSort == TitleSort.Custom,
                            onToggleCollapsed = { viewModel.toggleCollapsed(section.list.id) },
                            onOpenList = { onOpenList(section.list.id) },
                            onOpenTitle = onOpenTitle,
                            onMoveTitle = viewModel::moveTitleInList,
                            onToggleWatching = viewModel::toggleWatching,
                            onToggleFinished = viewModel::toggleFinished,
                            onBookmark = viewModel::openBookmark,
                        )
                    }
                }
            }
        }
    }
    } // PullToRefreshBox

    AnimatedVisibility(
        visible = showScrollTop,
        modifier = Modifier
            .align(Alignment.CenterEnd)
            .padding(end = WatchilySpacing.scrollToTopFabPaddingEnd),
        enter = fadeIn() + scaleIn(),
        exit = fadeOut() + scaleOut(),
    ) {
        SmallFloatingActionButton(
            onClick = { scope.launch { listState.animateScrollToItem(0) } },
            containerColor = scheme.primary,
            contentColor = scheme.onPrimary,
        ) {
            Icon(
                imageVector = Icons.Filled.KeyboardArrowUp,
                contentDescription = stringResource(R.string.scroll_to_top),
            )
        }
    }

    if (state.createListOpen) {
        CreateListDialog(
            name = state.newListName,
            onNameChange = viewModel::onNewListName,
            onDismiss = viewModel::dismissCreateList,
            onCreate = viewModel::createList,
        )
    }
    state.bookmarkTitleId?.let { titleId ->
        BookmarkListsDialog(
            lists = state.sections.map { it.list },
            membership = state.membershipByTitle[titleId].orEmpty(),
            onToggle = { listId, add -> viewModel.toggleListMembership(titleId, listId, add) },
            onDismiss = viewModel::dismissBookmark,
        )
    }
    } // Box
}

@Composable
private fun LibraryHeader(
    titleCount: Int,
    filtersOpen: Boolean,
    onAddList: () -> Unit,
    onToggleFilters: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = WatchilySpacing.lg, vertical = WatchilySpacing.md),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(WatchilySpacing.sm),
        ) {
            Text(
                text = stringResource(R.string.nav_library),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = titleCount.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(WatchilySpacing.radiusXl))
                    .background(scheme.surfaceVariant.copy(alpha = 0.85f))
                    .padding(
                        horizontal = WatchilySpacing.libraryBadgePadH,
                        vertical = WatchilySpacing.libraryBadgePadV,
                    ),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(WatchilySpacing.xs)) {
            Box(
                modifier = Modifier
                    .size(WatchilySpacing.libraryHeaderBtn)
                    .clip(WatchilyShapes.medium)
                    .background(scheme.primary)
                    .clickable(onClick = onAddList),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = stringResource(R.string.library_add_list),
                    tint = scheme.onPrimary,
                )
            }
            Box(
                modifier = Modifier
                    .size(WatchilySpacing.libraryHeaderBtn)
                    .clip(WatchilyShapes.medium)
                    .background(
                        if (filtersOpen) scheme.primary.copy(alpha = 0.2f) else scheme.surfaceVariant.copy(alpha = 0.7f),
                    )
                    .border(
                        WatchilySpacing.border,
                        if (filtersOpen) scheme.primary.copy(alpha = 0.5f) else WatchilyColors.DarkBorder,
                        WatchilyShapes.medium,
                    )
                    .clickable(onClick = onToggleFilters),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.Tune,
                    contentDescription = stringResource(R.string.library_filters),
                    tint = if (filtersOpen) scheme.primary else scheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CreateListDialog(
    name: String,
    onNameChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onCreate: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Box(Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.library_create_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Center),
                )
                IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterEnd)) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.settings_cancel))
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(WatchilySpacing.sm)) {
                Text(
                    text = stringResource(R.string.library_create_name),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = onNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.library_create_placeholder)) },
                )
            }
        },
        confirmButton = {
            Button(onClick = onCreate, enabled = name.isNotBlank()) {
                Text(stringResource(R.string.library_create_action))
            }
        },
        dismissButton = null,
    )
}

@Composable
private fun LibrarySectionSkeleton() {
    val scheme = MaterialTheme.colorScheme
    val pulse = scheme.surfaceVariant.copy(alpha = 0.65f)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = WatchilySpacing.lg)
            .clip(WatchilyShapes.large)
            .border(WatchilySpacing.border, WatchilyColors.DarkBorder, WatchilyShapes.large)
            .background(scheme.surface.copy(alpha = 0.55f))
            .padding(WatchilySpacing.md),
        verticalArrangement = Arrangement.spacedBy(WatchilySpacing.md),
    ) {
        Box(
            Modifier
                .width(WatchilySpacing.librarySkeletonSectionTitleWidth)
                .height(WatchilySpacing.librarySkeletonSectionTitleHeight)
                .clip(RoundedCornerShape(WatchilySpacing.radiusSm))
                .background(pulse),
        )
        LibraryTitleGridSkeleton(placeholderColor = pulse)
    }
}

@Composable
private fun LibraryTitleGridSkeleton(placeholderColor: Color, tileCount: Int = 4) {
    val rows = List(tileCount) { it }.chunked(2)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = WatchilySpacing.md, vertical = WatchilySpacing.sm),
        verticalArrangement = Arrangement.spacedBy(WatchilySpacing.md),
    ) {
        rows.forEach { row ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(WatchilySpacing.md),
            ) {
                row.forEach { _ ->
                    Box(
                        Modifier
                            .weight(1f)
                            .height(WatchilySpacing.librarySkeletonPosterHeight)
                            .clip(WatchilyShapes.large)
                            .background(placeholderColor),
                    )
                }
                if (row.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun LibrarySectionCard(
    section: LibrarySection,
    collapsed: Boolean,
    elevation: androidx.compose.ui.unit.Dp,
    listDragModifier: Modifier,
    itemsLoaded: Boolean,
    watchStatuses: Map<String, String>,
    membershipByTitle: Map<String, Set<String>>,
    userProviderIds: List<String>,
    canDragTitles: Boolean,
    onToggleCollapsed: () -> Unit,
    onOpenList: () -> Unit,
    onOpenTitle: (String) -> Unit,
    onMoveTitle: (listId: String, from: Int, to: Int) -> Unit,
    onToggleWatching: (String) -> Unit,
    onToggleFinished: (String) -> Unit,
    onBookmark: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var menuOpen by remember { mutableStateOf(false) }
    val count = section.titles.size
    val countLabel = when {
        !itemsLoaded -> "…"
        count == 1 -> stringResource(R.string.library_titles_count_one, count)
        else -> stringResource(R.string.library_titles_count, count)
    }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = WatchilySpacing.lg)
            .shadow(elevation, WatchilyShapes.large)
            .clip(WatchilyShapes.large)
            .border(WatchilySpacing.border, WatchilyColors.DarkBorder, WatchilyShapes.large)
            .background(scheme.surface.copy(alpha = 0.55f))
            .padding(vertical = WatchilySpacing.sm),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = WatchilySpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = {},
                modifier = listDragModifier,
            ) {
                Icon(
                    Icons.Default.DragIndicator,
                    contentDescription = stringResource(R.string.drag_to_reorder),
                    tint = scheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onToggleCollapsed) {
                Icon(
                    if (collapsed) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant,
                )
            }
            Text(
                text = section.list.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onToggleCollapsed),
            )
            Text(
                text = countLabel,
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(WatchilySpacing.radiusXl))
                    .background(scheme.surfaceVariant.copy(alpha = 0.8f))
                    .padding(
                        horizontal = WatchilySpacing.libraryBadgePadH,
                        vertical = WatchilySpacing.libraryBadgePadV,
                    ),
            )
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.library_list_menu),
                        tint = scheme.onSurfaceVariant,
                    )
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.library_see_all)) },
                        onClick = {
                            menuOpen = false
                            onOpenList()
                        },
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = !collapsed,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            when {
                !itemsLoaded -> {
                    LibraryTitleGridSkeleton(
                        placeholderColor = scheme.surfaceVariant.copy(alpha = 0.65f),
                    )
                }
                section.titles.isEmpty() -> {
                    Text(
                        text = stringResource(R.string.list_empty),
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(
                            horizontal = WatchilySpacing.lg,
                            vertical = WatchilySpacing.sm,
                        ),
                    )
                }
                else -> {
                    TitleGrid(
                        listId = section.list.id,
                        titles = section.titles,
                        watchStatuses = watchStatuses,
                        membershipByTitle = membershipByTitle,
                        userProviderIds = userProviderIds,
                        canDrag = canDragTitles,
                        onOpenTitle = onOpenTitle,
                        onMove = onMoveTitle,
                        onToggleWatching = onToggleWatching,
                        onToggleFinished = onToggleFinished,
                        onBookmark = onBookmark,
                    )
                }
            }
        }
    }
}

/** Vertical 2-column grid like PWA `grid-cols-2`. */
@Composable
private fun TitleGrid(
    listId: String,
    titles: List<com.watchily.android.core.model.TitleSummary>,
    watchStatuses: Map<String, String>,
    membershipByTitle: Map<String, Set<String>>,
    userProviderIds: List<String>,
    canDrag: Boolean,
    onOpenTitle: (String) -> Unit,
    onMove: (listId: String, from: Int, to: Int) -> Unit,
    onToggleWatching: (String) -> Unit,
    onToggleFinished: (String) -> Unit,
    onBookmark: (String) -> Unit,
) {
    // Title reorder within a vertical grid is deferred; list-level DnD remains on section headers.
    @Suppress("UNUSED_PARAMETER")
    val unusedCanDrag = canDrag
    @Suppress("UNUSED_PARAMETER")
    val unusedMove = onMove

    val rows = titles.chunked(2)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = WatchilySpacing.md, vertical = WatchilySpacing.sm),
        verticalArrangement = Arrangement.spacedBy(WatchilySpacing.md),
    ) {
        rows.forEach { rowTitles ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(WatchilySpacing.md),
            ) {
                rowTitles.forEach { title ->
                    val id = title.resolvedId()
                    // Titles shown inside a list section are bookmarked in that list (PWA parity).
                    val bookmarked = true
                    TitlePosterCard(
                        title = title,
                        onClick = { onOpenTitle(id) },
                        fillMaxWidth = true,
                        modifier = Modifier.weight(1f),
                        watchStatus = WatchStatuses.forTitle(title, watchStatuses),
                        bookmarked = bookmarked,
                        showActions = true,
                        showWatchNow = true,
                        userProviderIds = userProviderIds,
                        onToggleWatching = { onToggleWatching(id) },
                        onToggleFinished = { onToggleFinished(id) },
                        onToggleBookmark = { onBookmark(id) },
                    )
                }
                if (rowTitles.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterPanel(state: LibraryUiState, viewModel: LibraryViewModel) {
    val scheme = MaterialTheme.colorScheme
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    fun commitSearch() {
        keyboard?.hide()
        focusManager.clearFocus(force = true)
        viewModel.submitLibrarySearch()
    }
    Column(
        Modifier
            .padding(horizontal = WatchilySpacing.lg)
            .clip(WatchilyShapes.large)
            .border(WatchilySpacing.border, WatchilyColors.DarkBorder, WatchilyShapes.large)
            .background(scheme.surface.copy(alpha = 0.65f))
            .padding(WatchilySpacing.md),
        verticalArrangement = Arrangement.spacedBy(WatchilySpacing.md),
    ) {
        OutlinedTextField(
            value = state.query,
            onValueChange = viewModel::onQuery,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = null, tint = scheme.onSurfaceVariant)
            },
            placeholder = { Text(stringResource(R.string.library_find)) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = { commitSearch() },
                onDone = { commitSearch() },
            ),
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(WatchilySpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(WatchilySpacing.sm),
            ) {
                SortChip(stringResource(R.string.sort_custom), state.titleSort == TitleSort.Custom) {
                    viewModel.setTitleSort(TitleSort.Custom)
                }
                SortChip(stringResource(R.string.sort_asc), state.titleSort == TitleSort.Asc) {
                    viewModel.setTitleSort(TitleSort.Asc)
                }
                SortChip(stringResource(R.string.sort_desc), state.titleSort == TitleSort.Desc) {
                    viewModel.setTitleSort(TitleSort.Desc)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(WatchilySpacing.sm)) {
            CompactActionChip(stringResource(R.string.expand_all), viewModel::expandAll)
            CompactActionChip(stringResource(R.string.collapse_all), viewModel::collapseAll)
        }
        Text(
            stringResource(R.string.status),
            style = MaterialTheme.typography.labelLarge,
            color = scheme.onSurfaceVariant,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(WatchilySpacing.sm)) {
            SortChip(stringResource(R.string.filter_all), state.statusFilter == StatusFilter.All) {
                viewModel.setStatusFilter(StatusFilter.All)
            }
            SortChip(stringResource(R.string.filter_watching), state.statusFilter == StatusFilter.Watching) {
                viewModel.setStatusFilter(StatusFilter.Watching)
            }
            SortChip(stringResource(R.string.filter_finished), state.statusFilter == StatusFilter.Finished) {
                viewModel.setStatusFilter(StatusFilter.Finished)
            }
        }
        Text(
            stringResource(R.string.type),
            style = MaterialTheme.typography.labelLarge,
            color = scheme.onSurfaceVariant,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(WatchilySpacing.sm)) {
            SortChip(stringResource(R.string.filter_all), state.typeFilter == TypeFilter.All) {
                viewModel.setTypeFilter(TypeFilter.All)
            }
            SortChip(stringResource(R.string.filter_movies), state.typeFilter == TypeFilter.Movie) {
                viewModel.setTypeFilter(TypeFilter.Movie)
            }
            SortChip(stringResource(R.string.filter_series), state.typeFilter == TypeFilter.Series) {
                viewModel.setTypeFilter(TypeFilter.Series)
            }
        }
        if (state.userProviderIds.isNotEmpty()) {
            Text(
                stringResource(R.string.settings_providers),
                style = MaterialTheme.typography.labelLarge,
                color = scheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(WatchilySpacing.sm),
                verticalArrangement = Arrangement.spacedBy(WatchilySpacing.sm),
            ) {
                TextButton(onClick = viewModel::selectAllProviders) {
                    Text(stringResource(R.string.select_all))
                }
                state.userProviderIds.forEach { id ->
                    val platform = platformById(id)
                    val selected = id in state.activeProviderIds
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.toggleProvider(id) },
                        label = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(WatchilySpacing.xs),
                            ) {
                                if (platform != null) {
                                    PlatformBrandIcon(
                                        platform = platform,
                                        size = WatchilySpacing.platformIconSm,
                                        circular = true,
                                    )
                                }
                                Text(platform?.label ?: id.replace('_', ' '))
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = (platform?.color ?: scheme.primary).copy(alpha = 0.22f),
                            selectedLabelColor = scheme.onBackground,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactActionChip(label: String, onClick: () -> Unit) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .clip(WatchilyShapes.small)
            .border(WatchilySpacing.border, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), WatchilyShapes.small)
            .clickable(onClick = onClick)
            .padding(horizontal = WatchilySpacing.md, vertical = WatchilySpacing.sm),
    )
}

@Composable
private fun SortChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
            selectedLabelColor = MaterialTheme.colorScheme.onBackground,
        ),
    )
}

@ThemePreviews
@Composable
private fun LibraryScreenPreview() {
    WatchilyTheme {
        Surface(color = Color.Transparent) {
            Text(
                text = "Library",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(WatchilySpacing.lg),
            )
        }
    }
}
