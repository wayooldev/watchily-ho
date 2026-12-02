package com.watchily.tv.ui.title

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.watchily.android.core.model.TitleSource
import com.watchily.android.core.network.WatchilyApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TitleDetailState(
    val titleName: String? = null,
    val sources: List<TitleSource> = emptyList(),
    val error: String? = null,
)

class TitleDetailViewModel(
    private val api: WatchilyApi,
    private val titleId: String,
) : ViewModel() {
    private val _state = MutableStateFlow(TitleDetailState())
    val state = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            runCatching {
                val title = api.getTitle(titleId)
                val sources = api.getTitleSources(titleId).sources
                title to sources
            }.onSuccess { (title, sources) ->
                _state.update {
                    it.copy(
                        titleName = title.resolvedName().ifBlank { titleId },
                        sources = sources,
                        error = null,
                    )
                }
            }.onFailure { e ->
                _state.update { it.copy(error = e.message) }
            }
        }
    }

    companion object {
        fun factory(
            api: WatchilyApi,
            titleId: String,
        ) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                TitleDetailViewModel(api, titleId) as T
        }
    }
}
