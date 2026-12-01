package com.gmail.vanyadubik.homeassistant.commonui.ui.adaptive

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.gmail.vanyadubik.homeassistant.commonui.ui.fullscreen.LocalFullscreenController

/** The shape of the window the screens are in; the host provides it, and the screens choose their layout by it. */
class WindowLayout(val isLandscape: Boolean)

val LocalWindowLayout = staticCompositionLocalOf { WindowLayout(isLandscape = false) }

/**
 * Keeps [content] no wider than [maxWidth] and puts it in the middle, so that a screen does not stretch over a wide
 * window. A screen with a video that fills the screen is not limited: its layout stays the same, only the width differs,
 * so the screen does not lose what it remembers.
 */
@Composable
fun AdaptiveContent(maxWidth: Dp, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val fullscreen = LocalFullscreenController.current.isActive
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .then(if (fullscreen) Modifier.fillMaxWidth() else Modifier.widthIn(max = maxWidth).fillMaxWidth()),
        ) {
            content()
        }
    }
}
