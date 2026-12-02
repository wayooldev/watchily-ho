package com.watchily.android.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Profile(
    /** Optional so error/empty JSON bodies do not crash deserialization; prefer HTTP status checks. */
    val id: String? = null,
    val email: String? = null,
    @SerialName("display_name") val displayName: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("country_code") val countryCode: String? = null,
)

@Serializable
data class ProviderInfo(val id: String, val name: String)

@Serializable
data class ProvidersResponse(
    val providers: List<ProviderInfo> = emptyList(),
    val selectedIds: List<String> = emptyList(),
)

@Serializable
data class ListSummary(
    val id: String,
    val name: String,
    @SerialName("is_public") val isPublic: Boolean? = false,
    @SerialName("created_at") val createdAt: String? = null,
    val position: Int? = 0,
    @SerialName("item_count") val itemCount: Int? = 0,
)

@Serializable
data class ListsResponse(val lists: List<ListSummary> = emptyList())

@Serializable
data class CreateListBody(
    val name: String,
    @SerialName("is_public") val isPublic: Boolean = false,
)

@Serializable
data class ListItem(
    val id: String? = null,
    @SerialName("title_id") val titleId: String,
    @SerialName("title_type") val titleType: String,
    @SerialName("added_at") val addedAt: String? = null,
    val position: Int? = null,
)

@Serializable
data class ListItemsResponse(val items: List<ListItem> = emptyList())

@Serializable
data class AddListItemBody(
    @SerialName("title_id") val titleId: String,
    @SerialName("title_type") val titleType: String,
)

@Serializable
data class TitleSource(
    val name: String? = null,
    @SerialName("providerName") val providerName: String? = null,
    val type: String? = null,
    val url: String? = null,
    @SerialName("androidUrl") val androidUrl: String? = null,
    @SerialName("android_url") val androidUrlAlt: String? = null,
    @SerialName("web_url") val webUrl: String? = null,
) {
    fun resolvedName(): String = name ?: providerName ?: "Watch"
    fun resolvedAndroidUrl(): String? = androidUrl ?: androidUrlAlt
}

@Serializable
data class TitleSummary(
    val id: String? = null,
    @SerialName("title_id") val titleId: String? = null,
    val name: String? = null,
    val title: String? = null,
    val type: String? = null,
    @SerialName("poster") val poster: String? = null,
    @SerialName("poster_url") val posterUrl: String? = null,
    @SerialName("backdrop") val backdrop: String? = null,
    @SerialName("overview") val overview: String? = null,
    @SerialName("year") val year: Int? = null,
    @SerialName("imdbRating") val imdbRating: Double? = null,
    @SerialName("rottenTomatoesRating") val rottenTomatoesRating: Int? = null,
    @SerialName("genres") val genres: List<String>? = null,
    val sources: List<TitleSource>? = null,
) {
    fun resolvedId(): String = id ?: titleId.orEmpty()
    fun resolvedName(): String = name ?: title.orEmpty()
    fun resolvedPoster(): String? = posterUrl ?: poster
}

@Serializable
data class EnrichTitlesBody(
    val ids: List<String>,
    val country: String? = null,
)

@Serializable
data class TitlesResponse(val titles: List<TitleSummary> = emptyList())

@Serializable
data class PagedTitlesResponse(
    val titles: List<TitleSummary> = emptyList(),
    val page: Int = 1,
    val hasMore: Boolean = false,
)

@Serializable
data class TitleSourcesResponse(
    val sources: List<TitleSource> = emptyList(),
)

@Serializable
data class PairClaimBody(val code: String)

@Serializable
data class PairClaimResponse(
    val ok: Boolean? = null,
    val error: String? = null,
)

@Serializable
data class PairStartResponse(
    val code: String? = null,
    val error: String? = null,
)

@Serializable
data class PairStatusResponse(
    val status: String,
    @SerialName("exchange_token") val exchangeToken: String? = null,
    val error: String? = null,
)

@Serializable
data class PairExchangeBody(
    val code: String,
    @SerialName("exchange_token") val exchangeToken: String,
)

@Serializable
data class PairExchangeResponse(
    val ok: Boolean? = null,
    val ticket: String? = null,
    val error: String? = null,
)

@Serializable
data class OkResponse(val ok: Boolean = true)

@Serializable
data class UpdateProvidersBody(val providerIds: List<String>)

@Serializable
data class ReorderIdsBody(val orderedIds: List<String>)

@Serializable
data class LibraryPrefs(
    val statusFilter: String = "all",
    val titleSort: String = "custom",
)

@Serializable
data class UpdateLibraryPrefsBody(
    val statusFilter: String? = null,
    val titleSort: String? = null,
)

@Serializable
data class WatchStatusesResponse(
    val statuses: Map<String, String> = emptyMap(),
)

@Serializable
data class SetWatchStatusBody(
    @SerialName("title_id") val titleId: String,
    val status: String,
)

@Serializable
data class AndroidPushRegisterBody(
    val deviceId: String,
    val enabled: Boolean = true,
)

@Serializable
data class LikedCheckResponse(val liked: Boolean = false)

@Serializable
data class LikeRow(
    @SerialName("title_id") val titleId: String,
    @SerialName("title_type") val titleType: String? = null,
)

@Serializable
data class AllLikesResponse(val likes: List<LikeRow> = emptyList())

@Serializable
data class LikeBody(
    @SerialName("title_id") val titleId: String,
    @SerialName("title_type") val titleType: String,
)

@Serializable
data class MembershipResponse(
    val listIdsByTitle: Map<String, List<String>> = emptyMap(),
)
