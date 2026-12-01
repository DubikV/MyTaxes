package com.gmail.vanyadubik.homeassistant.featurecameras.screens.live

import com.gmail.vanyadubik.homeassistant.domen.usecase.NvrUseCase
import com.gmail.vanyadubik.homeassistant.featurecameras.ChannelsViewModel

/** The cameras and the selected one for the full screen live view. */
class LiveViewModel(nvrUseCase: NvrUseCase) : ChannelsViewModel(nvrUseCase)
