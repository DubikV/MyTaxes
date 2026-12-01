package com.gmail.vanyadubik.homeassistant.featurehome.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gmail.vanyadubik.homeassistant.domen.usecase.AuthUseCase
import com.gmail.vanyadubik.homeassistant.featurehome.model.SettingsTab
import com.gmail.vanyadubik.homeassistant.featurehome.model.SettingsUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val authUseCase: AuthUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state

    fun onTabSelected(tab: SettingsTab) {
        _state.update { it.copy(selectedTab = tab) }
    }

    fun logout() {
        viewModelScope.launch { authUseCase.logout() }
    }
}
