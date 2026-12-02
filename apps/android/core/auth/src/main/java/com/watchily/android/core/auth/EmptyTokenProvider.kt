package com.watchily.android.core.auth

/** No-op token provider for unsigned requests / tests. */
class EmptyTokenProvider : TokenProvider {
    override suspend fun getToken(): String? = null
}
