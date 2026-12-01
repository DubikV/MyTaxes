package com.gmail.vanyadubik.homeassistant.featurecameras.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gmail.vanyadubik.homeassistant.domen.model.NvrConnection
import com.gmail.vanyadubik.homeassistant.domen.usecase.NvrUseCase
import com.gmail.vanyadubik.homeassistant.featurecameras.model.CamerasSettingsMessage
import com.gmail.vanyadubik.homeassistant.featurecameras.model.CamerasSettingsUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CamerasSettingsViewModel(
    private val nvrUseCase: NvrUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(CamerasSettingsUiState())
    val state: StateFlow<CamerasSettingsUiState> = _state

    init {
        viewModelScope.launch {
            val saved = nvrUseCase.connection.first()
            _state.value = CamerasSettingsUiState(
                host = saved?.host.orEmpty(),
                httpPort = (saved?.httpPort ?: NvrConnection.DEFAULT_HTTP_PORT).toString(),
                rtspPort = (saved?.rtspPort ?: NvrConnection.DEFAULT_RTSP_PORT).toString(),
                username = saved?.username.orEmpty(),
                hasSavedPassword = !saved?.password.isNullOrEmpty(),
                isLoaded = true,
            )
        }
    }

    fun onHostChanged(value: String) = _state.update { it.copy(host = value, message = null) }

    fun onHttpPortChanged(value: String) = _state.update { it.copy(httpPort = value.filter(Char::isDigit), message = null) }

    fun onRtspPortChanged(value: String) = _state.update { it.copy(rtspPort = value.filter(Char::isDigit), message = null) }

    fun onUsernameChanged(value: String) = _state.update { it.copy(username = value, message = null) }

    fun onPasswordChanged(value: String) = _state.update { it.copy(password = value, message = null) }

    fun save() {
        val current = _state.value
        viewModelScope.launch {
            val saved = nvrUseCase.saveConnection(
                host = current.host,
                httpPort = current.httpPort,
                rtspPort = current.rtspPort,
                username = current.username,
                password = current.password,
            )
            _state.update {
                if (saved) it.copy(message = CamerasSettingsMessage.Saved, password = "", hasSavedPassword = true)
                else it.copy(message = CamerasSettingsMessage.Invalid)
            }
        }
    }
}
