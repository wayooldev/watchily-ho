package com.watchily.android.di

import android.content.Context
import com.watchily.android.BuildConfig
import com.watchily.android.auth.ClerkTokenProvider
import com.watchily.android.core.auth.TokenProvider
import com.watchily.android.core.network.WatchilyApi
import com.watchily.android.core.network.createWatchilyApi
import com.watchily.android.data.LibrarySnapshotStore

/** Manual DI graph (Hilt deferred until Clerk/Kotlin/Hilt matrix aligns). */
class AppContainer(
    context: Context,
) {
    val tokenProvider: TokenProvider = ClerkTokenProvider()
    val api: WatchilyApi =
        createWatchilyApi(
            tokenProvider = tokenProvider,
            baseUrl = BuildConfig.API_BASE_URL,
        )
    val librarySnapshotStore: LibrarySnapshotStore = LibrarySnapshotStore(context)
}
