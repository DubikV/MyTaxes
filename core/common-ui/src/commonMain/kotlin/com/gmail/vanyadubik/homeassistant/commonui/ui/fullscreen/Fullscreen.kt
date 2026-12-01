package com.gmail.vanyadubik.homeassistant.commonui.ui.fullscreen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * What a screen asks of the host to show a video full screen: no bars of the app and no bars of the system.
 * [isActive] is whether some screen has the full screen now; the host and the layouts around the screens read it.
 */
class FullscreenController {
    var isActive by mutableStateOf(false)
        private set

    fun request(enabled: Boolean) {
        isActive = enabled
    }
}

/** The host provides it; where nothing does, a request changes nothing. */
val LocalFullscreenController = staticCompositionLocalOf { FullscreenController() }

/** A screen calls this with whether its video is shown full screen; leaving the screen ends the request. */
@Composable
fun FullscreenRequest(enabled: Boolean) {
    val controller = LocalFullscreenController.current
    DisposableEffect(enabled) {
        controller.request(enabled)
        onDispose { controller.request(false) }
    }
}

/**
 * The host hides the bars of the system while [enabled]; the orientation of the device is not touched.
 * The bars come back when [enabled] ends or the host goes away.
 */
@Composable
expect fun FullscreenEffect(enabled: Boolean)
