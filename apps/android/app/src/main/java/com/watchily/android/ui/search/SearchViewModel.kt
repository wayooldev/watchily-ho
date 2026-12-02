package com.watchily.android.ui.search

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.watchily.android.core.model.ListSummary
import com.watchily.android.core.model.PagedTitlesResponse
import com.watchily.android.core.model.TitleSummary
import com.watchily.android.core.network.WatchilyApi
import com.watchily.android.ui.util.toUiMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TypeFilter { All, Movies, Series }

data class SearchUiState(
    val draftQuery: String = "",
    val query: String = "",
    val results: List<TitleSummary> = emptyList(),
    val watchStatuses: Map<String, String> = emptyMap(),
    val membershipByTitle: Map<String, Set<String>> = emptyMap(),
    val lists: List<ListSummary> = emptyList(),
    val bookmarkTitleId: String? = null,
    val typeFilter: TypeFilter = TypeFilter.All,
    val filtersOpen: Boolean = false,
    val page: Int = 1,
    val hasMore: Boolean = false,
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val error: String? = null,
)

class SearchViewModel(
    private val api: WatchilyApi,
    private val app: Application,
) : ViewModel() {
    private val _state = MutableStateFlow(SearchUiState())
    val state = _state.asStateFlow()
    private var fetchJob: Job? = null
    private var country: String = "MX"

    fun loadPopular() {
        viewModelScope.launch {
            country = runCatching { api.getProfile().countryCode }.getOrNull() ?: country
            val lists = runCatching { api.getLists().lists.sortedBy { it.position ?: 0 } }
                .getOrDefault(emptyList())
            _state.update { it.copy(lists = lists) }
            fetch(reset = true)
        }
    }

    fun onDraftChange(q: String) = _state.update { it.copy(draftQuery = q) }

    fun submitSearch() {
        val q = _state.value.draftQuery.trim()
        _state.update { it.copy(query = q) }
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch { fetch(reset = true) }
    }

    fun toggleFilters() = _state.update { it.copy(filtersOpen = !it.filtersOpen) }

    fun setTypeFilter(filter: TypeFilter) {
        _state.update { it.copy(typeFilter = filter, filtersOpen = false) }
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch { fetch(reset = true) }
    }

    fun loadMore() {
        val s = _state.value
        if (s.loading || s.loadingMore || !s.hasMore || s.query.isNotBlank()) return
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch { fetch(reset = false) }
    }

    fun openBookmark(titleId: String) = _state.update { it.copy(bookmarkTitleId = titleId) }

    fun dismissBookmark() = _state.update { it.copy(bookmarkTitleId = null) }

    fun toggleWatching(titleId: String) {
        val current = _state.value.watchStatuses[titleId]
        setWatchStatus(titleId, if (current == "watching") null else "watching")
    }

    fun toggleFinished(titleId: String) {
        val current = _state.value.watchStatuses[titleId]
        setWatchStatus(titleId, if (current == "finished") null else "finished")
    }

    fun setWatchStatus(titleId: String, status: String?) {
        val previous = _state.value.watchStatuses
        val next = previous.toMutableMap()
        if (status == null) next.remove(titleId) else next[titleId] = status
        _state.update { it.copy(watchStatuses = next) }
        viewModelScope.launch {
            runCatching {
                if (status == null) api.clearWatchStatus(titleId)
                else api.setWatchStatus(titleId, status)
            }.onFailure {
                _state.update { s -> s.copy(watchStatuses = previous, error = it.message) }
            }
        }
    }

    fun toggleListMembership(titleId: String, listId: String, add: Boolean) {
        val previous = _state.value.membershipByTitle
        val next = previous.toMutableMap()
        val set = next[titleId].orEmpty().toMutableSet()
        if (add) set.add(listId) else set.remove(listId)
        next[titleId] = set
        _state.update { it.copy(membershipByTitle = next) }
        val titleType = _state.value.results
            .firstOrNull { it.resolvedId() == titleId }?.type ?: "movie"
        viewModelScope.launch {
            runCatching {
                if (add) api.addListItem(listId, titleId, titleType)
                else api.removeListItem(listId, titleId)
            }.onFailure {
                _state.update { s -> s.copy(membershipByTitle = previous, error = it.message) }
            }
        }
    }

    private suspend fun fetch(reset: Boolean) {
        val s = _state.value
        val typeParam = when (s.typeFilter) {
            TypeFilter.All -> null
            TypeFilter.Movies -> "movie"
            TypeFilter.Series -> "series"
        }
        val nextPage = if (reset) 1 else s.page + 1
        _state.update {
            it.copy(
                loading = reset,
                loadingMore = !reset,
                error = null,
            )
        }
        runCatching {
            if (s.query.isBlank()) {
                api.popularTitles(
                    type = typeParam,
                    country = country,
                    page = nextPage,
                )
            } else {
                val res = api.searchTitles(query = s.query, country = country, type = typeParam)
                PagedTitlesResponse(
                    titles = res.titles,
                    page = 1,
                    hasMore = false,
                )
            }
        }.onSuccess { page ->
            val merged = if (reset) {
                page.titles
            } else {
                (s.results + page.titles).distinctBy { it.resolvedId() }
            }
            val ids = merged.map { it.resolvedId() }.distinct()
            val (statuses, membership) = coroutineScope {
                val statusesDeferred = async {
                    runCatching { api.getWatchStatuses(ids).statuses }.getOrDefault(emptyMap())
                }
                val membershipDeferred = async {
                    runCatching {
                        api.getMembershipBatch(ids).listIdsByTitle
                            .mapValues { (_, listIds) -> listIds.toSet() }
                    }.getOrDefault(emptyMap())
                }
                statusesDeferred.await() to membershipDeferred.await()
            }
            _state.update {
                it.copy(
                    loading = false,
                    loadingMore = false,
                    results = merged,
                    watchStatuses = statuses,
                    membershipByTitle = membership,
                    page = page.page,
                    hasMore = page.hasMore && s.query.isBlank(),
                )
            }
        }.onFailure { e ->
            _state.update {
                it.copy(
                    loading = false,
                    loadingMore = false,
                    error = e.toUiMessage(app),
                )
            }
        }
    }
}
