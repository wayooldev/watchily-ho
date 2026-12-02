package com.watchily.tv.ui.popular

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.watchily.android.core.network.WatchilyApi
import com.watchily.tv.ui.components.TitleRow

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun PopularScreen(
    api: WatchilyApi,
    onOpenTitle: (String) -> Unit,
) {
    val vm: PopularViewModel = viewModel(factory = PopularViewModel.factory(api))
    val state by vm.state.collectAsState()
    LaunchedEffect(Unit) { vm.load() }

    Column(Modifier.padding(24.dp)) {
        if (state.error != null) Text(state.error.orEmpty())
        TitleRow(title = "Popular", titles = state.titles, onOpen = onOpenTitle)
    }
}
