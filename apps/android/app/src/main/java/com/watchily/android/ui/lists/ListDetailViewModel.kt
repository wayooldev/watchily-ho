package com.watchily.android.ui.lists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.watchily.android.core.model.TitleSummary
import com.watchily.android.core.model.WatchStatuses
import com.watchily.android.core.network.WatchilyApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ListDetailUiState(
    val name: String = "",
    val titles: List<TitleSummary> = emptyList(),
    val watchStatuses: Map<String, String> = emptyMap(),
    val loading: Boolean = true,
    val error: String? = null,
)

class ListDetailViewModel(
    private val api: WatchilyApi,
) : ViewModel() {
    private val _state = MutableStateFlow(ListDetailUiState())
    val state = _state.asStateFlow()
    private var listId: String = ""

    fun load(listId: String) {
        this.listId = listId
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatching {
                val listName = api.getLists().lists.firstOrNull { it.id == listId }?.name.orEmpty()
                val country = runCatching { api.getProfile().countryCode }.getOrNull() ?: "MX"
                val items = api.getListItems(listId).items
                val ids = items.map { it.titleId }.distinct()
                val titles = if (ids.isEmpty()) {
                    emptyList()
                } else {
                    val enriched = mutableListOf<TitleSummary>()
                    ids.chunked(24).forEach { batch ->
                        val res = runCatching { api.enrichTitles(batch, country) }.getOrNull()
                        if (res != null) {
                            enriched += WatchStatuses.indexEnrichedByRequestId(batch, res.titles).values
                        } else {
                            enriched += batch.map { id -> TitleSummary(id = id, titleId = id, name = id) }
                        }
                    }
                    val byId = enriched.associateBy { it.resolvedId() }
                    ids.mapNotNull { byId[it] }
                }
                val statuses = runCatching {
                    api.getWatchStatuses(titles.map { it.resolvedId() }).statuses
                }.getOrDefault(emptyMap())
                Triple(listName, titles, statuses)
            }.onSuccess { (name, titles, statuses) ->
                _state.update {
                    it.copy(loading = false, name = name, titles = titles, watchStatuses = statuses)
                }
            }.onFailure { e ->
                _state.update { it.copy(loading = false, error = e.message) }
            }
        }
    }

    fun remove(titleId: String) {
        val id = listId
        viewModelScope.launch {
            runCatching { api.removeListItem(id, titleId) }
                .onSuccess { load(id) }
        }
    }

    fun move(from: Int, to: Int) {
        val titles = _state.value.titles
        if (from !in titles.indices || to !in titles.indices || from == to) return
        val next = titles.toMutableList().also {
            val item = it.removeAt(from)
            it.add(to, item)
        }
        _state.update { it.copy(titles = next) }
        viewModelScope.launch {
            runCatching { api.reorderListItems(listId, next.map { it.resolvedId() }) }
                .onFailure {
                    _state.update { s -> s.copy(error = it.message) }
                    load(listId)
                }
        }
    }
}
