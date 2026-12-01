package com.gmail.vanyadubik.homeassistant.commonui.ui.fullscreen

import androidx.compose.runtime.Composable

// The video does not play on iOS yet, so there is nothing to show full screen there; the orientation is left alone.
@Composable
actual fun FullscreenEffect(enabled: Boolean) = Unit
