package com.watchily.tv.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.watchily.android.core.model.TitleSummary
import com.watchily.android.core.network.WatchilyApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LibrarySection(
    val listId: String,
    val name: String,
    val titles: List<TitleSummary>,
)

data class LibraryState(
    val sections: List<LibrarySection> = emptyList(),
    val error: String? = null,
)

class LibraryViewModel(
    private val api: WatchilyApi,
) : ViewModel() {
    private val _state = MutableStateFlow(LibraryState())
    val state = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            runCatching {
                val lists = api.getLists().lists
                lists.map { list ->
                    val items = api.getListItems(list.id).items
                    val titles =
                        items.map { item ->
                            TitleSummary(
                                id = item.titleId,
                                titleId = item.titleId,
                                name = item.titleId,
                                type = item.titleType,
                            )
                        }
                    LibrarySection(list.id, list.name, titles)
                }
            }.onSuccess { sections ->
                _state.update { it.copy(sections = sections, error = null) }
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
                    LibraryViewModel(api) as T
            }
    }
}
