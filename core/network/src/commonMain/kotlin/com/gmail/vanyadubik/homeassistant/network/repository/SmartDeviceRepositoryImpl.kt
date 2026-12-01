package com.gmail.vanyadubik.homeassistant.network.repository

import com.gmail.vanyadubik.homeassistant.domen.model.DiscoveredSmartDevice
import com.gmail.vanyadubik.homeassistant.domen.model.ResultState
import com.gmail.vanyadubik.homeassistant.domen.model.SmartDeviceSnapshot
import com.gmail.vanyadubik.homeassistant.domen.repository.SmartDeviceRepository
import com.gmail.vanyadubik.homeassistant.network.apiCall
import com.gmail.vanyadubik.homeassistant.network.smartdevice.CozyLifeClient

class SmartDeviceRepositoryImpl(
    private val client: CozyLifeClient,
) : SmartDeviceRepository {

    override suspend fun getStatus(host: String): ResultState<SmartDeviceSnapshot> = apiCall {
        val (isOn, deviceId) = client.readSwitch(host.trim())
        SmartDeviceSnapshot(isOn = isOn, deviceId = deviceId)
    }

    override suspend fun setPower(host: String, on: Boolean): ResultState<Boolean> = apiCall {
        client.writeSwitch(host.trim(), on)
        true
    }

    override suspend fun discover(): ResultState<List<DiscoveredSmartDevice>> = apiCall { client.discover() }
}
