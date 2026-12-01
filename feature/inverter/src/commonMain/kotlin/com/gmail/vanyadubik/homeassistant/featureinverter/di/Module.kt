package com.gmail.vanyadubik.homeassistant.featureinverter.di

import com.gmail.vanyadubik.homeassistant.featureinverter.screens.battery.BatteryViewModel
import com.gmail.vanyadubik.homeassistant.featureinverter.screens.overview.InverterViewModel
import com.gmail.vanyadubik.homeassistant.featureinverter.screens.settings.SettingsViewModel
import com.gmail.vanyadubik.homeassistant.featureinverter.screens.stats.StatsViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

fun featureInverterModule() = module {
    viewModelOf(::InverterViewModel)
    viewModelOf(::StatsViewModel)
    viewModelOf(::BatteryViewModel)
    viewModelOf(::SettingsViewModel)
}
