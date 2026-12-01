package com.gmail.vanyadubik.homeassistant.domen.repository

import com.gmail.vanyadubik.homeassistant.domen.model.DiscoveredSmartDevice
import com.gmail.vanyadubik.homeassistant.domen.model.ResultState
import com.gmail.vanyadubik.homeassistant.domen.model.SmartDeviceSnapshot

interface SmartDeviceRepository {
    suspend fun getStatus(host: String): ResultState<SmartDeviceSnapshot>

    suspend fun setPower(host: String, on: Boolean): ResultState<Boolean>

    /** Asks the local network which devices are there; takes a few seconds. */
    suspend fun discover(): ResultState<List<DiscoveredSmartDevice>>
}
