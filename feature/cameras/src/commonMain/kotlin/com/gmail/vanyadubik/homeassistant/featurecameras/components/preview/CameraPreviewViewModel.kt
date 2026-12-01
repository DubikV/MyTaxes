package com.gmail.vanyadubik.homeassistant.featurecameras.components.preview

import com.gmail.vanyadubik.homeassistant.domen.usecase.NvrUseCase
import com.gmail.vanyadubik.homeassistant.featurecameras.ChannelsViewModel

/** The cameras and the selected one for the preview card; the card has no state of its own. */
class CameraPreviewViewModel(nvrUseCase: NvrUseCase) : ChannelsViewModel(nvrUseCase)
