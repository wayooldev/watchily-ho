package com.watchily.tv

import android.app.Application
import com.clerk.api.Clerk
import com.watchily.tv.di.AppContainer

class WatchilyTvApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        Clerk.initialize(
            this,
            publishableKey = BuildConfig.CLERK_PUBLISHABLE_KEY,
        )
        container = AppContainer(this)
    }
}
