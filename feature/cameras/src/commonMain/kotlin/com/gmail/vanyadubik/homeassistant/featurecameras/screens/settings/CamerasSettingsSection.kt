package com.gmail.vanyadubik.homeassistant.featurecameras.screens.settings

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
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignTextField
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.GlassCard
import com.gmail.vanyadubik.homeassistant.featurecameras.model.CamerasSettingsMessage
import com.gmail.vanyadubik.homeassistant.featurecameras.model.CamerasSettingsUiState
import com.gmail.vanyadubik.homeassistant.resource.Res
import com.gmail.vanyadubik.homeassistant.resource.cameras_host_label
import com.gmail.vanyadubik.homeassistant.resource.cameras_http_port_label
import com.gmail.vanyadubik.homeassistant.resource.cameras_password_label
import com.gmail.vanyadubik.homeassistant.resource.cameras_rtsp_port_label
import com.gmail.vanyadubik.homeassistant.resource.cameras_settings_hint
import com.gmail.vanyadubik.homeassistant.resource.cameras_settings_invalid
import com.gmail.vanyadubik.homeassistant.resource.cameras_settings_section
import com.gmail.vanyadubik.homeassistant.resource.cameras_username_label
import com.gmail.vanyadubik.homeassistant.resource.inverter_cloud_password_saved
import com.gmail.vanyadubik.homeassistant.resource.inverter_save
import com.gmail.vanyadubik.homeassistant.resource.inverter_saved
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private class CamerasSettingsActions(
    val onHostChanged: (String) -> Unit,
    val onHttpPortChanged: (String) -> Unit,
    val onRtspPortChanged: (String) -> Unit,
    val onUsernameChanged: (String) -> Unit,
    val onPasswordChanged: (String) -> Unit,
    val onSave: () -> Unit,
)

/** The connection to the Hikvision recorder; the host puts it on its own settings screen. */
@Composable
fun CamerasSettingsSection(viewModel: CamerasSettingsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CamerasSettingsContent(
        state = state,
        actions = CamerasSettingsActions(
            onHostChanged = viewModel::onHostChanged,
            onHttpPortChanged = viewModel::onHttpPortChanged,
            onRtspPortChanged = viewModel::onRtspPortChanged,
            onUsernameChanged = viewModel::onUsernameChanged,
            onPasswordChanged = viewModel::onPasswordChanged,
            onSave = viewModel::save,
        ),
    )
}

@Composable
private fun CamerasSettingsContent(state: CamerasSettingsUiState, actions: CamerasSettingsActions) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(Res.string.cameras_settings_section),
            color = DesignColors.textSecondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 4.dp, top = 4.dp),
        )
        GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DesignTextField(
                    value = state.host,
                    onValueChange = actions.onHostChanged,
                    label = stringResource(Res.string.cameras_host_label),
                    keyboardType = KeyboardType.Uri,
                )
                DesignTextField(
                    value = state.httpPort,
                    onValueChange = actions.onHttpPortChanged,
                    label = stringResource(Res.string.cameras_http_port_label),
                    keyboardType = KeyboardType.Number,
                )
                DesignTextField(
                    value = state.rtspPort,
                    onValueChange = actions.onRtspPortChanged,
                    label = stringResource(Res.string.cameras_rtsp_port_label),
                    keyboardType = KeyboardType.Number,
                )
                DesignTextField(
                    value = state.username,
                    onValueChange = actions.onUsernameChanged,
                    label = stringResource(Res.string.cameras_username_label),
                    keyboardType = KeyboardType.Text,
                )
                DesignTextField(
                    value = state.password,
                    onValueChange = actions.onPasswordChanged,
                    label = stringResource(Res.string.cameras_password_label),
                    keyboardType = KeyboardType.Password,
                    visualTransformation = PasswordVisualTransformation(),
                )
                if (state.hasSavedPassword) Hint(stringResource(Res.string.inverter_cloud_password_saved))
                Hint(stringResource(Res.string.cameras_settings_hint))

                when (state.message) {
                    CamerasSettingsMessage.Saved -> Message(stringResource(Res.string.inverter_saved), DesignColors.teal)
                    CamerasSettingsMessage.Invalid -> Message(stringResource(Res.string.cameras_settings_invalid), DesignColors.danger)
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
