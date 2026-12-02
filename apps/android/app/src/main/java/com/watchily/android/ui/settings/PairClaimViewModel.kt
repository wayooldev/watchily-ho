package com.watchily.android.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.watchily.android.R
import com.watchily.android.core.network.WatchilyApi
import com.watchily.android.ui.util.isLikelyOffline
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PairClaimUiState(
    val code: String = "",
    val loading: Boolean = false,
    val message: String? = null,
    val error: String? = null,
)

class PairClaimViewModel(
    private val api: WatchilyApi,
    app: Application,
) : AndroidViewModel(app) {
    private val _state = MutableStateFlow(PairClaimUiState())
    val state = _state.asStateFlow()

    fun onCode(v: String) = _state.update { it.copy(code = v.uppercase()) }

    fun claim() {
        val code = _state.value.code.trim()
        if (code.isEmpty()) {
            _state.update {
                it.copy(error = getApplication<Application>().getString(R.string.pair_enter_code))
            }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null, message = null) }
            runCatching { api.claimPairCode(code) }
                .onSuccess { res ->
                    if (res.error != null) {
                        _state.update {
                            it.copy(loading = false, error = res.error)
                        }
                    } else {
                        _state.update {
                            it.copy(
                                loading = false,
                                message = getApplication<Application>().getString(R.string.pair_success),
                            )
                        }
                    }
                }
                .onFailure { e ->
                    val app = getApplication<Application>()
                    val msg = when {
                        e.isLikelyOffline() -> app.getString(R.string.error_offline)
                        else -> e.message ?: app.getString(R.string.error_generic)
                    }
                    _state.update { it.copy(loading = false, error = msg) }
                }
        }
    }
}
