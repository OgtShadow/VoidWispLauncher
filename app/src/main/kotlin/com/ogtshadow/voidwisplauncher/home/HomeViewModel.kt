package com.ogtshadow.voidwisplauncher.home

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class HomeUiState(
    val isHomeRoleAvailable: Boolean = false,
    val isDefaultHome: Boolean = false,
    val homeIntentId: Long = 0
)

class HomeViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState = _uiState.asStateFlow()

    fun updateHomeRole(isAvailable: Boolean, isHeld: Boolean) {
        _uiState.update {
            it.copy(isHomeRoleAvailable = isAvailable, isDefaultHome = isHeld)
        }
    }

    fun onHomeIntent() {
        _uiState.update { it.copy(homeIntentId = it.homeIntentId + 1) }
    }
}
