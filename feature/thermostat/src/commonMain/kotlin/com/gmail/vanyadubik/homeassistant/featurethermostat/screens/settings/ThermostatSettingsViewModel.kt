package com.gmail.vanyadubik.homeassistant.featurethermostat.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gmail.vanyadubik.homeassistant.domen.model.CloudRegion
import com.gmail.vanyadubik.homeassistant.domen.usecase.ThermostatUseCase
import com.gmail.vanyadubik.homeassistant.featurethermostat.model.ThermostatSettingsMessage
import com.gmail.vanyadubik.homeassistant.featurethermostat.model.ThermostatSettingsUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ThermostatSettingsViewModel(
    private val thermostatUseCase: ThermostatUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(ThermostatSettingsUiState())
    val state: StateFlow<ThermostatSettingsUiState> = _state

    init {
        viewModelScope.launch {
            _state.value = ThermostatSettingsUiState(
                region = thermostatUseCase.cloudRegion.first(),
                deviceId = thermostatUseCase.deviceId.first().orEmpty(),
                email = thermostatUseCase.cloudEmail.first().orEmpty(),
                hasSavedPassword = thermostatUseCase.isConfigured.first(),
                isLoaded = true,
            )
        }
    }

    fun onRegionChanged(value: CloudRegion) = _state.update { it.copy(region = value, message = null) }

    fun onDeviceIdChanged(value: String) = _state.update { it.copy(deviceId = value, message = null) }

    fun onEmailChanged(value: String) = _state.update { it.copy(email = value, message = null) }

    fun onPasswordChanged(value: String) = _state.update { it.copy(password = value, message = null) }

    fun save() {
        val current = _state.value
        viewModelScope.launch {
            val saved = thermostatUseCase.saveCloudConnection(
                region = current.region,
                deviceId = current.deviceId,
                email = current.email,
                password = current.password,
            )
            _state.update {
                if (saved) it.copy(message = ThermostatSettingsMessage.Saved, password = "", hasSavedPassword = true)
                else it.copy(message = ThermostatSettingsMessage.Invalid)
            }
        }
    }
}
