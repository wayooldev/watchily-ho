package com.watchily.android.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.clerk.api.Clerk
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class MainViewModel : ViewModel() {
    val uiState: StateFlow<MainUiState> =
        combine(Clerk.isInitialized, Clerk.userFlow) { initialized, user ->
            when {
                !initialized -> MainUiState.Loading
                user != null -> MainUiState.SignedIn
                else -> MainUiState.SignedOut
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MainUiState.Loading)
}

sealed interface MainUiState {
    data object Loading : MainUiState
    data object SignedOut : MainUiState
    data object SignedIn : MainUiState
}
