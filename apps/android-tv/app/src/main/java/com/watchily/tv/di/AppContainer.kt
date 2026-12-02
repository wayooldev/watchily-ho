package com.watchily.tv.di

import android.content.Context
import com.watchily.android.core.auth.TokenProvider
import com.watchily.android.core.network.WatchilyApi
import com.watchily.android.core.network.createWatchilyApi
import com.watchily.tv.BuildConfig
import com.watchily.tv.auth.ClerkSessionTokenProvider

class AppContainer(context: Context) {
    val tokenProvider: TokenProvider = ClerkSessionTokenProvider()
    val api: WatchilyApi =
        createWatchilyApi(
            tokenProvider = tokenProvider,
            baseUrl = BuildConfig.API_BASE_URL,
        )
}
