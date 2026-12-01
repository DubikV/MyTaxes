package com.gmail.vanyadubik.homeassistant.featurethermostat.model

import com.gmail.vanyadubik.homeassistant.domen.model.CloudRegion
import com.gmail.vanyadubik.homeassistant.domen.model.ThermostatSnapshot

enum class ThermostatStatus { NotConfigured, Loading, Ready, Error }

data class ThermostatUiState(
    val status: ThermostatStatus = ThermostatStatus.Loading,
    /** The last successful reading, kept while a new one is loaded */
    val snapshot: ThermostatSnapshot? = null,
    val errorMessage: String? = null,
    /** A command (temperature, mode) is being sent */
    val isSending: Boolean = false,
    /** Set when a command failed; shown in a bottom sheet with a retry */
    val actionError: String? = null,
)

data class ThermostatSettingsUiState(
    val region: CloudRegion = CloudRegion.Eu,
    val deviceId: String = "",
    val email: String = "",
    /** What the user typed; the stored password is never shown */
    val password: String = "",
    val hasSavedPassword: Boolean = false,
    val isLoaded: Boolean = false,
    val message: ThermostatSettingsMessage? = null,
)

enum class ThermostatSettingsMessage { Saved, Invalid }
