package com.gmail.vanyadubik.homeassistant.featurethermostat.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignColors
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.GlassCard
import com.gmail.vanyadubik.homeassistant.commonui.utils.formatNumber
import com.gmail.vanyadubik.homeassistant.domen.model.ThermostatSnapshot
import com.gmail.vanyadubik.homeassistant.featurethermostat.model.ThermostatStatus
import com.gmail.vanyadubik.homeassistant.featurethermostat.screens.thermostat.ThermostatViewModel
import com.gmail.vanyadubik.homeassistant.resource.Res
import com.gmail.vanyadubik.homeassistant.resource.back
import com.gmail.vanyadubik.homeassistant.resource.thermostat_card_title
import com.gmail.vanyadubik.homeassistant.resource.thermostat_status_heating
import com.gmail.vanyadubik.homeassistant.resource.thermostat_status_idle
import com.gmail.vanyadubik.homeassistant.resource.thermostat_target_temp
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Compact summary of the thermostat; the host puts it where it wants, for example on the overview.
 * It loads its own reading, shows nothing until the thermostat is connected and has been read,
 * and reloads whenever the screen it is on is shown again (the thermostat screen may have changed it).
 */
@Composable
fun ThermostatCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ThermostatViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // the first load is started by the view model itself
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (state.status != ThermostatStatus.Loading) viewModel.refresh()
    }
    state.snapshot?.let { ThermostatCardContent(snapshot = it, onClick = onClick, modifier = modifier) }
}

@Composable
private fun ThermostatCardContent(
    snapshot: ThermostatSnapshot,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val statusColor = if (snapshot.isHeating) DesignColors.orange else DesignColors.accent
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier.size(42.dp).background(statusColor.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Thermostat, contentDescription = null, tint = statusColor, modifier = Modifier.size(24.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.thermostat_card_title),
                    color = DesignColors.text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(
                        if (snapshot.isHeating) Res.string.thermostat_status_heating else Res.string.thermostat_status_idle,
                    ),
                    color = statusColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${snapshot.currentTemperature.formatNumber(1)}°C",
                    color = DesignColors.text,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = "${stringResource(Res.string.thermostat_target_temp)} ${snapshot.targetTemperature.formatNumber(1)}°C",
                    color = DesignColors.textMuted,
                    fontSize = 11.sp,
                )
            }
        }
    }
}

@Composable
fun ThermostatHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(top = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(Res.string.back),
                tint = DesignColors.accent,
            )
        }
        Text(
            text = "HOME ASSISTANT / ${title.uppercase()}",
            color = DesignColors.accent,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 2.sp,
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
}

/** Round +/- button used to change the target temperature. */
@Composable
fun StepButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(52.dp).clip(CircleShape).background(DesignColors.accent.copy(alpha = if (enabled) 0.16f else 0.06f)),
    ) {
        Icon(icon, contentDescription = contentDescription, tint = if (enabled) DesignColors.accent else DesignColors.textMuted)
    }
}
