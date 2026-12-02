package com.watchily.android.ui.lists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.watchily.android.core.model.ListSummary
import com.watchily.android.core.network.WatchilyApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ListsUiState(
    val lists: List<ListSummary> = emptyList(),
    val newListName: String = "",
    val error: String? = null,
)

class ListsViewModel (
    private val api: WatchilyApi,
) : ViewModel() {
    private val _state = MutableStateFlow(ListsUiState())
    val state = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            runCatching { api.getLists() }
                .onSuccess { res -> _state.update { it.copy(lists = res.lists) } }
                .onFailure { e -> _state.update { it.copy(error = e.message) } }
        }
    }

    fun onNewName(v: String) = _state.update { it.copy(newListName = v) }

    fun createList() {
        val name = _state.value.newListName.trim()
        if (name.isEmpty()) return
        viewModelScope.launch {
            runCatching { api.createList(name) }
                .onSuccess {
                    _state.update { it.copy(newListName = "") }
                    load()
                }
                .onFailure { e -> _state.update { it.copy(error = e.message) } }
        }
    }
}
