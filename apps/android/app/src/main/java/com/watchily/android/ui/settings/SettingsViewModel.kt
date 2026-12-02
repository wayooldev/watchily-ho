package com.watchily.android.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.clerk.api.Clerk
import com.watchily.android.core.model.ProviderInfo
import com.watchily.android.core.network.WatchilyApi
import com.watchily.android.ui.components.SettingsPlatforms
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val loading: Boolean = true,
    val email: String = "",
    val signedInWithGoogle: Boolean = false,
    val countryCode: String = "MX",
    val savedCountryCode: String = "MX",
    val providers: List<ProviderInfo> = emptyList(),
    val selectedIds: Set<String> = emptySet(),
    val savedSelectedIds: Set<String> = emptySet(),
    val saving: Boolean = false,
    val message: String? = null,
    val error: String? = null,
)

class SettingsViewModel(
    private val api: WatchilyApi,
) : ViewModel() {
    private val _state = MutableStateFlow(SettingsUiState())
    val state = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null, message = null) }
            val clerkUser = Clerk.user
            val email = clerkUser?.primaryEmailAddress?.emailAddress
                ?: clerkUser?.emailAddresses?.firstOrNull()?.emailAddress
                ?: ""
            val google = clerkUser?.externalAccounts.orEmpty().any { account ->
                account.provider.contains("google", ignoreCase = true)
            }
            runCatching {
                val profile = api.getProfile()
                val providers = api.getProviders()
                val catalog = providers.providers.ifEmpty {
                    SettingsPlatforms.map { ProviderInfo(it.id, it.label) }
                }
                val country = profile.countryCode ?: "MX"
                val selected = providers.selectedIds.toSet()
                _state.update {
                    it.copy(
                        loading = false,
                        email = profile.email?.takeIf { e -> e.isNotBlank() } ?: email,
                        signedInWithGoogle = google,
                        countryCode = country,
                        savedCountryCode = country,
                        providers = catalog,
                        selectedIds = selected,
                        savedSelectedIds = selected,
                    )
                }
            }.onFailure { e ->
                _state.update {
                    it.copy(
                        loading = false,
                        email = email,
                        signedInWithGoogle = google,
                        providers = SettingsPlatforms.map { p -> ProviderInfo(p.id, p.label) },
                        error = e.message,
                    )
                }
            }
        }
    }

    fun onCountry(v: String) = _state.update { it.copy(countryCode = v.uppercase(), message = null) }

    fun toggleProvider(id: String) {
        _state.update {
            val next = it.selectedIds.toMutableSet()
            if (!next.add(id)) next.remove(id)
            it.copy(selectedIds = next, message = null)
        }
    }

    fun cancel() {
        _state.update {
            it.copy(
                countryCode = it.savedCountryCode,
                selectedIds = it.savedSelectedIds,
                message = null,
                error = null,
            )
        }
    }

    fun save() {
        viewModelScope.launch {
            val s = _state.value
            _state.update { it.copy(saving = true, error = null, message = null) }
            runCatching {
                api.updateProfile(displayName = null, countryCode = s.countryCode)
                api.updateProviders(s.selectedIds.toList())
            }.onSuccess {
                _state.update {
                    it.copy(
                        saving = false,
                        savedCountryCode = s.countryCode,
                        savedSelectedIds = s.selectedIds,
                        message = "Saved",
                    )
                }
            }.onFailure { e ->
                _state.update { it.copy(saving = false, error = e.message) }
            }
        }
    }
}
