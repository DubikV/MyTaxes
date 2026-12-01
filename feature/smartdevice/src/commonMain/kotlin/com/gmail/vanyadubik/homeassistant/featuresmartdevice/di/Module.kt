package com.gmail.vanyadubik.homeassistant.featuresmartdevice.di

import com.gmail.vanyadubik.homeassistant.featuresmartdevice.screens.devices.SmartDevicesViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

fun featureSmartDeviceModule() = module {
    viewModelOf(::SmartDevicesViewModel)
}
