package com.gmail.vanyadubik.homeassistant.featurecameras.di

import com.gmail.vanyadubik.homeassistant.featurecameras.components.preview.CameraPreviewViewModel
import com.gmail.vanyadubik.homeassistant.featurecameras.screens.cameras.CamerasViewModel
import com.gmail.vanyadubik.homeassistant.featurecameras.screens.live.LiveViewModel
import com.gmail.vanyadubik.homeassistant.featurecameras.screens.playback.PlaybackViewModel
import com.gmail.vanyadubik.homeassistant.featurecameras.screens.settings.CamerasSettingsViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

fun featureCamerasModule() = module {
    viewModelOf(::CameraPreviewViewModel)
    viewModelOf(::CamerasViewModel)
    viewModelOf(::LiveViewModel)
    viewModelOf(::PlaybackViewModel)
    viewModelOf(::CamerasSettingsViewModel)
}
