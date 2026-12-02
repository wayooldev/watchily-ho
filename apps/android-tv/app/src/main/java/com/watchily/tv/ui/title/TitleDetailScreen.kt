package com.watchily.tv.ui.title

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.Button
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.watchily.android.core.network.WatchilyApi
import com.watchily.tv.R
import com.watchily.tv.util.openWatchNow

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TitleDetailScreen(
    api: WatchilyApi,
    titleId: String,
    onBack: () -> Unit,
) {
    val vm: TitleDetailViewModel =
        viewModel(key = titleId, factory = TitleDetailViewModel.factory(api, titleId))
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    LaunchedEffect(titleId) { vm.load() }

    Column(Modifier.padding(24.dp)) {
        Button(onClick = onBack) { Text("Back") }
        Text(state.titleName ?: titleId, modifier = Modifier.padding(top = 16.dp))
        if (state.error != null) Text(state.error.orEmpty())
        state.sources.forEach { source ->
            Button(
                onClick = { openWatchNow(context, source) },
                modifier = Modifier.padding(top = 8.dp),
            ) {
                Text("${stringResource(R.string.watch_now)} · ${source.resolvedName()}")
            }
        }
    }
}
