package com.gmail.vanyadubik.homeassistant.domen.usecase

import com.gmail.vanyadubik.homeassistant.common.utils.sha256Hex
import com.gmail.vanyadubik.homeassistant.domen.model.CloudRegion
import com.gmail.vanyadubik.homeassistant.domen.model.ErrorCode
import com.gmail.vanyadubik.homeassistant.domen.model.PreferenceKey
import com.gmail.vanyadubik.homeassistant.domen.model.ResultState
import com.gmail.vanyadubik.homeassistant.domen.model.ThermostatMode
import com.gmail.vanyadubik.homeassistant.domen.model.ThermostatSnapshot
import com.gmail.vanyadubik.homeassistant.domen.repository.ThermostatRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class ThermostatUseCase(
    private val thermostatRepository: ThermostatRepository,
    private val dataStoreUseCase: DataStoreUseCase,
) {
    val cloudRegion: Flow<CloudRegion> = dataStoreUseCase.getPreference(PreferenceKey.ThermostatCloudRegionKey)
        .map { region -> CloudRegion.entries.firstOrNull { it.name == region } ?: CloudRegion.Eu }
        .distinctUntilChanged()

    val clientId: Flow<String?> = dataStoreUseCase.getPreference(PreferenceKey.ThermostatClientId).distinctUntilChanged()
    val clientSecret: Flow<String?> = dataStoreUseCase.getPreference(PreferenceKey.ThermostatClientSecret).distinctUntilChanged()
    val deviceId: Flow<String?> = dataStoreUseCase.getPreference(PreferenceKey.ThermostatDeviceId).distinctUntilChanged()
    val cloudEmail: Flow<String?> = dataStoreUseCase.getPreference(PreferenceKey.ThermostatCloudEmail).distinctUntilChanged()
    private val cloudPasswordHash: Flow<String?> = dataStoreUseCase.getPreference(PreferenceKey.ThermostatCloudPasswordHash).distinctUntilChanged()

    val isConfigured: Flow<Boolean> = combine(cloudEmail, cloudPasswordHash) { email, passHash ->
        !email.isNullOrBlank() && !passHash.isNullOrBlank()
    }.distinctUntilChanged()

    suspend fun fetchSnapshot(): ResultState<ThermostatSnapshot> {
        val region = cloudRegion.first()
        val cId = clientId.first().orEmpty()
        val cSecret = clientSecret.first().orEmpty()
        val devId = deviceId.first().orEmpty()
        val email = cloudEmail.first().orEmpty()
        val passHash = cloudPasswordHash.first().orEmpty()

        if (email.isBlank() || passHash.isBlank()) {
            return ResultState.Error(message = "Engo Cloud connection is not configured", code = ErrorCode.ThermostatNotConfigured)
        }

        return thermostatRepository.getThermostatStatus(
            region = region,
            clientId = cId,
            clientSecret = cSecret,
            deviceId = devId,
            email = email,
            passwordHash = passHash,
        )
    }

    suspend fun setTargetTemperature(temperature: Double): ResultState<Boolean> {
        val region = cloudRegion.first()
        val cId = clientId.first().orEmpty()
        val cSecret = clientSecret.first().orEmpty()
        val devId = deviceId.first().orEmpty()
        val email = cloudEmail.first().orEmpty()
        val passHash = cloudPasswordHash.first().orEmpty()

        if (email.isBlank() || passHash.isBlank()) {
            return ResultState.Error(message = "Engo Cloud connection is not configured", code = ErrorCode.ThermostatNotConfigured)
        }
        return thermostatRepository.setTargetTemperature(region, cId, cSecret, devId, email, passHash, temperature)
    }

    suspend fun setHvacMode(mode: ThermostatMode): ResultState<Boolean> {
        val region = cloudRegion.first()
        val cId = clientId.first().orEmpty()
        val cSecret = clientSecret.first().orEmpty()
        val devId = deviceId.first().orEmpty()
        val email = cloudEmail.first().orEmpty()
        val passHash = cloudPasswordHash.first().orEmpty()

        if (email.isBlank() || passHash.isBlank()) {
            return ResultState.Error(message = "Engo Cloud connection is not configured", code = ErrorCode.ThermostatNotConfigured)
        }
        return thermostatRepository.setHvacMode(region, cId, cSecret, devId, email, passHash, mode)
    }

    suspend fun saveCloudConnection(
        region: CloudRegion,
        clientId: String = "",
        clientSecret: String = "",
        deviceId: String = "",
        email: String,
        password: String,
    ): Boolean {
        val cleanEmail = email.trim()
        val cleanPassword = password.trim()
        val cleanClientId = clientId.trim()
        val cleanClientSecret = clientSecret.trim()
        val cleanDeviceId = deviceId.trim()

        val passHash = when {
            cleanPassword.isNotEmpty() -> sha256Hex(cleanPassword)
            else -> cloudPasswordHash.first()
        }

        if (cleanEmail.isEmpty() || passHash.isNullOrEmpty()) return false

        dataStoreUseCase.setPreference(PreferenceKey.ThermostatCloudRegionKey, region.name)
        dataStoreUseCase.setPreference(PreferenceKey.ThermostatClientId, cleanClientId)
        dataStoreUseCase.setPreference(PreferenceKey.ThermostatClientSecret, cleanClientSecret)
        dataStoreUseCase.setPreference(PreferenceKey.ThermostatDeviceId, cleanDeviceId)
        dataStoreUseCase.setPreference(PreferenceKey.ThermostatCloudEmail, cleanEmail)
        dataStoreUseCase.setPreference(PreferenceKey.ThermostatCloudPasswordHash, passHash)
        return true
    }
}
