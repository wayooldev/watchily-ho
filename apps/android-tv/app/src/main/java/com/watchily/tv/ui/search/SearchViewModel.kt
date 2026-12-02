package com.watchily.tv.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.watchily.android.core.model.TitleSummary
import com.watchily.android.core.network.WatchilyApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchState(
    val query: String = "",
    val titles: List<TitleSummary> = emptyList(),
    val error: String? = null,
)

class SearchViewModel(
    private val api: WatchilyApi,
) : ViewModel() {
    private val _state = MutableStateFlow(SearchState())
    val state = _state.asStateFlow()
    private var searchJob: Job? = null

    init {
        loadPopular()
    }

    fun onQueryChange(q: String) {
        _state.update { it.copy(query = q) }
        searchJob?.cancel()
        if (q.isBlank()) {
            loadPopular()
            return
        }
        searchJob =
            viewModelScope.launch {
                delay(350)
                runCatching { api.searchTitles(q) }
                    .onSuccess { res ->
                        _state.update { it.copy(titles = res.titles, error = null) }
                    }.onFailure { e ->
                        _state.update { it.copy(error = e.message) }
                    }
            }
    }

    private fun loadPopular() {
        viewModelScope.launch {
            runCatching { api.popularTitles() }
                .onSuccess { res ->
                    _state.update { it.copy(titles = res.titles, error = null) }
                }.onFailure { e ->
                    _state.update { it.copy(error = e.message) }
                }
        }
    }

    companion object {
        fun factory(api: WatchilyApi) =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    SearchViewModel(api) as T
            }
    }
}
