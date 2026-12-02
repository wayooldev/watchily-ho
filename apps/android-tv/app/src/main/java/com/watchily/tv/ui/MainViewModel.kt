package com.watchily.tv.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.clerk.api.Clerk
import com.watchily.android.core.network.WatchilyApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class MainViewModel(
    @Suppress("unused") private val api: WatchilyApi,
) : ViewModel() {
    private val _signedIn = MutableStateFlow(Clerk.user != null)
    val signedIn: StateFlow<Boolean> = _signedIn.asStateFlow()

    init {
        viewModelScope.launch {
            combine(Clerk.isInitialized, Clerk.userFlow) { initialized, user ->
                initialized && user != null
            }.collect { _signedIn.value = it }
        }
    }

    fun refreshAuth() {
        _signedIn.value = Clerk.user != null
    }

    companion object {
        fun factory(api: WatchilyApi) =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    MainViewModel(api) as T
            }
    }
}
