package com.gmail.vanyadubik.homeassistant.common.di

import com.gmail.vanyadubik.homeassistant.common.utils.*
import org.koin.dsl.module

actual fun commonPlatformModule() = module {
    single { AppInfo() }
}