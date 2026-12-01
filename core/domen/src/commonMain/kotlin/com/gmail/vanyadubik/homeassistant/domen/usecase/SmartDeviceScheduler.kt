package com.gmail.vanyadubik.homeassistant.domen.usecase

import com.gmail.vanyadubik.homeassistant.common.logger.LogI
import com.gmail.vanyadubik.homeassistant.domen.model.ResultState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/**
 * Switches the devices by their schedules. It runs in the scope of the app, so it works while the app is running
 * (it is not a background service: when the system stops the app, nothing is switched).
 *
 * It sends a command only when what the schedule wants has changed, so a device that was switched by hand during
 * a period stays as it is until the next period starts or ends. A schedule that has just been turned on, and the
 * first check after the app starts, set the device to what the schedule wants at that moment.
 */
class SmartDeviceScheduler(
    private val smartDeviceUseCase: SmartDeviceUseCase,
    private val scope: CoroutineScope,
) {
    /** The last state the schedule asked for, by device id. */
    private val asked = mutableMapOf<String, Boolean>()

    fun start() {
        scope.launch {
            while (isActive) {
                runCatching { tick() }
                delay(TICK_MS)
            }
        }
    }

    private suspend fun tick() {
        val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
        val day = now.dayOfWeek.isoDayNumber
        val minute = now.hour * 60 + now.minute
        val devices = smartDeviceUseCase.devices.first()
        asked.keys.retainAll(devices.map { it.id }.toSet())

        for (device in devices) {
            val schedule = device.schedule
            if (!schedule.enabled || !schedule.hasPeriods) {
                asked.remove(device.id)
                continue
            }
            val wanted = schedule.isOnAt(day, minute)
            if (asked[device.id] == wanted) continue
            LogI(TAG, "${device.name}: the schedule wants ${if (wanted) "on" else "off"}")
            // a failed command is sent again at the next check
            if (smartDeviceUseCase.setPower(device, wanted) is ResultState.Success) asked[device.id] = wanted
        }
    }

    private companion object {
        const val TAG = "SmartDeviceScheduler"
        const val TICK_MS = 20_000L
    }
}
