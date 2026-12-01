package com.gmail.vanyadubik.homeassistant.featuresmartdevice.screens.devices

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignButton
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignColors
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignPullToRefreshBox
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignTextField
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.GlassCard
import com.gmail.vanyadubik.homeassistant.commonui.ui.dialog.ConfirmBottomSheet
import com.gmail.vanyadubik.homeassistant.featuresmartdevice.model.SmartDeviceForm
import com.gmail.vanyadubik.homeassistant.domen.model.DiscoveredSmartDevice
import com.gmail.vanyadubik.homeassistant.featuresmartdevice.model.SmartDeviceItem
import com.gmail.vanyadubik.homeassistant.featuresmartdevice.model.SmartDeviceSearch
import com.gmail.vanyadubik.homeassistant.featuresmartdevice.model.SmartDeviceStatus
import com.gmail.vanyadubik.homeassistant.featuresmartdevice.model.SmartDevicesUiState
import com.gmail.vanyadubik.homeassistant.resource.Res
import com.gmail.vanyadubik.homeassistant.resource.back
import com.gmail.vanyadubik.homeassistant.resource.inverter_save
import com.gmail.vanyadubik.homeassistant.resource.oops_error_title
import com.gmail.vanyadubik.homeassistant.resource.retry
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_add
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_already_added
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_schedule
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_schedule_on
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_search
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_search_again
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_search_empty
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_search_title
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_searching
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_copy_confirm
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_copy_message
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_copy_title
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_delete
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_delete_message
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_delete_title
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_edit
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_empty
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_empty_hint
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_hint
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_host_invalid
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_host_label
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_name_label
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_status_off
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_status_on
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** The list of the smart devices: switch each one, add, change and delete them. */
@Composable
fun SmartDevicesScreen(onBack: () -> Unit, viewModel: SmartDevicesViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // the first load is started by the view model itself
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    SmartDevicesContent(
        state = state,
        onBack = onBack,
        viewModel = viewModel,
    )
}

@Composable
private fun SmartDevicesContent(state: SmartDevicesUiState, onBack: () -> Unit, viewModel: SmartDevicesViewModel) {
    // pulling the list down reads every device again; the indicator stays until they have all answered
    DesignPullToRefreshBox(
        isRefreshing = state.items.any { it.status == SmartDeviceStatus.Loading },
        onRefresh = viewModel::refresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Header(onBack = onBack, onSearch = viewModel::onSearchClicked, onAdd = viewModel::onAddClicked)

            if (state.isLoaded && state.items.isEmpty()) {
                EmptyCard(onAdd = viewModel::onAddClicked)
            }
            state.items.forEach { item ->
                DeviceCard(
                    item = item,
                    onClick = { viewModel.onEditClicked(item.device) },
                    onPowerChange = { viewModel.setPower(item.device, it) },
                    onRefresh = { viewModel.refresh(item.device) },
                    onSchedule = { viewModel.onScheduleClicked(item.device) },
                    onDelete = { viewModel.onDeleteClicked(item) },
                )
            }
            Box(modifier = Modifier.size(8.dp))
        }
    }

    state.items.firstOrNull { it.device.id == state.scheduleDeviceId }?.let { item ->
        ScheduleSheet(
            item = item,
            day = state.scheduleDay,
            onDaySelected = viewModel::onScheduleDaySelected,
            onEnabledChange = viewModel::setScheduleEnabled,
            onAddPeriod = viewModel::onAddPeriodClicked,
            onEditPeriod = viewModel::onEditPeriodClicked,
            onDeletePeriod = viewModel::onDeletePeriodClicked,
            onCopyToAll = viewModel::onCopyToAllClicked,
            onDismiss = viewModel::dismissSchedule,
        )
    }

    if (state.copyConfirm) {
        ConfirmBottomSheet(
            title = stringResource(Res.string.smartdevice_copy_title),
            message = stringResource(Res.string.smartdevice_copy_message, dayName(state.scheduleDay)),
            confirmText = stringResource(Res.string.smartdevice_copy_confirm),
            onConfirm = viewModel::confirmCopyToAll,
            onDismiss = viewModel::dismissCopy,
        )
    }

    state.periodForm?.let { form ->
        PeriodSheet(
            form = form,
            onRangeChanged = viewModel::onPeriodRangeChanged,
            onSave = viewModel::savePeriod,
            onDismiss = viewModel::dismissPeriod,
        )
    }

    state.search?.let { search ->
        SearchSheet(
            search = search,
            addedHosts = state.items.map { it.device.host }.toSet(),
            onSelect = viewModel::onFoundSelected,
            onSearchAgain = viewModel::onSearchClicked,
            onDismiss = viewModel::dismissSearch,
        )
    }

    state.form?.let { form ->
        ConfirmBottomSheet(
            title = stringResource(if (form.id == null) Res.string.smartdevice_add else Res.string.smartdevice_edit),
            confirmText = stringResource(Res.string.inverter_save),
            onConfirm = viewModel::saveForm,
            onDismiss = viewModel::dismissForm,
        ) {
            FormFields(form = form, onNameChanged = viewModel::onNameChanged, onHostChanged = viewModel::onHostChanged)
        }
    }

    state.deviceToDelete?.let { item ->
        ConfirmBottomSheet(
            title = stringResource(Res.string.smartdevice_delete_title),
            message = stringResource(Res.string.smartdevice_delete_message, item.device.name),
            confirmText = stringResource(Res.string.smartdevice_delete),
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete,
        )
    }

    state.actionError?.let { error ->
        ConfirmBottomSheet(
            title = stringResource(Res.string.oops_error_title),
            message = error,
            confirmText = stringResource(Res.string.retry),
            onConfirm = viewModel::retryLastAction,
            onDismiss = viewModel::dismissActionError,
        )
    }
}

