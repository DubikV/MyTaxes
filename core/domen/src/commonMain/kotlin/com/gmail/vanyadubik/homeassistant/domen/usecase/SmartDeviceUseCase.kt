package com.gmail.vanyadubik.homeassistant.domen.usecase

import com.gmail.vanyadubik.homeassistant.domen.model.DeviceSchedule
import com.gmail.vanyadubik.homeassistant.domen.model.DiscoveredSmartDevice
import com.gmail.vanyadubik.homeassistant.domen.model.PreferenceKey
import com.gmail.vanyadubik.homeassistant.domen.model.ResultState
import com.gmail.vanyadubik.homeassistant.domen.model.SmartDevice
import com.gmail.vanyadubik.homeassistant.domen.model.SmartDeviceSnapshot
import com.gmail.vanyadubik.homeassistant.domen.repository.SmartDeviceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlin.time.Clock

class SmartDeviceUseCase(
    private val smartDeviceRepository: SmartDeviceRepository,
    private val dataStoreUseCase: DataStoreUseCase,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val listSerializer = ListSerializer(SmartDevice.serializer())

    val devices: Flow<List<SmartDevice>> = dataStoreUseCase.getPreference(PreferenceKey.SmartDevices)
        .map(::decode)
        .distinctUntilChanged()

    suspend fun fetchSnapshot(device: SmartDevice): ResultState<SmartDeviceSnapshot> =
        smartDeviceRepository.getStatus(device.host)

    suspend fun setPower(device: SmartDevice, on: Boolean): ResultState<Boolean> =
        smartDeviceRepository.setPower(device.host, on)

    suspend fun discover(): ResultState<List<DiscoveredSmartDevice>> = smartDeviceRepository.discover()

    /**
     * Adds a device, or changes the one with [id]. The name is the address when it is left empty.
     * Returns false when the address is empty.
     */
    suspend fun saveDevice(id: String?, name: String, host: String): Boolean {
        val cleanHost = host.trim()
        if (cleanHost.isEmpty()) return false
        val current = devices.first()
        val device = SmartDevice(
            id = id ?: Clock.System.now().toEpochMilliseconds().toString(),
            name = name.trim().ifEmpty { cleanHost },
            host = cleanHost,
            // changing the name or the address keeps the schedule
            schedule = current.firstOrNull { it.id == id }?.schedule ?: DeviceSchedule(),
        )
        val updated = if (current.any { it.id == device.id }) current.map { if (it.id == device.id) device else it } else current + device
        write(updated)
        return true
    }

    suspend fun setSchedule(id: String, schedule: DeviceSchedule) {
        write(devices.first().map { if (it.id == id) it.copy(schedule = schedule) else it })
    }

    suspend fun removeDevice(id: String) {
        write(devices.first().filterNot { it.id == id })
    }

    private suspend fun write(list: List<SmartDevice>) {
        dataStoreUseCase.setPreference(PreferenceKey.SmartDevices, json.encodeToString(listSerializer, list))
    }

    private fun decode(text: String?): List<SmartDevice> =
        if (text.isNullOrBlank()) emptyList() else runCatching { json.decodeFromString(listSerializer, text) }.getOrDefault(emptyList())
}
