package com.watchily.android.core.network

/** Thrown when the Watchily API returns a non-success HTTP status. */
public class ApiException(
    val statusCode: Int,
    override val message: String,
) : Exception(message) {
    val isUnauthorized: Boolean get() = statusCode == 401
}
