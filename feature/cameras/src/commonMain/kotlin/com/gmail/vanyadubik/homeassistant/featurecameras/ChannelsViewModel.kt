package com.gmail.vanyadubik.homeassistant.featurecameras

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gmail.vanyadubik.homeassistant.commonui.utils.localizedMessage
import com.gmail.vanyadubik.homeassistant.domen.model.NvrChannel
import com.gmail.vanyadubik.homeassistant.domen.model.NvrConnection
import com.gmail.vanyadubik.homeassistant.domen.model.ResultState
import com.gmail.vanyadubik.homeassistant.domen.model.StreamQuality
import com.gmail.vanyadubik.homeassistant.domen.model.getData
import com.gmail.vanyadubik.homeassistant.domen.usecase.NvrUseCase
import com.gmail.vanyadubik.homeassistant.featurecameras.model.CamerasStatus
import com.gmail.vanyadubik.homeassistant.featurecameras.model.CamerasUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * What every screen of the feature needs: the cameras of the recorder, the selected one, the addresses of the streams
 * and the pictures. A screen extends it with its own state (see the view models next to the screens).
 */
abstract class ChannelsViewModel(protected val nvrUseCase: NvrUseCase) : ViewModel() {

    private data class Load(
        val status: CamerasStatus = CamerasStatus.Loading,
        val channels: List<NvrChannel> = emptyList(),
        val error: String? = null,
    )

    private val load = MutableStateFlow(Load())

    protected var connection: NvrConnection? = null
        private set

    val state: StateFlow<CamerasUiState> = combine(load, nvrUseCase.selectedChannelId) { load, selected ->
        CamerasUiState(
            status = load.status,
            channels = load.channels,
            // a camera that is gone from the recorder falls back to the first one
            selectedChannelId = selected?.takeIf { id -> load.channels.any { it.id == id } } ?: load.channels.firstOrNull()?.id,
            errorMessage = load.error,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, CamerasUiState())

    init {
        // loads once and again whenever the recorder is changed in the settings
        viewModelScope.launch {
            nvrUseCase.connection.collectLatest {
                connection = it
                reload(force = true)
            }
        }
    }

    fun refresh() {
        viewModelScope.launch { reload(force = true) }
    }

    fun selectChannel(channelId: Int) {
        viewModelScope.launch { nvrUseCase.selectChannel(channelId) }
    }

    /** The RTSP address of the live stream, null while the recorder is not connected. */
    fun liveUrl(channelId: Int, quality: StreamQuality): String? =
        connection?.let { nvrUseCase.liveUrl(it, channelId, quality) }

    /** A JPEG picture of the camera, null when it could not be read. */
    suspend fun snapshot(channelId: Int, quality: StreamQuality): ByteArray? =
        nvrUseCase.snapshot(channelId, quality).getData()

    private suspend fun reload(force: Boolean) {
        if (connection == null) {
            load.value = Load(CamerasStatus.NotConfigured)
            return
        }
        // the cameras that are already shown stay while they are read again
        if (load.value.channels.isEmpty()) load.update { it.copy(status = CamerasStatus.Loading, error = null) }
        when (val result = nvrUseCase.channels(force)) {
            is ResultState.Success -> load.value = Load(CamerasStatus.Ready, result.data.orEmpty())
            is ResultState.Error -> {
                val text = result.localizedMessage()
                load.update { it.copy(status = CamerasStatus.Error, error = text) }
            }
            else -> load.value = Load(CamerasStatus.NotConfigured)
        }
    }
}
