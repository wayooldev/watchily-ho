package com.watchily.tv.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
fun SettingsScreen(
    api: WatchilyApi,
    onSignOut: () -> Unit,
) {
    val vm: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(api))
    val state by vm.state.collectAsState()
    LaunchedEffect(Unit) { vm.load() }

    Column(Modifier.padding(24.dp)) {
        Text(stringResource(R.string.nav_settings))
        Text("Country: ${state.countryCode ?: "—"}", modifier = Modifier.padding(top = 16.dp))
        Text("Providers: ${state.selectedProviders.joinToString()}", modifier = Modifier.padding(top = 8.dp))
        if (state.error != null) Text(state.error.orEmpty())
        Button(onClick = { vm.setCountry("MX") }, modifier = Modifier.padding(top = 16.dp)) {
            Text("Set MX")
        }
        Button(onClick = { vm.setCountry("US") }, modifier = Modifier.padding(top = 8.dp)) {
            Text("Set US")
        }
        Button(onClick = onSignOut, modifier = Modifier.padding(top = 24.dp)) {
            Text(stringResource(R.string.sign_out))
        }
    }
}
