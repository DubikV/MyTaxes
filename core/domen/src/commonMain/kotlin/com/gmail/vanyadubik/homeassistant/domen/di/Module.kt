package com.gmail.vanyadubik.homeassistant.domen.di

import com.gmail.vanyadubik.homeassistant.domen.usecase.AuthUseCase
import com.gmail.vanyadubik.homeassistant.domen.usecase.DataStoreUseCase
import com.gmail.vanyadubik.homeassistant.domen.usecase.InverterUseCase
import com.gmail.vanyadubik.homeassistant.domen.usecase.NvrUseCase
import com.gmail.vanyadubik.homeassistant.domen.usecase.SmartDeviceScheduler
import com.gmail.vanyadubik.homeassistant.domen.usecase.SmartDeviceUseCase
import com.gmail.vanyadubik.homeassistant.domen.usecase.ThermostatUseCase
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

fun domenModule() = module {
    singleOf(::DataStoreUseCase)
    singleOf(::AuthUseCase)
    singleOf(::InverterUseCase)
    singleOf(::ThermostatUseCase)
    singleOf(::NvrUseCase)
    singleOf(::SmartDeviceUseCase)
    // starts with the app and keeps switching the devices by their schedules
    single(createdAtStart = true) { SmartDeviceScheduler(get(), get()).also { it.start() } }
}
