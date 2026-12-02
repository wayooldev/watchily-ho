package com.watchily.android.ui.util

import android.content.Context
import com.watchily.android.R
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

fun Throwable.isLikelyOffline(): Boolean =
    this is UnknownHostException ||
        this is SocketTimeoutException ||
        this is IOException ||
        cause?.let { it is UnknownHostException || it is IOException } == true

fun Throwable.toUiMessage(context: Context): String =
    when {
        isLikelyOffline() -> context.getString(R.string.error_offline)
        this is com.watchily.android.core.network.ApiException && this.isUnauthorized ->
            context.getString(R.string.error_unauthorized)
        else -> message?.takeIf { it.isNotBlank() } ?: context.getString(R.string.error_generic)
    }
