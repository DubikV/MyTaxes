package com.gmail.vanyadubik.homeassistant.featurehome.screens.overview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Power
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.gmail.vanyadubik.homeassistant.commonui.ui.adaptive.LocalWindowLayout
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignColors
import com.gmail.vanyadubik.homeassistant.featurecameras.components.preview.CameraPreviewCard
import com.gmail.vanyadubik.homeassistant.featurehome.components.HomeHeader
import com.gmail.vanyadubik.homeassistant.featureinverter.screens.overview.InverterOverview
import com.gmail.vanyadubik.homeassistant.featurethermostat.components.ThermostatCard
import com.gmail.vanyadubik.homeassistant.resource.Res
import com.gmail.vanyadubik.homeassistant.resource.home_overview_title
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_title
import org.jetbrains.compose.resources.stringResource

/**
 * The general overview: the cards of the devices, each one from its own feature.
 * In landscape the inverter is on the left and the other devices on the right, so that the energy flow
 * does not grow taller than the screen.
 */
@Composable
fun OverviewScreen(
    onOpenGenerator: () -> Unit,
    onOpenVoltage: () -> Unit,
    onOpenThermostat: () -> Unit,
    onOpenSmartDevices: () -> Unit,
    onOpenCameras: () -> Unit,
    onOpenCameraLive: () -> Unit,
    onOpenCameraFullscreen: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HomeHeader(
            title = stringResource(Res.string.home_overview_title),
            trailing = {
                IconButton(onClick = onOpenSmartDevices) {
                    Icon(
                        Icons.Default.Devices,
                        contentDescription = stringResource(Res.string.smartdevice_title),
                        tint = DesignColors.accent,
                    )
                }
            },
        )
        if (LocalWindowLayout.current.isLandscape) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    InverterOverview(onOpenGenerator = onOpenGenerator, onOpenVoltage = onOpenVoltage, onOpenSettings = onOpenSettings)
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CameraPreviewCard(
                        onOpenCameras = onOpenCameras,
                        onOpenLive = onOpenCameraLive,
                        onOpenFullscreen = onOpenCameraFullscreen,
                    )
                    ThermostatCard(onClick = onOpenThermostat)
                }
            }
        } else {
            InverterOverview(onOpenGenerator = onOpenGenerator, onOpenVoltage = onOpenVoltage, onOpenSettings = onOpenSettings)
            ThermostatCard(onClick = onOpenThermostat)
            CameraPreviewCard(
                onOpenCameras = onOpenCameras,
                onOpenLive = onOpenCameraLive,
                onOpenFullscreen = onOpenCameraFullscreen,
            )
        }
        Box(modifier = Modifier.height(8.dp))
    }
}
