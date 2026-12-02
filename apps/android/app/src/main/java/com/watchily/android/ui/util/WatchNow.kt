package com.watchily.android.ui.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.watchily.android.core.model.TitleSource
import com.watchily.android.core.model.TitleSummary

/**
 * Prefer Streaming Availability `androidUrl` / `android_url`, then web URL.
 * Opens the native provider app when the deeplink is registered; else browser.
 */
fun TitleSummary.firstWatchUrl(userProviderIds: Collection<String> = emptyList()): String? {
    val source = sources.orEmpty().forWatchNow(userProviderIds).firstOrNull { s ->
        !s.watchTarget().isNullOrBlank()
    } ?: return null
    return source.watchTarget()
}

fun TitleSource.watchTarget(): String? =
    resolvedAndroidUrl()?.takeIf { it.isNotBlank() }
        ?: url?.takeIf { it.isNotBlank() }
        ?: webUrl?.takeIf { it.isNotBlank() }

fun Context.openWatchNow(url: String) {
    runCatching {
        startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    }
}
