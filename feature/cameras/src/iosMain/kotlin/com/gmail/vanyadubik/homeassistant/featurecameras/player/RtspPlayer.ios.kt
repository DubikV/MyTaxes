package com.gmail.vanyadubik.homeassistant.featurecameras.player

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

// AVPlayer does not play RTSP; the screens show pictures of the cameras instead (see isRtspSupported)
actual val isRtspSupported: Boolean = false

@Composable
actual fun RtspPlayer(
    url: String,
    modifier: Modifier,
    paused: Boolean,
    onPosition: (positionMs: Long) -> Unit,
    onEnded: () -> Unit,
    onError: () -> Unit,
    onVideoAspect: (Float) -> Unit,
    onStarted: () -> Unit,
    useTextureView: Boolean,
) {
    Box(modifier = modifier)
}