@Composable
private fun Header(onBack: () -> Unit, onSearch: () -> Unit, onAdd: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(top = 24.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(Res.string.back),
                tint = DesignColors.accent,
            )
        }
        Text(
            text = "HOME ASSISTANT / ${stringResource(Res.string.smartdevice_title).uppercase()}",
            color = DesignColors.accent,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 2.sp,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onSearch) {
            Icon(Icons.Default.Search, contentDescription = stringResource(Res.string.smartdevice_search), tint = DesignColors.accent)
        }
        IconButton(onClick = onAdd) {
            Icon(Icons.Default.Add, contentDescription = stringResource(Res.string.smartdevice_add), tint = DesignColors.accent)
        }
    }
}

/** What the search of the network found; a device that is already in the list cannot be chosen again. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchSheet(
    search: SmartDeviceSearch,
    addedHosts: Set<String>,
    onSelect: (DiscoveredSmartDevice) -> Unit,
    onSearchAgain: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(Res.string.smartdevice_search_title),
                color = DesignColors.text,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
            when {
                search.isSearching -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp, color = DesignColors.accent)
                    Text(text = stringResource(Res.string.smartdevice_searching), color = DesignColors.textMuted, fontSize = 14.sp)
                }
                search.errorMessage != null -> Text(text = search.errorMessage, color = DesignColors.danger, fontSize = 14.sp)
                search.found.isEmpty() ->
                    Text(text = stringResource(Res.string.smartdevice_search_empty), color = DesignColors.textMuted, fontSize = 14.sp)
            }
            search.found.forEach { found ->
                FoundDeviceRow(found = found, added = found.host in addedHosts, onClick = { onSelect(found) })
            }
            if (!search.isSearching) {
                DesignButton(text = stringResource(Res.string.smartdevice_search_again), onClick = onSearchAgain, outlined = true)
            }
            Box(modifier = Modifier.size(8.dp))
        }
    }
}

@Composable
private fun FoundDeviceRow(found: DiscoveredSmartDevice, added: Boolean, onClick: () -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), onClick = if (added) null else onClick) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Default.Power, contentDescription = null, tint = DesignColors.accent, modifier = Modifier.size(24.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = found.host, color = DesignColors.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                if (found.deviceId.isNotBlank()) {
                    Text(text = found.deviceId, color = DesignColors.textMuted, fontSize = 12.sp)
                }
            }
            if (added) {
                Text(text = stringResource(Res.string.smartdevice_already_added), color = DesignColors.textMuted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun EmptyCard(onAdd: () -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(Res.string.smartdevice_empty),
                color = DesignColors.text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(text = stringResource(Res.string.smartdevice_empty_hint), color = DesignColors.textMuted, fontSize = 13.sp)
            DesignButton(text = stringResource(Res.string.smartdevice_add), onClick = onAdd, icon = Icons.Default.Add)
        }
    }
}

@Composable
private fun DeviceCard(
    item: SmartDeviceItem,
    onClick: () -> Unit,
    onPowerChange: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onSchedule: () -> Unit,
    onDelete: () -> Unit,
) {
    val isError = item.status == SmartDeviceStatus.Error
    val color = when {
        isError -> DesignColors.danger
        item.status == SmartDeviceStatus.Ready && item.isOn -> DesignColors.teal
        else -> DesignColors.textMuted
    }
    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier.size(42.dp).background(color.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Power, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = item.device.name, color = DesignColors.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(text = item.device.host, color = DesignColors.textMuted, fontSize = 12.sp)
                when (item.status) {
                    SmartDeviceStatus.Loading -> Unit
                    SmartDeviceStatus.Ready -> Text(
                        text = stringResource(if (item.isOn) Res.string.smartdevice_status_on else Res.string.smartdevice_status_off),
                        color = color,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    SmartDeviceStatus.Error -> Text(
                        text = item.errorMessage.orEmpty(),
                        color = DesignColors.danger,
                        fontSize = 12.sp,
                    )
                }
                if (item.device.schedule.enabled) {
                    Text(
                        text = stringResource(Res.string.smartdevice_schedule_on),
                        color = DesignColors.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            when {
                item.status == SmartDeviceStatus.Loading ->
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp, color = DesignColors.accent)
                isError -> IconButton(onClick = onRefresh) {
                    Icon(Icons.Default.Refresh, contentDescription = stringResource(Res.string.retry), tint = DesignColors.accent)
                }
                else -> Switch(checked = item.isOn, onCheckedChange = onPowerChange, enabled = !item.isSending)
            }
            IconButton(onClick = onSchedule) {
                Icon(
                    Icons.Default.Schedule,
                    contentDescription = stringResource(Res.string.smartdevice_schedule),
                    tint = if (item.device.schedule.enabled) DesignColors.accent else DesignColors.textMuted,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = stringResource(Res.string.smartdevice_delete), tint = DesignColors.textMuted)
            }
        }
    }
}

@Composable
private fun FormFields(form: SmartDeviceForm, onNameChanged: (String) -> Unit, onHostChanged: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        DesignTextField(
            value = form.name,
            onValueChange = onNameChanged,
            label = stringResource(Res.string.smartdevice_name_label),
        )
        DesignTextField(
            value = form.host,
            onValueChange = onHostChanged,
            label = stringResource(Res.string.smartdevice_host_label),
            keyboardType = KeyboardType.Uri,
            errorText = if (form.hostInvalid) stringResource(Res.string.smartdevice_host_invalid) else null,
        )
        Text(text = stringResource(Res.string.smartdevice_hint), color = DesignColors.textMuted, fontSize = 12.sp)
    }
}
