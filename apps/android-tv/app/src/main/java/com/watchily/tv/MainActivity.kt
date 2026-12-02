package com.watchily.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.watchily.tv.ui.MainViewModel
import com.watchily.tv.ui.pairing.PairingScreen
import com.watchily.tv.ui.shell.TvShell
import com.watchily.tv.ui.theme.WatchilyTvTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as WatchilyTvApp
        setContent {
            WatchilyTvTheme {
                WatchilyTvRoot(app = app)
            }
        }
    }
}

@Composable
private fun WatchilyTvRoot(app: WatchilyTvApp) {
    val vm: MainViewModel =
        viewModel(factory = MainViewModel.factory(app.container.api))
    val signedIn by vm.signedIn.collectAsState()

    if (signedIn) {
        TvShell(api = app.container.api, onSignedOut = { vm.refreshAuth() })
    } else {
        PairingScreen(
            api = app.container.api,
            onPaired = { vm.refreshAuth() },
        )
    }
}
