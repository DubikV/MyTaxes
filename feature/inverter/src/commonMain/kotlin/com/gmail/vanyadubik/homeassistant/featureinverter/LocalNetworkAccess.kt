package com.gmail.vanyadubik.homeassistant.featureinverter

import androidx.compose.runtime.Composable

/** State of the permission to reach devices in the local network (needed by the local inverter source). */
class LocalNetworkAccess(val isGranted: Boolean, val request: () -> Unit)

/**
 * Android 17 blocks the local network for apps targeting it until `ACCESS_LOCAL_NETWORK` is granted.
 * While [enabled] and not granted, the permission is requested; [onGranted] is called after the user allows it.
 * On other platforms and older Android versions the access is always granted.
 */
@Composable
expect fun rememberLocalNetworkAccess(enabled: Boolean, onGranted: () -> Unit): LocalNetworkAccess
