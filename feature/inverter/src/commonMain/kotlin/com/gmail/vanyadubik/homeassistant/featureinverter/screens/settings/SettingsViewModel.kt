package com.gmail.vanyadubik.homeassistant.featureinverter.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gmail.vanyadubik.homeassistant.domen.model.CloudRegion
import com.gmail.vanyadubik.homeassistant.domen.model.InverterSource
import com.gmail.vanyadubik.homeassistant.domen.usecase.InverterUseCase
import com.gmail.vanyadubik.homeassistant.featureinverter.model.SettingsMessage
import com.gmail.vanyadubik.homeassistant.featureinverter.model.SettingsUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val inverterUseCase: InverterUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state

    init {
        viewModelScope.launch {
            val source = inverterUseCase.source.first()
            val local = inverterUseCase.localConnection.first()
            val cloud = inverterUseCase.cloudConnection.first()
            val tariff = inverterUseCase.tariff.first()
            val capacity = inverterUseCase.batteryCapacityKwh.first()
            val minVoltage = inverterUseCase.minGridVoltage.first()

            _state.value = SettingsUiState(
                source = source,
                host = local?.host.orEmpty(),
                loggerSerial = local?.loggerSerial?.toString().orEmpty(),
                tariff = tariff.toString(),
                batteryCapacity = capacity?.toString().orEmpty(),
                minGridVoltage = minVoltage?.toString().orEmpty(),
                cloudRegion = cloud?.region ?: CloudRegion.Eu,
                cloudEmail = cloud?.email.orEmpty(),
                hasSavedCloudPassword = cloud != null,
                isCloudAppConfigured = inverterUseCase.isCloudAppConfigured,
                isLoaded = true,
            )
        }
    }

    fun onSourceChanged(source: InverterSource) {
        _state.update { it.copy(source = source, message = null) }
        viewModelScope.launch { inverterUseCase.setSource(source) }
    }

    fun onHostChanged(value: String) = _state.update { it.copy(host = value, message = null) }

    fun onLoggerSerialChanged(value: String) = _state.update { it.copy(loggerSerial = value.filter(Char::isDigit), message = null) }

    fun onTariffChanged(value: String) = _state.update { it.copy(tariff = value, message = null) }

    fun onBatteryCapacityChanged(value: String) = _state.update { it.copy(batteryCapacity = value, message = null) }

    fun onMinGridVoltageChanged(value: String) = _state.update { it.copy(minGridVoltage = value, message = null) }

    fun onCloudRegionChanged(value: CloudRegion) = _state.update { it.copy(cloudRegion = value, message = null) }

    fun onCloudEmailChanged(value: String) = _state.update { it.copy(cloudEmail = value, message = null) }

    fun onCloudPasswordChanged(value: String) = _state.update { it.copy(cloudPassword = value, message = null) }

    fun save() {
        val current = _state.value
        viewModelScope.launch {
            val saved = when (current.source) {
                InverterSource.Local -> inverterUseCase.saveLocalConnection(current.host, current.loggerSerial)
                InverterSource.Cloud -> inverterUseCase.saveCloudConnection(
                    region = current.cloudRegion,
                    email = current.cloudEmail,
                    password = current.cloudPassword,
                )
            }
            current.tariff.replace(',', '.').toDoubleOrNull()?.takeIf { it >= 0 }?.let { inverterUseCase.setTariff(it) }
            // an empty or invalid value clears the capacity, the estimate of the charging time is then hidden
            inverterUseCase.setBatteryCapacity(current.batteryCapacity.replace(',', '.').toDoubleOrNull())
            // an empty or invalid value clears the minimum, the line is then not drawn on the voltage chart
            inverterUseCase.setMinGridVoltage(current.minGridVoltage.replace(',', '.').toDoubleOrNull())
            _state.update {
                when {
                    saved && current.source == InverterSource.Cloud ->
                        it.copy(message = SettingsMessage.Saved, cloudPassword = "", hasSavedCloudPassword = true)
                    saved -> it.copy(message = SettingsMessage.Saved)
                    current.source == InverterSource.Cloud -> it.copy(message = SettingsMessage.InvalidCloud)
                    else -> it.copy(message = SettingsMessage.InvalidLocal)
                }
            }
        }
    }
}
