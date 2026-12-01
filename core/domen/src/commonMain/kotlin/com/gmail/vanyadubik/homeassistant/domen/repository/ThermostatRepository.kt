package com.gmail.vanyadubik.homeassistant.domen.repository

import com.gmail.vanyadubik.homeassistant.domen.model.CloudRegion
import com.gmail.vanyadubik.homeassistant.domen.model.ResultState
import com.gmail.vanyadubik.homeassistant.domen.model.ThermostatMode
import com.gmail.vanyadubik.homeassistant.domen.model.ThermostatSnapshot

interface ThermostatRepository {
    suspend fun getThermostatStatus(
        region: CloudRegion,
        clientId: String,
        clientSecret: String,
        deviceId: String = "",
        email: String,
        passwordHash: String,
    ): ResultState<ThermostatSnapshot>

    suspend fun setTargetTemperature(
        region: CloudRegion,
        clientId: String,
        clientSecret: String,
        deviceId: String = "",
        email: String,
        passwordHash: String,
        temperature: Double,
    ): ResultState<Boolean>

    suspend fun setHvacMode(
        region: CloudRegion,
        clientId: String,
        clientSecret: String,
        deviceId: String = "",
        email: String,
        passwordHash: String,
        mode: ThermostatMode,
    ): ResultState<Boolean>
}
