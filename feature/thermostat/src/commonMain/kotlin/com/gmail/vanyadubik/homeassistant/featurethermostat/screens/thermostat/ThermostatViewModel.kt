package com.gmail.vanyadubik.homeassistant.featurethermostat.screens.thermostat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gmail.vanyadubik.homeassistant.commonui.utils.localizedMessage
import com.gmail.vanyadubik.homeassistant.domen.model.ResultState
import com.gmail.vanyadubik.homeassistant.domen.model.ThermostatMode
import com.gmail.vanyadubik.homeassistant.domen.usecase.ThermostatUseCase
import com.gmail.vanyadubik.homeassistant.featurethermostat.model.ThermostatStatus
import com.gmail.vanyadubik.homeassistant.featurethermostat.model.ThermostatUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Live state of the thermostat, shared by the card on the inverter overview and the thermostat screen. */
class ThermostatViewModel(
    private val thermostatUseCase: ThermostatUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(ThermostatUiState())
    val state: StateFlow<ThermostatUiState> = _state

    private var lastAction: (suspend () -> ResultState<Boolean>)? = null

    init {
        // loads once and again whenever the connection is changed in the settings
        viewModelScope.launch {
            combine(
                thermostatUseCase.cloudRegion,
                thermostatUseCase.deviceId,
                thermostatUseCase.cloudEmail,
                thermostatUseCase.isConfigured,
            ) { region, deviceId, email, configured -> listOf(region, deviceId, email, configured) }
                .distinctUntilChanged()
                .collect { refresh() }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            if (!thermostatUseCase.isConfigured.first()) {
                _state.update { ThermostatUiState(status = ThermostatStatus.NotConfigured) }
                return@launch
            }
            // the last reading stays on screen while the new one is loaded
            _state.update { it.copy(status = ThermostatStatus.Loading) }
            when (val result = thermostatUseCase.fetchSnapshot()) {
                is ResultState.Success ->
                    _state.update { it.copy(status = ThermostatStatus.Ready, snapshot = result.data, errorMessage = null) }
                is ResultState.Error -> {
                    val text = result.localizedMessage()
                    _state.update { it.copy(status = ThermostatStatus.Error, errorMessage = text) }
                }
                else -> Unit
            }
        }
    }

    fun adjustTargetTemperature(delta: Double) {
        val current = _state.value.snapshot?.targetTemperature ?: return
        val target = (current + delta).coerceIn(MIN_TEMPERATURE, MAX_TEMPERATURE)
        runAction { thermostatUseCase.setTargetTemperature(target) }
    }

    fun setMode(mode: ThermostatMode) {
        runAction { thermostatUseCase.setHvacMode(mode) }
    }

    fun retryLastAction() {
        lastAction?.let(::runAction)
    }

    fun dismissActionError() {
        lastAction = null
        _state.update { it.copy(actionError = null) }
    }

    private fun runAction(action: suspend () -> ResultState<Boolean>) {
        lastAction = action
        viewModelScope.launch {
            _state.update { it.copy(isSending = true, actionError = null) }
            when (val result = action()) {
                is ResultState.Success -> {
                    lastAction = null
                    _state.update { it.copy(isSending = false) }
                    refresh()
                }
                is ResultState.Error -> {
                    val text = result.localizedMessage()
                    _state.update { it.copy(isSending = false, actionError = text) }
                }
                else -> _state.update { it.copy(isSending = false) }
            }
        }
    }

    companion object {
        const val TEMPERATURE_STEP = 0.5
        private const val MIN_TEMPERATURE = 5.0
        private const val MAX_TEMPERATURE = 35.0
    }
}
