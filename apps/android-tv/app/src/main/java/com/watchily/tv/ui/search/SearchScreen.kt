package com.watchily.tv.ui.search

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.watchily.android.core.network.WatchilyApi
import com.watchily.tv.ui.components.TitleRow

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun SearchScreen(
    api: WatchilyApi,
    onOpenTitle: (String) -> Unit,
) {
    val vm: SearchViewModel = viewModel(factory = SearchViewModel.factory(api))
    val state by vm.state.collectAsState()

    Column(Modifier.padding(24.dp)) {
        Text("Search")
        BasicTextField(
            value = state.query,
            onValueChange = vm::onQueryChange,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
            textStyle = MaterialTheme.typography.titleLarge.copy(color = MaterialTheme.colorScheme.onBackground),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            singleLine = true,
            decorationBox = { inner ->
                if (state.query.isEmpty()) {
                    Text("Type to search…", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                }
                inner()
            },
        )
        if (state.error != null) Text(state.error.orEmpty())
        TitleRow(
            title = if (state.query.isBlank()) "Popular" else "Results",
            titles = state.titles,
            onOpen = onOpenTitle,
        )
    }
}
