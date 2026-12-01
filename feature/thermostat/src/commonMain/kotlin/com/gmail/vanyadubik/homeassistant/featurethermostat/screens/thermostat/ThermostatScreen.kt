package com.gmail.vanyadubik.homeassistant.featurethermostat.screens.thermostat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignButton
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignColors
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignErrorCard
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignSegmentedControl
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.GlassCard
import com.gmail.vanyadubik.homeassistant.commonui.ui.dialog.ConfirmBottomSheet
import com.gmail.vanyadubik.homeassistant.commonui.utils.formatNumber
import com.gmail.vanyadubik.homeassistant.domen.model.ThermostatMode
import com.gmail.vanyadubik.homeassistant.domen.model.ThermostatSnapshot
import com.gmail.vanyadubik.homeassistant.featurethermostat.components.StepButton
import com.gmail.vanyadubik.homeassistant.featurethermostat.components.ThermostatHeader
import com.gmail.vanyadubik.homeassistant.featurethermostat.model.ThermostatStatus
import com.gmail.vanyadubik.homeassistant.featurethermostat.model.ThermostatUiState
import com.gmail.vanyadubik.homeassistant.resource.Res
import com.gmail.vanyadubik.homeassistant.resource.thermostat_decrease
import com.gmail.vanyadubik.homeassistant.resource.thermostat_increase
import com.gmail.vanyadubik.homeassistant.resource.oops_error_title
import com.gmail.vanyadubik.homeassistant.resource.retry
import com.gmail.vanyadubik.homeassistant.resource.thermostat_current_temp
import com.gmail.vanyadubik.homeassistant.resource.thermostat_mode_auto
import com.gmail.vanyadubik.homeassistant.resource.thermostat_mode_eco
import com.gmail.vanyadubik.homeassistant.resource.thermostat_mode_heat
import com.gmail.vanyadubik.homeassistant.resource.thermostat_mode_label
import com.gmail.vanyadubik.homeassistant.resource.thermostat_mode_off
import com.gmail.vanyadubik.homeassistant.resource.thermostat_not_configured
import com.gmail.vanyadubik.homeassistant.resource.thermostat_not_configured_hint
import com.gmail.vanyadubik.homeassistant.resource.thermostat_open_settings
import com.gmail.vanyadubik.homeassistant.resource.thermostat_screen_title
import com.gmail.vanyadubik.homeassistant.resource.thermostat_status_heating
import com.gmail.vanyadubik.homeassistant.resource.thermostat_status_idle
import com.gmail.vanyadubik.homeassistant.resource.thermostat_target_temp
import com.gmail.vanyadubik.homeassistant.resource.thermostat_unreachable
import org.jetbrains.compose.resources.stringResource

@Composable
fun ThermostatScreen(
    state: ThermostatUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onAdjustTarget: (Double) -> Unit,
    onModeSelected: (ThermostatMode) -> Unit,
    onRetryAction: () -> Unit,
    onDismissActionError: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ThermostatHeader(
            title = stringResource(Res.string.thermostat_screen_title),
            onBack = onBack,
            trailing = {
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = stringResource(Res.string.thermostat_open_settings),
                        tint = DesignColors.accent,
                    )
                }
            },
        )

        val snapshot = state.snapshot
        when {
            snapshot != null -> ControlCard(
                snapshot = snapshot,
                isBusy = state.isSending || state.status == ThermostatStatus.Loading,
                onAdjustTarget = onAdjustTarget,
                onModeSelected = onModeSelected,
            )
            state.status == ThermostatStatus.NotConfigured -> NotConfiguredCard(onOpenSettings)
            state.status == ThermostatStatus.Error -> DesignErrorCard(
                title = stringResource(Res.string.thermostat_unreachable),
                message = state.errorMessage,
                onRetry = onRefresh,
            )
            else -> Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator(modifier = Modifier.padding(4.dp), strokeWidth = 2.dp, color = DesignColors.accent)
            }
        }
        // a failed reload keeps the last reading on screen, so the error is shown next to it
        if (snapshot != null && state.status == ThermostatStatus.Error) {
            DesignErrorCard(
                title = stringResource(Res.string.thermostat_unreachable),
                message = state.errorMessage,
                onRetry = onRefresh,
            )
        }
    }

    state.actionError?.let { error ->
        ConfirmBottomSheet(
            title = stringResource(Res.string.oops_error_title),
            message = error,
            confirmText = stringResource(Res.string.retry),
            onConfirm = onRetryAction,
            onDismiss = onDismissActionError,
        )
    }
}

@Composable
private fun ControlCard(
    snapshot: ThermostatSnapshot,
    isBusy: Boolean,
    onAdjustTarget: (Double) -> Unit,
    onModeSelected: (ThermostatMode) -> Unit,
) {
    val statusColor = if (snapshot.isHeating) DesignColors.orange else DesignColors.accent
    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(Res.string.thermostat_current_temp),
                color = DesignColors.textSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "${snapshot.currentTemperature.formatNumber(1)}°C",
                color = DesignColors.text,
                fontSize = 44.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                text = stringResource(
                    if (snapshot.isHeating) Res.string.thermostat_status_heating else Res.string.thermostat_status_idle,
                ),
                color = statusColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                StepButton(
                    icon = Icons.Default.Remove,
                    contentDescription = stringResource(Res.string.thermostat_decrease),
                    enabled = !isBusy,
                    onClick = { onAdjustTarget(-ThermostatViewModel.TEMPERATURE_STEP) },
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(Res.string.thermostat_target_temp),
                        color = DesignColors.textMuted,
                        fontSize = 12.sp,
                    )
                    Text(
                        text = "${snapshot.targetTemperature.formatNumber(1)}°C",
                        color = DesignColors.text,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                }
                StepButton(
                    icon = Icons.Default.Add,
                    contentDescription = stringResource(Res.string.thermostat_increase),
                    enabled = !isBusy,
                    onClick = { onAdjustTarget(ThermostatViewModel.TEMPERATURE_STEP) },
                )
            }

            Text(
                text = stringResource(Res.string.thermostat_mode_label),
                color = DesignColors.textSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
            DesignSegmentedControl(
                options = listOf(
                    ThermostatMode.Heat to stringResource(Res.string.thermostat_mode_heat),
                    ThermostatMode.Auto to stringResource(Res.string.thermostat_mode_auto),
                    ThermostatMode.Eco to stringResource(Res.string.thermostat_mode_eco),
                    ThermostatMode.Off to stringResource(Res.string.thermostat_mode_off),
                ),
                selected = snapshot.mode,
                onSelect = onModeSelected,
            )
        }
    }
}

@Composable
private fun NotConfiguredCard(onOpenSettings: () -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(Res.string.thermostat_not_configured),
                color = DesignColors.text,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(Res.string.thermostat_not_configured_hint),
                color = DesignColors.textMuted,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
            )
            DesignButton(text = stringResource(Res.string.thermostat_open_settings), onClick = onOpenSettings)
        }
    }
}
