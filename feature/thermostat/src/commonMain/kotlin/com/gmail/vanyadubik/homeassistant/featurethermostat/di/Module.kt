package com.gmail.vanyadubik.homeassistant.featurethermostat.di

import com.gmail.vanyadubik.homeassistant.featurethermostat.screens.settings.ThermostatSettingsViewModel
import com.gmail.vanyadubik.homeassistant.featurethermostat.screens.thermostat.ThermostatViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

fun featureThermostatModule() = module {
    viewModelOf(::ThermostatViewModel)
    viewModelOf(::ThermostatSettingsViewModel)
}
