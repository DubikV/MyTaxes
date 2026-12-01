package com.gmail.vanyadubik.homeassistant.network.repository

import com.gmail.vanyadubik.homeassistant.domen.model.CloudRegion
import com.gmail.vanyadubik.homeassistant.domen.model.ResultState
import com.gmail.vanyadubik.homeassistant.domen.model.ThermostatMode
import com.gmail.vanyadubik.homeassistant.domen.model.ThermostatSnapshot
import com.gmail.vanyadubik.homeassistant.domen.repository.ThermostatRepository
import com.gmail.vanyadubik.homeassistant.network.thermostat.TuyaCloudClient

class ThermostatRepositoryImpl(
    private val client: TuyaCloudClient,
) : ThermostatRepository {

    override suspend fun getThermostatStatus(
        region: CloudRegion,
        clientId: String,
        clientSecret: String,
        deviceId: String,
        email: String,
        passwordHash: String,
    ): ResultState<ThermostatSnapshot> {
        return client.getThermostatStatus(
            region = region,
            clientId = clientId,
            clientSecret = clientSecret,
            deviceId = deviceId,
            email = email,
            passwordHash = passwordHash,
        )
    }

    override suspend fun setTargetTemperature(
        region: CloudRegion,
        clientId: String,
        clientSecret: String,
        deviceId: String,
        email: String,
        passwordHash: String,
        temperature: Double,
    ): ResultState<Boolean> {
        return client.setTargetTemperature(
            region = region,
            clientId = clientId,
            clientSecret = clientSecret,
            deviceId = deviceId,
            email = email,
            passwordHash = passwordHash,
            temperature = temperature,
        )
    }

    override suspend fun setHvacMode(
        region: CloudRegion,
        clientId: String,
        clientSecret: String,
        deviceId: String,
        email: String,
        passwordHash: String,
        mode: ThermostatMode,
    ): ResultState<Boolean> {
        return client.setHvacMode(
            region = region,
            clientId = clientId,
            clientSecret = clientSecret,
            deviceId = deviceId,
            email = email,
            passwordHash = passwordHash,
            mode = mode,
        )
    }
}
