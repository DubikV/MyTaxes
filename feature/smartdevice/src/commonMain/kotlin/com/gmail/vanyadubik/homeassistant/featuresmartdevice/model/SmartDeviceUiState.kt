package com.gmail.vanyadubik.homeassistant.featuresmartdevice.model

import com.gmail.vanyadubik.homeassistant.domen.model.DiscoveredSmartDevice
import com.gmail.vanyadubik.homeassistant.domen.model.SmartDevice

enum class SmartDeviceStatus { Loading, Ready, Error }

/** A device of the list with what was last read from it. */
data class SmartDeviceItem(
    val device: SmartDevice,
    val status: SmartDeviceStatus = SmartDeviceStatus.Loading,
    val isOn: Boolean = false,
    val errorMessage: String? = null,
    /** A command (turn on / off) is being sent */
    val isSending: Boolean = false,
)

/** The sheet for adding a device ([id] is null) or changing one. */
data class SmartDeviceForm(
    val id: String? = null,
    val name: String = "",
    val host: String = "",
    val hostInvalid: Boolean = false,
)

/** The sheet for adding a period of work to the selected day ([index] is null) or changing one of them. */
data class SchedulePeriodForm(
    val index: Int? = null,
    val startMinutes: Int = 8 * 60,
    val endMinutes: Int = 20 * 60,
)

/** The sheet with the devices the search of the network found. */
data class SmartDeviceSearch(
    val isSearching: Boolean = true,
    val found: List<DiscoveredSmartDevice> = emptyList(),
    val errorMessage: String? = null,
)

data class SmartDevicesUiState(
    val items: List<SmartDeviceItem> = emptyList(),
    /** The saved list has been read, so an empty list really is empty */
    val isLoaded: Boolean = false,
    val form: SmartDeviceForm? = null,
    val search: SmartDeviceSearch? = null,
    /** The device whose schedule is open */
    val scheduleDeviceId: String? = null,
    /** The day of the open schedule that is shown: 1 = Monday … 7 = Sunday */
    val scheduleDay: Int = 1,
    /** The copy of the selected day to all days waits for the answer of the user */
    val copyConfirm: Boolean = false,
    val periodForm: SchedulePeriodForm? = null,
    val deviceToDelete: SmartDeviceItem? = null,
    /** Set when a command failed; shown in a bottom sheet with a retry */
    val actionError: String? = null,
)
