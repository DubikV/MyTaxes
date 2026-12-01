package com.gmail.vanyadubik.homeassistant.domen.model

enum class ThermostatMode {
    Off,
    Heat,
    Auto,
    Eco,
}

data class ThermostatSnapshot(
    val currentTemperature: Double = 0.0,
    val targetTemperature: Double = 20.0,
    val isHeating: Boolean = false,
    val mode: ThermostatMode = ThermostatMode.Off,
)
