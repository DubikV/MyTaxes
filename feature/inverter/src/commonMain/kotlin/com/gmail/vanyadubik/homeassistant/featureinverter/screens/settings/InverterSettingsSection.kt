package com.gmail.vanyadubik.homeassistant.featureinverter.screens.settings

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
import com.gmail.vanyadubik.homeassistant.domen.model.InverterSource
import com.gmail.vanyadubik.homeassistant.featureinverter.model.SettingsMessage
import com.gmail.vanyadubik.homeassistant.featureinverter.model.SettingsUiState
import com.gmail.vanyadubik.homeassistant.resource.Res
import com.gmail.vanyadubik.homeassistant.resource.inverter_battery_capacity_label
import com.gmail.vanyadubik.homeassistant.resource.inverter_cloud_app_missing
import com.gmail.vanyadubik.homeassistant.resource.inverter_cloud_email
import com.gmail.vanyadubik.homeassistant.resource.inverter_cloud_hint
import com.gmail.vanyadubik.homeassistant.resource.inverter_cloud_invalid
import com.gmail.vanyadubik.homeassistant.resource.inverter_cloud_password
import com.gmail.vanyadubik.homeassistant.resource.inverter_cloud_password_saved
import com.gmail.vanyadubik.homeassistant.resource.inverter_cloud_region_eu
import com.gmail.vanyadubik.homeassistant.resource.inverter_cloud_region_label
import com.gmail.vanyadubik.homeassistant.resource.inverter_cloud_region_us
import com.gmail.vanyadubik.homeassistant.resource.inverter_connection_hint
import com.gmail.vanyadubik.homeassistant.resource.inverter_connection_invalid
import com.gmail.vanyadubik.homeassistant.resource.inverter_connection_section
import com.gmail.vanyadubik.homeassistant.resource.inverter_host_label
import com.gmail.vanyadubik.homeassistant.resource.inverter_min_grid_voltage_label
import com.gmail.vanyadubik.homeassistant.resource.inverter_save
import com.gmail.vanyadubik.homeassistant.resource.inverter_saved
import com.gmail.vanyadubik.homeassistant.resource.inverter_serial_label
import com.gmail.vanyadubik.homeassistant.resource.inverter_source_cloud
import com.gmail.vanyadubik.homeassistant.resource.inverter_source_label
import com.gmail.vanyadubik.homeassistant.resource.inverter_source_local
import com.gmail.vanyadubik.homeassistant.resource.inverter_tariff_label
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private class SettingsActions(
    val onSourceChanged: (InverterSource) -> Unit,
    val onHostChanged: (String) -> Unit,
    val onLoggerSerialChanged: (String) -> Unit,
    val onTariffChanged: (String) -> Unit,
    val onBatteryCapacityChanged: (String) -> Unit,
    val onMinGridVoltageChanged: (String) -> Unit,
    val onCloudRegionChanged: (CloudRegion) -> Unit,
    val onCloudEmailChanged: (String) -> Unit,
    val onCloudPasswordChanged: (String) -> Unit,
    val onSave: () -> Unit,
)

/** The connection settings of the inverter; the host puts them on its own settings screen. */
@Composable
fun InverterSettingsSection(viewModel: SettingsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    InverterSettingsContent(
        state = state,
        actions = SettingsActions(
            onSourceChanged = viewModel::onSourceChanged,
            onHostChanged = viewModel::onHostChanged,
            onLoggerSerialChanged = viewModel::onLoggerSerialChanged,
            onTariffChanged = viewModel::onTariffChanged,
            onBatteryCapacityChanged = viewModel::onBatteryCapacityChanged,
            onMinGridVoltageChanged = viewModel::onMinGridVoltageChanged,
            onCloudRegionChanged = viewModel::onCloudRegionChanged,
            onCloudEmailChanged = viewModel::onCloudEmailChanged,
            onCloudPasswordChanged = viewModel::onCloudPasswordChanged,
            onSave = viewModel::save,
        ),
    )
}

