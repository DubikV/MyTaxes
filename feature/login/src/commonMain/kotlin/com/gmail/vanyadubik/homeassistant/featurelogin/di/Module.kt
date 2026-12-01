package com.gmail.vanyadubik.homeassistant.featurelogin.di

import com.gmail.vanyadubik.homeassistant.featurelogin.LoginViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module


fun featureLoginModule() = module {
    viewModelOf(::LoginViewModel)
}