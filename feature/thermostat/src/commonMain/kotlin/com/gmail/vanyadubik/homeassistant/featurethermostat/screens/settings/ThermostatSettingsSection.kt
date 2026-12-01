package com.gmail.vanyadubik.homeassistant.featurethermostat.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignButton
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignColors
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignSegmentedControl
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignTextField
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.GlassCard
import com.gmail.vanyadubik.homeassistant.domen.model.CloudRegion
import com.gmail.vanyadubik.homeassistant.featurethermostat.model.ThermostatSettingsMessage
import com.gmail.vanyadubik.homeassistant.featurethermostat.model.ThermostatSettingsUiState
import com.gmail.vanyadubik.homeassistant.resource.Res
import com.gmail.vanyadubik.homeassistant.resource.inverter_cloud_password_saved
import com.gmail.vanyadubik.homeassistant.resource.inverter_cloud_region_eu
import com.gmail.vanyadubik.homeassistant.resource.inverter_cloud_region_label
import com.gmail.vanyadubik.homeassistant.resource.inverter_cloud_region_us
import com.gmail.vanyadubik.homeassistant.resource.inverter_save
import com.gmail.vanyadubik.homeassistant.resource.inverter_saved
import com.gmail.vanyadubik.homeassistant.resource.thermostat_cloud_email
import com.gmail.vanyadubik.homeassistant.resource.thermostat_cloud_hint
import com.gmail.vanyadubik.homeassistant.resource.thermostat_cloud_invalid
import com.gmail.vanyadubik.homeassistant.resource.thermostat_cloud_password
import com.gmail.vanyadubik.homeassistant.resource.thermostat_device_id_label
import com.gmail.vanyadubik.homeassistant.resource.thermostat_section_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private class ThermostatSettingsActions(
    val onRegionChanged: (CloudRegion) -> Unit,
    val onDeviceIdChanged: (String) -> Unit,
    val onEmailChanged: (String) -> Unit,
    val onPasswordChanged: (String) -> Unit,
    val onSave: () -> Unit,
)

/** The connection settings of the thermostat; the host puts them on its own settings screen. */
@Composable
fun ThermostatSettingsSection(viewModel: ThermostatSettingsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ThermostatSettingsContent(
        state = state,
        actions = ThermostatSettingsActions(
            onRegionChanged = viewModel::onRegionChanged,
            onDeviceIdChanged = viewModel::onDeviceIdChanged,
            onEmailChanged = viewModel::onEmailChanged,
            onPasswordChanged = viewModel::onPasswordChanged,
            onSave = viewModel::save,
        ),
    )
}

@Composable
private fun ThermostatSettingsContent(state: ThermostatSettingsUiState, actions: ThermostatSettingsActions) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(Res.string.thermostat_section_title),
            color = DesignColors.textSecondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 4.dp, top = 4.dp),
        )

        GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(Res.string.inverter_cloud_region_label),
                    color = DesignColors.textSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                DesignSegmentedControl(
                    options = listOf(
                        CloudRegion.Eu to stringResource(Res.string.inverter_cloud_region_eu),
                        CloudRegion.Us to stringResource(Res.string.inverter_cloud_region_us),
                    ),
                    selected = state.region,
                    onSelect = actions.onRegionChanged,
                )
                DesignTextField(
                    value = state.deviceId,
                    onValueChange = actions.onDeviceIdChanged,
                    label = stringResource(Res.string.thermostat_device_id_label),
                    keyboardType = KeyboardType.Text,
                )
                DesignTextField(
                    value = state.email,
                    onValueChange = actions.onEmailChanged,
                    label = stringResource(Res.string.thermostat_cloud_email),
                    keyboardType = KeyboardType.Email,
                )
                DesignTextField(
                    value = state.password,
                    onValueChange = actions.onPasswordChanged,
                    label = stringResource(Res.string.thermostat_cloud_password),
                    keyboardType = KeyboardType.Password,
                    visualTransformation = PasswordVisualTransformation(),
                )
                if (state.hasSavedPassword) Hint(stringResource(Res.string.inverter_cloud_password_saved))
                Hint(stringResource(Res.string.thermostat_cloud_hint))

                when (state.message) {
                    ThermostatSettingsMessage.Saved -> Message(stringResource(Res.string.inverter_saved), DesignColors.teal)
                    ThermostatSettingsMessage.Invalid -> Message(stringResource(Res.string.thermostat_cloud_invalid), DesignColors.danger)
                    null -> Unit
                }
                DesignButton(text = stringResource(Res.string.inverter_save), onClick = actions.onSave, enabled = state.isLoaded)
            }
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text = text, color = DesignColors.textMuted, fontSize = 12.sp)
}

@Composable
private fun Message(text: String, color: androidx.compose.ui.graphics.Color) {
    Text(text = text, color = color, fontSize = 13.sp, fontWeight = FontWeight.Bold)
}