@Composable
private fun InverterSettingsContent(state: SettingsUiState, actions: SettingsActions) {
    SectionTitle(stringResource(Res.string.inverter_source_label))
    DesignSegmentedControl(
        options = listOf(
            InverterSource.Local to stringResource(Res.string.inverter_source_local),
            InverterSource.Cloud to stringResource(Res.string.inverter_source_cloud),
        ),
        selected = state.source,
        onSelect = actions.onSourceChanged,
    )

    SectionTitle(stringResource(Res.string.inverter_connection_section))
    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (state.source) {
                InverterSource.Local -> LocalFields(state, actions)
                InverterSource.Cloud -> CloudFields(state, actions)
            }
            DesignTextField(
                value = state.tariff,
                onValueChange = actions.onTariffChanged,
                label = stringResource(Res.string.inverter_tariff_label),
                keyboardType = KeyboardType.Decimal,
            )
            DesignTextField(
                value = state.batteryCapacity,
                onValueChange = actions.onBatteryCapacityChanged,
                label = stringResource(Res.string.inverter_battery_capacity_label),
                keyboardType = KeyboardType.Decimal,
            )
            DesignTextField(
                value = state.minGridVoltage,
                onValueChange = actions.onMinGridVoltageChanged,
                label = stringResource(Res.string.inverter_min_grid_voltage_label),
                keyboardType = KeyboardType.Decimal,
            )
            when (state.message) {
                SettingsMessage.Saved -> Message(stringResource(Res.string.inverter_saved), DesignColors.teal)
                SettingsMessage.InvalidLocal -> Message(stringResource(Res.string.inverter_connection_invalid), DesignColors.danger)
                SettingsMessage.InvalidCloud -> Message(stringResource(Res.string.inverter_cloud_invalid), DesignColors.danger)
                else -> Unit
            }
            DesignButton(text = stringResource(Res.string.inverter_save), onClick = actions.onSave, enabled = state.isLoaded)
        }
    }
}

@Composable
private fun LocalFields(state: SettingsUiState, actions: SettingsActions) {
    DesignTextField(
        value = state.host,
        onValueChange = actions.onHostChanged,
        label = stringResource(Res.string.inverter_host_label),
        keyboardType = KeyboardType.Uri,
    )
    DesignTextField(
        value = state.loggerSerial,
        onValueChange = actions.onLoggerSerialChanged,
        label = stringResource(Res.string.inverter_serial_label),
        keyboardType = KeyboardType.Number,
    )
    Hint(stringResource(Res.string.inverter_connection_hint))
}

@Composable
private fun CloudFields(state: SettingsUiState, actions: SettingsActions) {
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
        selected = state.cloudRegion,
        onSelect = actions.onCloudRegionChanged,
    )
    DesignTextField(
        value = state.cloudEmail,
        onValueChange = actions.onCloudEmailChanged,
        label = stringResource(Res.string.inverter_cloud_email),
        keyboardType = KeyboardType.Email,
    )
    DesignTextField(
        value = state.cloudPassword,
        onValueChange = actions.onCloudPasswordChanged,
        label = stringResource(Res.string.inverter_cloud_password),
        keyboardType = KeyboardType.Password,
        visualTransformation = PasswordVisualTransformation(),
    )
    if (state.hasSavedCloudPassword) Hint(stringResource(Res.string.inverter_cloud_password_saved))
    Hint(stringResource(Res.string.inverter_cloud_hint))
    if (!state.isCloudAppConfigured) Message(stringResource(Res.string.inverter_cloud_app_missing), DesignColors.danger)
}

@Composable
private fun Hint(text: String) {
    Text(text = text, color = DesignColors.textMuted, fontSize = 12.sp)
}

@Composable
private fun Message(text: String, color: androidx.compose.ui.graphics.Color) {
    Text(text = text, color = color, fontSize = 13.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        color = DesignColors.textSecondary,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp),
    )
}
