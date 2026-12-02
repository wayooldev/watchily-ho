package com.watchily.android.auth

import android.util.Log
import com.clerk.api.Clerk
import com.clerk.api.network.serialization.ClerkResult
import com.clerk.api.session.GetTokenOptions
import com.clerk.api.session.fetchToken
import com.watchily.android.core.auth.TokenProvider

/** Phone TokenProvider: Clerk session JWT for `Authorization: Bearer`. */
class ClerkTokenProvider : TokenProvider {
    override suspend fun getToken(): String? {
        // Prefer a fresh token — short-lived session JWTs must not be cached by us.
        val options = GetTokenOptions(skipCache = true)
        when (val direct = Clerk.auth.getToken(options)) {
            is ClerkResult.Success -> {
                val jwt = direct.value
                if (jwt.isNotBlank()) {
                    Log.d(TAG, "token ok via Clerk.auth.getToken len=${jwt.length}")
                    return jwt
                }
            }
            is ClerkResult.Failure ->
                Log.w(TAG, "Clerk.auth.getToken failed: ${direct.error}")
        }
        val session = Clerk.session
        if (session == null) {
            Log.w(TAG, "no Clerk.session")
            return null
        }
        return when (val result = session.fetchToken(options)) {
            is ClerkResult.Success -> {
                val jwt = result.value.jwt
                Log.d(TAG, "token ok via session.fetchToken len=${jwt.length}")
                jwt
            }
            is ClerkResult.Failure -> {
                Log.w(TAG, "session.fetchToken failed: ${result.error}")
                null
            }
        }
    }

    private companion object {
        const val TAG = "WatchilyAuth"
    }
}
