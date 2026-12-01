package com.gmail.vanyadubik.homeassistant.featureinverter.screens.battery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gmail.vanyadubik.homeassistant.domen.usecase.InverterUseCase
import com.gmail.vanyadubik.homeassistant.featureinverter.model.BatteryUiState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class BatteryViewModel(inverterUseCase: InverterUseCase) : ViewModel() {

    val state: StateFlow<BatteryUiState> = combine(
        inverterUseCase.batteryCapacityKwh,
        inverterUseCase.observeSocToday(),
    ) { capacity, socToday -> BatteryUiState(capacity, socToday) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), BatteryUiState())

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
