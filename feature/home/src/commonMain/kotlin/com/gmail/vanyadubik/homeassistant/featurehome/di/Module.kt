package com.gmail.vanyadubik.homeassistant.featurehome.di

import com.gmail.vanyadubik.homeassistant.featurehome.screens.settings.SettingsViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

fun featureHomeModule() = module {
    viewModelOf(::SettingsViewModel)
}
