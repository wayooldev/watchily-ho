package com.watchily.android.ui.lists

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.watchily.android.R
import com.watchily.android.ui.theme.ThemePreviews
import com.watchily.android.ui.theme.WatchilySpacing
import com.watchily.android.ui.theme.WatchilyTheme
import com.watchily.android.ui.watchilyViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListsScreen(
    onOpenList: (String) -> Unit,
    viewModel: ListsViewModel = watchilyViewModel { ListsViewModel(it) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { Text(stringResource(R.string.nav_lists)) })
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = WatchilySpacing.lg),
            horizontalArrangement = Arrangement.spacedBy(WatchilySpacing.sm),
        ) {
            OutlinedTextField(
                value = state.newListName,
                onValueChange = viewModel::onNewName,
                modifier = Modifier.weight(1f),
                singleLine = true,
                label = { Text(stringResource(R.string.lists_new)) },
            )
            Button(onClick = viewModel::createList) { Text(stringResource(R.string.library_add)) }
        }
        LazyColumn(
            contentPadding = PaddingValues(WatchilySpacing.lg),
            verticalArrangement = Arrangement.spacedBy(WatchilySpacing.sm),
        ) {
            items(state.lists, key = { it.id }) { list ->
                Card(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onOpenList(list.id) },
                ) {
                    Column(Modifier.padding(WatchilySpacing.lg)) {
                        Text(list.name)
                        Text(stringResource(R.string.lists_items_count, list.itemCount ?: 0))
                    }
                }
            }
        }
        state.error?.let {
            Text(
                it,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(WatchilySpacing.lg),
            )
        }
    }
}

@ThemePreviews
@Composable
private fun ListsScreenPreview() {
    WatchilyTheme {
        Surface {
            Text(
                text = stringResource(R.string.nav_lists),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(WatchilySpacing.lg),
            )
        }
    }
}
