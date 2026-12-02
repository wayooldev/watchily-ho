package com.watchily.android.core.network

import com.watchily.android.core.auth.TokenProvider
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

fun createWatchilyApi(
    tokenProvider: TokenProvider,
    baseUrl: String,
): WatchilyApi {
    val json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
            explicitNulls = false
        }
    val client =
        HttpClient(OkHttp) {
            // Status checked in WatchilyApi.bodyOrThrow — avoid parsing 401 bodies as DTOs.
            expectSuccess = false
            install(ContentNegotiation) { json(json) }
            install(Logging) { level = LogLevel.INFO }
        }
    return WatchilyApi(client, tokenProvider, baseUrl.trimEnd('/'))
}
