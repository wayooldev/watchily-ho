package com.watchily.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.watchily.android.R
import com.watchily.android.core.model.ListSummary
import com.watchily.android.ui.theme.WatchilySpacing

@Composable
fun BookmarkListsDialog(
    lists: List<ListSummary>,
    membership: Set<String>,
    onToggle: (listId: String, add: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.action_lists)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(WatchilySpacing.xs)) {
                lists.forEach { list ->
                    val selected = list.id in membership
                    FilterChip(
                        selected = selected,
                        onClick = { onToggle(list.id, !selected) },
                        label = { Text(list.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onBackground,
                        ),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.settings_cancel))
            }
        },
    )
}
