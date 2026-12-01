package com.gmail.vanyadubik.homeassistant.featureinverter

import androidx.compose.runtime.Composable

/** iOS asks for the local network access by itself on the first connection (NSLocalNetworkUsageDescription). */
@Composable
actual fun rememberLocalNetworkAccess(enabled: Boolean, onGranted: () -> Unit): LocalNetworkAccess =
    LocalNetworkAccess(isGranted = true) {}
