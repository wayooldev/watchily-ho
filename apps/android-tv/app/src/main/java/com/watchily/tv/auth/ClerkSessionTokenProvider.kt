package com.watchily.tv.auth

import com.clerk.api.Clerk
import com.clerk.api.network.serialization.ClerkResult
import com.clerk.api.session.fetchToken
import com.watchily.android.core.auth.TokenProvider

/** TV TokenProvider: JWT from Clerk session after pairing ticket redeem. */
class ClerkSessionTokenProvider : TokenProvider {
    override suspend fun getToken(): String? {
        val session = Clerk.session ?: return null
        return when (val result = session.fetchToken()) {
            is ClerkResult.Success -> result.value.jwt
            else -> null
        }
    }
}
