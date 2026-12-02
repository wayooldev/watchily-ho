package com.watchily.android.ui.lists

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.watchily.android.R
import com.watchily.android.core.model.WatchStatuses
import com.watchily.android.ui.components.TitlePosterCard
import com.watchily.android.ui.theme.ThemePreviews
import com.watchily.android.ui.theme.WatchilySpacing
import com.watchily.android.ui.theme.WatchilyTheme
import com.watchily.android.ui.watchilyViewModel
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyGridState
import androidx.compose.material3.Surface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListDetailScreen(
    listId: String,
    onBack: () -> Unit,
    onOpenTitle: (String) -> Unit,
    viewModel: ListDetailViewModel = watchilyViewModel { ListDetailViewModel(it) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(listId) { viewModel.load(listId) }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(state.name.ifBlank { stringResource(R.string.nav_lists) }) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                }
            },
        )
        when {
            state.loading ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            state.titles.isEmpty() ->
                Text(
                    text = stringResource(R.string.list_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(WatchilySpacing.lg),
                )
            else -> {
                val gridState = rememberLazyGridState()
                val reorderableState = rememberReorderableLazyGridState(gridState) { from, to ->
                    val fromIndex = state.titles.indexOfFirst { it.resolvedId() == from.key }
                    val toIndex = state.titles.indexOfFirst { it.resolvedId() == to.key }
                    if (fromIndex >= 0 && toIndex >= 0) {
                        viewModel.move(fromIndex, toIndex)
                    }
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(WatchilySpacing.posterMinWidth),
                    state = gridState,
                    contentPadding = PaddingValues(WatchilySpacing.lg),
                    horizontalArrangement = Arrangement.spacedBy(WatchilySpacing.md),
                    verticalArrangement = Arrangement.spacedBy(WatchilySpacing.lg),
                ) {
                    items(state.titles, key = { it.resolvedId() }) { title ->
                        ReorderableItem(reorderableState, key = title.resolvedId()) { isDragging ->
                            val elevation by animateDpAsState(
                                if (isDragging) WatchilySpacing.dragElevation else WatchilySpacing.none,
                                label = "gridDrag",
                            )
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .shadow(elevation),
                            ) {
                                TitlePosterCard(
                                    title = title,
                                    onClick = { onOpenTitle(title.resolvedId()) },
                                    width = WatchilySpacing.posterCardMid,
                                    watchStatus = WatchStatuses.forTitle(title, state.watchStatuses),
                                    dragModifier = Modifier.longPressDraggableHandle(),
                                )
                                TextButton(onClick = { viewModel.remove(title.resolvedId()) }) {
                                    Text(stringResource(R.string.remove))
                                }
                            }
                        }
                    }
                }
            }
        }
        state.error?.let {
            Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(WatchilySpacing.lg))
        }
    }
}

@ThemePreviews
@Composable
private fun ListDetailScreenPreview() {
    WatchilyTheme {
        Surface {
            Text(
                text = "List",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(WatchilySpacing.lg),
            )
        }
    }
}
