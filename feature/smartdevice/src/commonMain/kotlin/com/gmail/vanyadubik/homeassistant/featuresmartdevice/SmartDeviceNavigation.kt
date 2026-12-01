package com.gmail.vanyadubik.homeassistant.featuresmartdevice

import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.gmail.vanyadubik.homeassistant.commonui.ui.adaptive.AdaptiveContent
import com.gmail.vanyadubik.homeassistant.featuresmartdevice.screens.devices.SmartDevicesScreen

object SmartDeviceRoutes {
    const val DEVICES = "smartdevices"
}

/** The screen of the smart devices; it is not a tab, the host opens it from a button of its own screen. */
fun NavGraphBuilder.smartDeviceGraph(onBack: () -> Unit) {
    composable(SmartDeviceRoutes.DEVICES) {
        // a column of cards, which a wide window would only stretch
        AdaptiveContent(maxWidth = SCREEN_MAX_WIDTH) {
            SmartDevicesScreen(onBack = onBack)
        }
    }
}

private val SCREEN_MAX_WIDTH = 600.dp
