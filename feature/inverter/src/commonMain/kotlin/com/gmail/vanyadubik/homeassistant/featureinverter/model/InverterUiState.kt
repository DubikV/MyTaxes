package com.gmail.vanyadubik.homeassistant.featureinverter.model

import com.gmail.vanyadubik.homeassistant.domen.model.CloudRegion
import com.gmail.vanyadubik.homeassistant.domen.model.EnergyStats
import com.gmail.vanyadubik.homeassistant.domen.model.GridVoltageSample
import com.gmail.vanyadubik.homeassistant.domen.model.InverterSnapshot
import com.gmail.vanyadubik.homeassistant.domen.model.InverterSource
import com.gmail.vanyadubik.homeassistant.domen.model.StatsPeriod

enum class InverterStatus { NotConfigured, Connecting, Connected, Error }

data class InverterUiState(
    val status: InverterStatus = InverterStatus.Connecting,
    val source: InverterSource = InverterSource.Local,
    /** The last successful reading, kept while the connection is retried */
    val snapshot: InverterSnapshot? = null,
    val errorMessage: String? = null,
    /** The grid voltage of the last half hour, oldest first */
    val voltageHistory: List<GridVoltageSample> = emptyList(),
    /** The lowest voltage the inverter works at, entered by the user */
    val minGridVoltage: Double? = null,
)

/** What the battery screen shows besides the live reading. */
data class BatteryUiState(
    /** Entered by the user; needed for the estimate of the time to a full or empty battery */
    val capacityKwh: Double? = null,
    /** The charge of today in slots of two hours, null for a slot without a reading */
    val socToday: List<Int?> = emptyList(),
)

data class StatsUiState(
    val period: StatsPeriod = StatsPeriod.Day,
    val stats: EnergyStats? = null,
)

data class SettingsUiState(
    val source: InverterSource = InverterSource.Local,
    val host: String = "",
    val loggerSerial: String = "",
    val tariff: String = "",
    val batteryCapacity: String = "",
    val minGridVoltage: String = "",
    val cloudRegion: CloudRegion = CloudRegion.Eu,
    val cloudEmail: String = "",
    /** What the user typed; the stored password is never shown */
    val cloudPassword: String = "",
    val hasSavedCloudPassword: Boolean = false,
    /** False when this build has no Deye developer App ID / App Secret */
    val isCloudAppConfigured: Boolean = true,
    val isLoaded: Boolean = false,
    val message: SettingsMessage? = null,
)

enum class SettingsMessage { Saved, InvalidLocal, InvalidCloud }
