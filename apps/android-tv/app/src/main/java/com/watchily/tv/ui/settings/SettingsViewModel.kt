package com.watchily.tv.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.watchily.android.core.network.WatchilyApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsState(
    val countryCode: String? = null,
    val selectedProviders: List<String> = emptyList(),
    val error: String? = null,
)

class SettingsViewModel(
    private val api: WatchilyApi,
) : ViewModel() {
    private val _state = MutableStateFlow(SettingsState())
    val state = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            runCatching {
                val profile = api.getProfile()
                val providers = api.getProviders()
                profile to providers
            }.onSuccess { (profile, providers) ->
                _state.update {
                    it.copy(
                        countryCode = profile.countryCode,
                        selectedProviders = providers.selectedIds,
                        error = null,
                    )
                }
            }.onFailure { e ->
                _state.update { it.copy(error = e.message) }
            }
        }
    }

    fun setCountry(code: String) {
        viewModelScope.launch {
            runCatching { api.updateProfile(displayName = null, countryCode = code) }
                .onSuccess { profile ->
                    _state.update { it.copy(countryCode = profile.countryCode, error = null) }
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
                    SettingsViewModel(api) as T
            }
    }
}
