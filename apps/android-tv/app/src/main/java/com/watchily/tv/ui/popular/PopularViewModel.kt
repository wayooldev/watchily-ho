package com.watchily.tv.ui.popular

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.watchily.android.core.model.TitleSummary
import com.watchily.android.core.network.WatchilyApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PopularState(
    val titles: List<TitleSummary> = emptyList(),
    val error: String? = null,
)

class PopularViewModel(
    private val api: WatchilyApi,
) : ViewModel() {
    private val _state = MutableStateFlow(PopularState())
    val state = _state.asStateFlow()

    fun load() {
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
                    PopularViewModel(api) as T
            }
    }
}
