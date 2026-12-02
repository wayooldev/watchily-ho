package com.watchily.android.core.auth

/**
 * Supplies a Clerk (or TV pairing) session JWT for Watchily API calls.
 * Phone app: Clerk-backed. Android TV: Sign-in Token session-backed.
 */
fun interface TokenProvider {
    suspend fun getToken(): String?
}
