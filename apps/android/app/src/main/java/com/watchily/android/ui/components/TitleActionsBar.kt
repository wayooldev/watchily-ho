package com.watchily.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.watchily.android.R
import com.watchily.android.core.model.ListSummary
import com.watchily.android.core.model.WatchStatuses
import com.watchily.android.ui.theme.WatchilyShapes
import com.watchily.android.ui.theme.WatchilySpacing

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TitleActionsBar(
    liked: Boolean,
    watchStatus: String?,
    lists: List<ListSummary>,
    membershipListIds: Set<String>,
    onToggleLike: () -> Unit,
    onSetWatchStatus: (String?) -> Unit,
    onToggleList: (listId: String, add: Boolean) -> Unit,
    onCreateList: (name: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var listsOpen by remember { mutableStateOf(false) }
    var newListName by remember { mutableStateOf("") }
    val scheme = MaterialTheme.colorScheme
    val bookmarked = membershipListIds.isNotEmpty()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(WatchilySpacing.sm),
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(WatchilySpacing.xs),
            verticalArrangement = Arrangement.spacedBy(WatchilySpacing.xs),
        ) {
            IconButton(onClick = onToggleLike) {
                Icon(
                    imageVector = if (liked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = stringResource(R.string.action_like),
                    tint = if (liked) scheme.error else scheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { listsOpen = true }) {
                Icon(
                    imageVector = if (bookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    contentDescription = stringResource(R.string.action_lists),
                    tint = if (bookmarked) scheme.primary else scheme.onSurfaceVariant,
                )
            }
            FilterChip(
                selected = WatchStatuses.isWatching(watchStatus),
                onClick = {
                    onSetWatchStatus(if (WatchStatuses.isWatching(watchStatus)) null else WatchStatuses.WATCHING)
                },
                label = { Text(stringResource(R.string.filter_watching)) },
                leadingIcon = {
                    Icon(Icons.Default.Visibility, contentDescription = null)
                },
                shape = WatchilyShapes.small,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = scheme.primaryContainer,
                    selectedLabelColor = scheme.onBackground,
                ),
            )
            FilterChip(
                selected = WatchStatuses.isFinished(watchStatus),
                onClick = {
                    onSetWatchStatus(
                        if (WatchStatuses.isFinished(watchStatus)) null else WatchStatuses.FINISHED,
                    )
                },
                label = { Text(stringResource(R.string.filter_finished)) },
                leadingIcon = {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null)
                },
                shape = WatchilyShapes.small,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = scheme.primaryContainer,
                    selectedLabelColor = scheme.onBackground,
                ),
            )
        }
    }

    if (listsOpen) {
        AlertDialog(
            onDismissRequest = { listsOpen = false },
            title = { Text(stringResource(R.string.action_lists)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(WatchilySpacing.sm)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(WatchilySpacing.sm)) {
                        lists.forEach { list ->
                            val selected = list.id in membershipListIds
                            FilterChip(
                                selected = selected,
                                onClick = { onToggleList(list.id, !selected) },
                                label = { Text(list.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = scheme.primaryContainer,
                                ),
                            )
                        }
                    }
                    OutlinedTextField(
                        value = newListName,
                        onValueChange = { newListName = it },
                        singleLine = true,
                        label = { Text(stringResource(R.string.library_create)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val name = newListName.trim()
                        if (name.isNotEmpty()) {
                            onCreateList(name)
                            newListName = ""
                        }
                    },
                ) { Text(stringResource(R.string.library_add)) }
            },
            dismissButton = {
                TextButton(onClick = { listsOpen = false }) {
                    Text(stringResource(R.string.back))
                }
            },
        )
    }
}
