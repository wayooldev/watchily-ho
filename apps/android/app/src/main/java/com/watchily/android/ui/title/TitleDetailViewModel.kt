package com.watchily.android.ui.title

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.watchily.android.core.model.ListSummary
import com.watchily.android.core.model.TitleSource
import com.watchily.android.core.model.TitleSummary
import com.watchily.android.core.network.WatchilyApi
import com.watchily.android.ui.util.forWatchNow
import com.watchily.android.ui.util.toUiMessage
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TitleDetailUiState(
    val loading: Boolean = true,
    val title: TitleSummary? = null,
    val sources: List<TitleSource> = emptyList(),
    val liked: Boolean = false,
    val watchStatus: String? = null,
    val lists: List<ListSummary> = emptyList(),
    val membershipListIds: Set<String> = emptySet(),
    val userProviderIds: List<String> = emptyList(),
    val error: String? = null,
)

class TitleDetailViewModel(
    private val api: WatchilyApi,
    private val app: Application,
) : ViewModel() {
    private val _state = MutableStateFlow(TitleDetailUiState())
    val state = _state.asStateFlow()

    fun load(titleId: String) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            val title = runCatching { api.getTitle(titleId) }.getOrElse {
                _state.update { s -> s.copy(loading = false, error = it.toUiMessage(app)) }
                return@launch
            }
            coroutineScope {
                val sourcesDeferred = async {
                    runCatching { api.getTitleSources(titleId).sources }.getOrDefault(emptyList())
                }
                val likedDeferred = async { runCatching { api.isLiked(titleId) }.getOrDefault(false) }
                val statusDeferred = async {
                    runCatching { api.getWatchStatuses(listOf(titleId)).statuses[titleId] }.getOrNull()
                }
                val listsDeferred = async {
                    runCatching { api.getLists().lists }.getOrDefault(emptyList())
                }
                val membershipDeferred = async {
                    runCatching {
                        api.getMembership(titleId).listIdsByTitle[titleId].orEmpty().toSet()
                    }.getOrDefault(emptySet())
                }
                val providersDeferred = async {
                    runCatching { api.getProviders().selectedIds }.getOrDefault(emptyList())
                }
                val providerIds = providersDeferred.await()
                val rawSources = sourcesDeferred.await()
                val sources = rawSources.forWatchNow(providerIds)
                _state.update {
                    it.copy(
                        loading = false,
                        title = title,
                        sources = sources,
                        liked = likedDeferred.await(),
                        watchStatus = statusDeferred.await(),
                        lists = listsDeferred.await(),
                        membershipListIds = membershipDeferred.await(),
                        userProviderIds = providerIds,
                    )
                }
            }
        }
    }

    fun toggleLike() {
        val title = _state.value.title ?: return
        val titleId = title.resolvedId()
        val titleType = title.type ?: "movie"
        val currentlyLiked = _state.value.liked
        _state.update { it.copy(liked = !currentlyLiked) }
        viewModelScope.launch {
            runCatching {
                if (currentlyLiked) api.unlikeTitle(titleId)
                else api.likeTitle(titleId, titleType)
            }.onFailure { e ->
                _state.update { it.copy(liked = currentlyLiked, error = e.message) }
            }
        }
    }

    fun setWatchStatus(status: String?) {
        val titleId = _state.value.title?.resolvedId() ?: return
        val previous = _state.value.watchStatus
        _state.update { it.copy(watchStatus = status) }
        viewModelScope.launch {
            runCatching {
                if (status == null) api.clearWatchStatus(titleId)
                else api.setWatchStatus(titleId, status)
            }.onFailure { e ->
                _state.update { it.copy(watchStatus = previous, error = e.message) }
            }
        }
    }

    fun toggleListMembership(listId: String, add: Boolean) {
        val title = _state.value.title ?: return
        val titleId = title.resolvedId()
        val titleType = title.type ?: "movie"
        val previous = _state.value.membershipListIds
        val next = previous.toMutableSet().also {
            if (add) it.add(listId) else it.remove(listId)
        }
        _state.update { it.copy(membershipListIds = next) }
        viewModelScope.launch {
            runCatching {
                if (add) api.addListItem(listId, titleId, titleType)
                else api.removeListItem(listId, titleId)
            }.onFailure { e ->
                _state.update { it.copy(membershipListIds = previous, error = e.message) }
            }
        }
    }

    fun createList(name: String) {
        val title = _state.value.title ?: return
        viewModelScope.launch {
            runCatching {
                val created = api.createList(name)
                api.addListItem(created.id, title.resolvedId(), title.type ?: "movie")
                created
            }.onSuccess { created ->
                _state.update {
                    it.copy(
                        lists = it.lists + created,
                        membershipListIds = it.membershipListIds + created.id,
                    )
                }
            }.onFailure { e ->
                _state.update { it.copy(error = e.message) }
            }
        }
    }
}
