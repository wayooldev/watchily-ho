package com.watchily.android.core.network

import com.watchily.android.core.auth.TokenProvider
import com.watchily.android.core.model.AddListItemBody
import com.watchily.android.core.model.AndroidPushRegisterBody
import com.watchily.android.core.model.CreateListBody
import com.watchily.android.core.model.EnrichTitlesBody
import com.watchily.android.core.model.LibraryPrefs
import com.watchily.android.core.model.AllLikesResponse
import com.watchily.android.core.model.LikeBody
import com.watchily.android.core.model.LikedCheckResponse
import com.watchily.android.core.model.ListItemsResponse
import com.watchily.android.core.model.ListSummary
import com.watchily.android.core.model.ListsResponse
import com.watchily.android.core.model.MembershipResponse
import com.watchily.android.core.model.OkResponse
import com.watchily.android.core.model.PagedTitlesResponse
import com.watchily.android.core.model.PairClaimBody
import com.watchily.android.core.model.PairClaimResponse
import com.watchily.android.core.model.PairExchangeBody
import com.watchily.android.core.model.PairExchangeResponse
import com.watchily.android.core.model.PairStartResponse
import com.watchily.android.core.model.PairStatusResponse
import com.watchily.android.core.model.Profile
import com.watchily.android.core.model.ProvidersResponse
import com.watchily.android.core.model.ReorderIdsBody
import com.watchily.android.core.model.SetWatchStatusBody
import com.watchily.android.core.model.TitleSourcesResponse
import com.watchily.android.core.model.TitleSummary
import com.watchily.android.core.model.TitlesResponse
import com.watchily.android.core.model.UpdateLibraryPrefsBody
import com.watchily.android.core.model.UpdateProvidersBody
import com.watchily.android.core.model.WatchStatuses
import com.watchily.android.core.model.WatchStatusesResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class WatchilyApi(
    private val client: HttpClient,
    private val tokenProvider: TokenProvider,
    private val baseUrl: String,
) {
    private suspend fun requireAuthHeader(): Pair<String, String> {
        val token = tokenProvider.getToken()
            ?: throw ApiException(401, "Not signed in")
        return HttpHeaders.Authorization to "Bearer $token"
    }

    private suspend inline fun <reified T> HttpResponse.bodyOrThrow(): T {
        if (!status.isSuccess()) {
            val detail = runCatching { bodyAsText() }.getOrNull().orEmpty()
            throw ApiException(
                status.value,
                detail.ifBlank { "HTTP ${status.value}" }.take(240),
            )
        }
        return body()
    }

    private suspend fun getAuth(path: String): HttpResponse =
        client.get("$baseUrl$path") {
            val auth = requireAuthHeader()
            header(auth.first, auth.second)
        }

    suspend fun getProfile(): Profile = getAuth("/api/profile").bodyOrThrow()

    suspend fun updateProfile(displayName: String?, countryCode: String?): Profile =
        client.patch("$baseUrl/api/profile") {
            val auth = requireAuthHeader()
            header(auth.first, auth.second)
            contentType(ContentType.Application.Json)
            setBody(
                buildJsonObject {
                    if (displayName != null) put("display_name", displayName)
                    if (countryCode != null) put("country_code", countryCode)
                },
            )
        }.bodyOrThrow()

    suspend fun getProviders(): ProvidersResponse =
        getAuth("/api/profile/providers").bodyOrThrow()

    suspend fun updateProviders(providerIds: List<String>): OkResponse =
        client.put("$baseUrl/api/profile/providers") {
            val auth = requireAuthHeader()
            header(auth.first, auth.second)
            contentType(ContentType.Application.Json)
            setBody(UpdateProvidersBody(providerIds = providerIds))
        }.bodyOrThrow()

    suspend fun getLists(): ListsResponse = getAuth("/api/lists").bodyOrThrow()

    suspend fun createList(name: String): ListSummary =
        client.post("$baseUrl/api/lists") {
            val auth = requireAuthHeader()
            header(auth.first, auth.second)
            contentType(ContentType.Application.Json)
            setBody(CreateListBody(name = name))
        }.bodyOrThrow()

    suspend fun getListItems(listId: String): ListItemsResponse =
        getAuth("/api/lists/$listId/items").bodyOrThrow()

    suspend fun addListItem(listId: String, titleId: String, titleType: String): OkResponse =
        client.post("$baseUrl/api/lists/$listId/items") {
            val auth = requireAuthHeader()
            header(auth.first, auth.second)
            contentType(ContentType.Application.Json)
            setBody(AddListItemBody(titleId = titleId, titleType = titleType))
        }.bodyOrThrow()

    suspend fun removeListItem(listId: String, titleId: String) {
        val response = client.delete("$baseUrl/api/lists/$listId/items") {
            val auth = requireAuthHeader()
            header(auth.first, auth.second)
            parameter("title_id", titleId)
        }
        if (!response.status.isSuccess()) {
            val detail = runCatching { response.bodyAsText() }.getOrNull().orEmpty()
            throw ApiException(
                response.status.value,
                detail.ifBlank { "HTTP ${response.status.value}" }.take(240),
            )
        }
    }

    suspend fun reorderLists(orderedIds: List<String>): OkResponse =
        client.patch("$baseUrl/api/lists/reorder") {
            val auth = requireAuthHeader()
            header(auth.first, auth.second)
            contentType(ContentType.Application.Json)
            setBody(ReorderIdsBody(orderedIds = orderedIds))
        }.bodyOrThrow()

    suspend fun reorderListItems(listId: String, orderedIds: List<String>): OkResponse =
        client.patch("$baseUrl/api/lists/$listId/items/reorder") {
            val auth = requireAuthHeader()
            header(auth.first, auth.second)
            contentType(ContentType.Application.Json)
            setBody(ReorderIdsBody(orderedIds = orderedIds))
        }.bodyOrThrow()

    suspend fun getLibraryPrefs(): LibraryPrefs =
        getAuth("/api/library/prefs").bodyOrThrow()

    suspend fun updateLibraryPrefs(statusFilter: String?, titleSort: String?): LibraryPrefs =
        client.patch("$baseUrl/api/library/prefs") {
            val auth = requireAuthHeader()
            header(auth.first, auth.second)
            contentType(ContentType.Application.Json)
            setBody(UpdateLibraryPrefsBody(statusFilter = statusFilter, titleSort = titleSort))
        }.bodyOrThrow()

    suspend fun getWatchStatuses(titleIds: List<String>): WatchStatusesResponse {
        val ids = titleIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (ids.isEmpty()) return WatchStatusesResponse()
        // API rejects > MAX_BATCH_SIZE; chunk like the PWA or statuses silently become {}.
        if (ids.size <= WatchStatuses.MAX_BATCH_SIZE) {
            return fetchWatchStatusesBatch(ids)
        }
        val merged = linkedMapOf<String, String>()
        for (batch in ids.chunked(WatchStatuses.MAX_BATCH_SIZE)) {
            merged.putAll(fetchWatchStatusesBatch(batch).statuses)
        }
        return WatchStatusesResponse(statuses = merged)
    }

    private suspend fun fetchWatchStatusesBatch(titleIds: List<String>): WatchStatusesResponse =
        client.get("$baseUrl/api/watch-status") {
            val auth = requireAuthHeader()
            header(auth.first, auth.second)
            parameter("ids", titleIds.joinToString(","))
        }.bodyOrThrow()

    suspend fun setWatchStatus(titleId: String, status: String): OkResponse =
        client.put("$baseUrl/api/watch-status") {
            val auth = requireAuthHeader()
            header(auth.first, auth.second)
            contentType(ContentType.Application.Json)
            setBody(SetWatchStatusBody(titleId = titleId, status = status))
        }.bodyOrThrow()

    suspend fun clearWatchStatus(titleId: String): OkResponse =
        client.delete("$baseUrl/api/watch-status") {
            val auth = requireAuthHeader()
            header(auth.first, auth.second)
            parameter("title_id", titleId)
        }.bodyOrThrow()

    suspend fun registerAndroidPush(deviceId: String, enabled: Boolean): OkResponse =
        client.post("$baseUrl/api/push/android") {
            val auth = requireAuthHeader()
            header(auth.first, auth.second)
            contentType(ContentType.Application.Json)
            setBody(AndroidPushRegisterBody(deviceId = deviceId, enabled = enabled))
        }.bodyOrThrow()

    suspend fun sendPushTest(): OkResponse =
        client.post("$baseUrl/api/push/test") {
            val auth = requireAuthHeader()
            header(auth.first, auth.second)
        }.bodyOrThrow()

    suspend fun isLiked(titleId: String): Boolean =
        client.get("$baseUrl/api/likes") {
            val auth = requireAuthHeader()
            header(auth.first, auth.second)
            parameter("title_id", titleId)
        }.bodyOrThrow<LikedCheckResponse>().liked

    suspend fun getLikedIds(): Set<String> =
        getAuth("/api/likes").bodyOrThrow<AllLikesResponse>().likes.map { it.titleId }.toSet()

    suspend fun likeTitle(titleId: String, titleType: String): OkResponse =
        client.post("$baseUrl/api/likes") {
            val auth = requireAuthHeader()
            header(auth.first, auth.second)
            contentType(ContentType.Application.Json)
            setBody(LikeBody(titleId = titleId, titleType = titleType))
        }.bodyOrThrow()

    suspend fun unlikeTitle(titleId: String): OkResponse =
        client.delete("$baseUrl/api/likes") {
            val auth = requireAuthHeader()
            header(auth.first, auth.second)
            parameter("title_id", titleId)
        }.bodyOrThrow()

    suspend fun getMembership(titleId: String): MembershipResponse =
        client.get("$baseUrl/api/lists/items") {
            val auth = requireAuthHeader()
            header(auth.first, auth.second)
            parameter("title_id", titleId)
        }.bodyOrThrow()

    suspend fun getMembershipBatch(titleIds: List<String>): MembershipResponse {
        val ids = titleIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (ids.isEmpty()) return MembershipResponse()
        if (ids.size <= WatchStatuses.MAX_BATCH_SIZE) {
            return fetchMembershipBatch(ids)
        }
        val merged = linkedMapOf<String, List<String>>()
        for (batch in ids.chunked(WatchStatuses.MAX_BATCH_SIZE)) {
            merged.putAll(fetchMembershipBatch(batch).listIdsByTitle)
        }
        return MembershipResponse(listIdsByTitle = merged)
    }

    private suspend fun fetchMembershipBatch(titleIds: List<String>): MembershipResponse =
        client.get("$baseUrl/api/lists/items") {
            val auth = requireAuthHeader()
            header(auth.first, auth.second)
            parameter("title_ids", titleIds.joinToString(","))
        }.bodyOrThrow()

    suspend fun searchTitles(
        query: String,
        country: String? = null,
        type: String? = null,
    ): TitlesResponse =
        client.get("$baseUrl/api/titles/search") {
            val auth = requireAuthHeader()
            header(auth.first, auth.second)
            parameter("q", query)
            if (!country.isNullOrBlank()) parameter("country", country)
            if (!type.isNullOrBlank()) parameter("type", type)
        }.bodyOrThrow()

    suspend fun popularTitles(
        type: String? = null,
        country: String? = null,
        page: Int = 1,
        pageSize: Int = 16,
    ): PagedTitlesResponse =
        client.get("$baseUrl/api/titles/popular") {
            val auth = requireAuthHeader()
            header(auth.first, auth.second)
            if (type != null) parameter("type", type)
            if (!country.isNullOrBlank()) parameter("country", country)
            parameter("page", page)
            parameter("pageSize", pageSize)
        }.bodyOrThrow()

    suspend fun enrichTitles(ids: List<String>, country: String? = null): TitlesResponse =
        client.post("$baseUrl/api/library/titles/enrich") {
            val auth = requireAuthHeader()
            header(auth.first, auth.second)
            contentType(ContentType.Application.Json)
            setBody(EnrichTitlesBody(ids = ids, country = country))
        }.bodyOrThrow()

    suspend fun getTitle(id: String): TitleSummary =
        client.get("$baseUrl/api/titles/$id") {
            val auth = requireAuthHeader()
            header(auth.first, auth.second)
        }.bodyOrThrow()

    suspend fun getTitleSources(id: String): TitleSourcesResponse =
        client.get("$baseUrl/api/titles/$id/sources") {
            val auth = requireAuthHeader()
            header(auth.first, auth.second)
        }.bodyOrThrow()

    suspend fun claimPairCode(code: String): PairClaimResponse =
        client.post("$baseUrl/api/auth/pair/claim") {
            val auth = requireAuthHeader()
            header(auth.first, auth.second)
            contentType(ContentType.Application.Json)
            setBody(PairClaimBody(code = code.trim().uppercase()))
        }.bodyOrThrow()

    suspend fun startPairing(): PairStartResponse =
        client.post("$baseUrl/api/auth/pair/start").bodyOrThrow()

    suspend fun pairStatus(code: String): PairStatusResponse =
        client.get("$baseUrl/api/auth/pair/status") {
            parameter("code", code)
        }.bodyOrThrow()

    suspend fun exchangePair(code: String, exchangeToken: String): PairExchangeResponse =
        client.post("$baseUrl/api/auth/pair/exchange") {
            contentType(ContentType.Application.Json)
            setBody(PairExchangeBody(code = code, exchangeToken = exchangeToken))
        }.bodyOrThrow()
}
