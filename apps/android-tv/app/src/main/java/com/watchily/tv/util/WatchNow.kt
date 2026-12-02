package com.watchily.tv.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.watchily.android.core.model.TitleSource

/**
 * Prefer Android deep link / intent URL; fall back to web URL in a browser.
 */
fun openWatchNow(context: Context, source: TitleSource): Boolean {
    val candidates =
        listOfNotNull(
            source.resolvedAndroidUrl(),
            source.url,
            source.webUrl,
        )
    for (url in candidates) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
            return true
        }
    }
    return false
}
