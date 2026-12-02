package com.watchily.android

import android.app.Application
import android.content.Context
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.clerk.api.Clerk
import com.watchily.android.di.AppContainer
import com.watchily.android.image.WatchilyImageLoader
import com.watchily.android.ui.locale.LocaleStore

class WatchilyApp : Application(), ImageLoaderFactory {
    lateinit var container: AppContainer
        private set
    lateinit var localeStore: LocaleStore
        private set

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(LocaleStore.wrap(base))
    }

    override fun onCreate() {
        super.onCreate()
        localeStore = LocaleStore(this)
        // Persist + sync AppCompat per-app locales (settings → EN/ES).
        localeStore.applyCurrent()
        Clerk.initialize(
            this,
            publishableKey = BuildConfig.CLERK_PUBLISHABLE_KEY,
        )
        container = AppContainer(this)
    }

    override fun newImageLoader(): ImageLoader = WatchilyImageLoader.create(this)
}

val Application.watchilyContainer: AppContainer
    get() = (this as WatchilyApp).container
