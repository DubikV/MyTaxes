package com.gmail.vanyadubik.homeassistant.domen.model

import kotlinx.serialization.Serializable

/** A smart device the user added by name and IP address (for now a CozyLife socket); the list is kept in the data store. */
@Serializable
data class SmartDevice(
    val id: String,
    val name: String,
    val host: String,
    val schedule: DeviceSchedule = DeviceSchedule(),
)

/** A device that answered the search in the local network. */
data class DiscoveredSmartDevice(
    val host: String,
    /** What the device calls itself, empty if it did not say */
    val deviceId: String = "",
)

/** The state of a smart socket (CozyLife): only the switch is known, the plug does not report anything else yet. */
data class SmartDeviceSnapshot(
    val isOn: Boolean,
    /** The device id the socket reported about itself, empty if it did not */
    val deviceId: String = "",
)
