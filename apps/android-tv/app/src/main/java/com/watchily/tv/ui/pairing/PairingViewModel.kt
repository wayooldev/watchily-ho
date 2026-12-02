package com.watchily.tv.ui.pairing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.clerk.api.Clerk
import com.clerk.api.network.serialization.ClerkResult
import com.clerk.api.signin.SignIn
import com.watchily.android.core.network.WatchilyApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PairingUiState(
    val code: String? = null,
    val error: String? = null,
    val paired: Boolean = false,
    val loading: Boolean = false,
)

class PairingViewModel(
    private val api: WatchilyApi,
) : ViewModel() {
    private val _state = MutableStateFlow(PairingUiState())
    val state: StateFlow<PairingUiState> = _state.asStateFlow()

    private var pollJob: Job? = null

    init {
        start()
    }

    fun start() {
        pollJob?.cancel()
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null, paired = false, code = null) }
            val started =
                runCatching { api.startPairing() }.getOrElse { e ->
                    _state.update {
                        it.copy(loading = false, error = e.message ?: "Network error")
                    }
                    return@launch
                }
            val code = started.code
            if (code.isNullOrBlank()) {
                _state.update {
                    it.copy(loading = false, error = started.error ?: "Could not get code")
                }
                return@launch
            }
            _state.update { it.copy(code = code, loading = false) }
            pollJob =
                viewModelScope.launch {
                    while (isActive) {
                        delay(2000)
                        val status =
                            runCatching { api.pairStatus(code) }.getOrNull() ?: continue
                        when (status.status) {
                            "paired" -> {
                                val token = status.exchangeToken
                                if (token != null) {
                                    exchange(code, token)
                                }
                                return@launch
                            }
                            "expired", "invalid" -> {
                                _state.update {
                                    it.copy(error = "Code expired. Get a new code.")
                                }
                                return@launch
                            }
                        }
                    }
                }
        }
    }

    private suspend fun exchange(code: String, exchangeToken: String) {
        val result =
            runCatching { api.exchangePair(code, exchangeToken) }.getOrElse { e ->
                _state.update { it.copy(error = e.message ?: "Exchange error") }
                return
            }
        val ticket = result.ticket
        if (result.ok != true || ticket.isNullOrBlank()) {
            _state.update { it.copy(error = result.error ?: "Exchange failed") }
            return
        }

        when (val signInResult = Clerk.auth.signInWithTicket(ticket)) {
            is ClerkResult.Success -> {
                val signIn = signInResult.value
                val sessionId = signIn.createdSessionId
                if (signIn.status == SignIn.Status.COMPLETE && sessionId != null) {
                    when (val active = Clerk.auth.setActive(sessionId = sessionId)) {
                        is ClerkResult.Success ->
                            _state.update { it.copy(paired = true, error = null) }
                        is ClerkResult.Failure ->
                            _state.update {
                                it.copy(
                                    error =
                                        active.error?.errors?.firstOrNull()?.message
                                            ?: active.throwable?.message
                                            ?: "setActive failed",
                                )
                            }
                        else -> _state.update { it.copy(error = "setActive failed") }
                    }
                } else {
                    _state.update { it.copy(error = "Sign-in incomplete") }
                }
            }
            is ClerkResult.Failure ->
                _state.update {
                    it.copy(
                        error =
                            signInResult.error?.errors?.firstOrNull()?.message
                                ?: signInResult.throwable?.message
                                ?: "Ticket redeem failed",
                    )
                }
            else -> _state.update { it.copy(error = "Ticket redeem failed") }
        }
    }

    companion object {
        fun factory(api: WatchilyApi) =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    PairingViewModel(api) as T
            }
    }
}
