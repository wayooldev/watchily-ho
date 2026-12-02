package com.watchily.android.ui

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.watchily.android.WatchilyApp
import com.watchily.android.core.network.WatchilyApi
import com.watchily.android.watchilyContainer

@Composable
fun rememberWatchilyApi(): WatchilyApi {
    val app = LocalContext.current.applicationContext as WatchilyApp
    return app.container.api
}

@Composable
inline fun <reified VM : ViewModel> watchilyViewModel(
    crossinline create: (WatchilyApi) -> VM,
): VM {
    val api = rememberWatchilyApi()
    return viewModel(
        factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = create(api) as T
            },
    )
}

@Composable
inline fun <reified VM : ViewModel> watchilyAppViewModel(
    crossinline create: (WatchilyApi, Application) -> VM,
): VM {
    val app = LocalContext.current.applicationContext as Application
    val api = (app as WatchilyApp).container.api
    return viewModel(
        factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = create(api, app) as T
            },
    )
}

fun Application.requireWatchilyApi(): WatchilyApi = watchilyContainer.api
