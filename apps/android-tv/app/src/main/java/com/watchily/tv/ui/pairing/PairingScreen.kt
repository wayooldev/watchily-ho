package com.watchily.tv.ui.pairing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.Button
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.watchily.android.core.network.WatchilyApi
import com.watchily.tv.R

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun PairingScreen(
    api: WatchilyApi,
    onPaired: () -> Unit,
) {
    val vm: PairingViewModel = viewModel(factory = PairingViewModel.factory(api))
    val state by vm.state.collectAsState()

    LaunchedEffect(state.paired) {
        if (state.paired) onPaired()
    }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(48.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = stringResource(R.string.pair_title))
        Text(
            text = stringResource(R.string.pair_hint),
            modifier = Modifier.padding(top = 16.dp),
        )
        Text(
            text = state.code ?: "······",
            modifier = Modifier.padding(vertical = 32.dp),
        )
        if (state.error != null) {
            Text(text = state.error.orEmpty())
        } else {
            Text(text = stringResource(R.string.pair_waiting))
        }
        Button(
            onClick = { vm.start() },
            modifier = Modifier.padding(top = 24.dp),
        ) {
            Text(stringResource(R.string.pair_retry))
        }
    }
}
