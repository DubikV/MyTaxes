package com.gmail.vanyadubik.homeassistant.featuresmartdevice.screens.devices

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gmail.vanyadubik.homeassistant.commonui.utils.localizedMessage
import com.gmail.vanyadubik.homeassistant.domen.model.DAY_MINUTES
import com.gmail.vanyadubik.homeassistant.domen.model.DeviceSchedule
import com.gmail.vanyadubik.homeassistant.domen.model.DiscoveredSmartDevice
import com.gmail.vanyadubik.homeassistant.domen.model.SchedulePeriod
import com.gmail.vanyadubik.homeassistant.domen.model.ResultState
import com.gmail.vanyadubik.homeassistant.domen.model.SmartDevice
import com.gmail.vanyadubik.homeassistant.domen.usecase.SmartDeviceUseCase
import com.gmail.vanyadubik.homeassistant.featuresmartdevice.model.SchedulePeriodForm
import com.gmail.vanyadubik.homeassistant.featuresmartdevice.model.SmartDeviceForm
import com.gmail.vanyadubik.homeassistant.featuresmartdevice.model.SmartDeviceItem
import com.gmail.vanyadubik.homeassistant.featuresmartdevice.model.SmartDeviceSearch
import com.gmail.vanyadubik.homeassistant.featuresmartdevice.model.SmartDeviceStatus
import com.gmail.vanyadubik.homeassistant.featuresmartdevice.model.SmartDevicesUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/** The list of the smart devices and what is known about each; used by the screen and by the card on the overview. */
class SmartDevicesViewModel(
    private val smartDeviceUseCase: SmartDeviceUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(SmartDevicesUiState())
    val state: StateFlow<SmartDevicesUiState> = _state

    private var lastAction: (suspend () -> ResultState<Boolean>)? = null
    private var searchJob: Job? = null

    init {
        // the devices are read once and again whenever the list is changed
        viewModelScope.launch { smartDeviceUseCase.devices.collect(::onDevices) }
    }

    private fun onDevices(devices: List<SmartDevice>) {
        val known = _state.value.items.associateBy { it.device.id }
        // a device whose address was not changed keeps what was read from it (a new schedule or name does not need a new reading)
        val items = devices.map { device ->
            known[device.id]?.takeIf { it.device.host == device.host }?.copy(device = device) ?: SmartDeviceItem(device)
        }
        _state.update { it.copy(items = items, isLoaded = true) }
        items.filter { it.status == SmartDeviceStatus.Loading }.forEach { load(it.device) }
    }

    /** Reads every device again; the last reading stays on screen until the new one comes. */
    fun refresh() {
        val items = _state.value.items
        if (items.any { it.status == SmartDeviceStatus.Loading }) return
        _state.update { current -> current.copy(items = current.items.map { it.copy(status = SmartDeviceStatus.Loading) }) }
        items.forEach { load(it.device) }
    }

    fun refresh(device: SmartDevice) {
        updateItem(device.id) { it.copy(status = SmartDeviceStatus.Loading) }
        load(device)
    }

    private fun load(device: SmartDevice) {
        viewModelScope.launch {
            when (val result = smartDeviceUseCase.fetchSnapshot(device)) {
                is ResultState.Success ->
                    updateItem(device.id) {
                        it.copy(status = SmartDeviceStatus.Ready, isOn = result.data?.isOn ?: false, errorMessage = null)
                    }
                is ResultState.Error -> {
                    val text = result.localizedMessage()
                    updateItem(device.id) { it.copy(status = SmartDeviceStatus.Error, errorMessage = text) }
                }
                else -> Unit
            }
        }
    }

    fun setPower(device: SmartDevice, on: Boolean) {
        runAction(device.id) {
            val result = smartDeviceUseCase.setPower(device, on)
            if (result is ResultState.Success) updateItem(device.id) { it.copy(isOn = on, status = SmartDeviceStatus.Ready, errorMessage = null) }
            result
        }
    }

    fun retryLastAction() {
        val action = lastAction ?: return
        _state.update { it.copy(actionError = null) }
        runAction(null, action)
    }

    fun dismissActionError() {
        lastAction = null
        _state.update { it.copy(actionError = null) }
    }

    private fun runAction(deviceId: String?, action: suspend () -> ResultState<Boolean>) {
        lastAction = action
        viewModelScope.launch {
            deviceId?.let { id -> updateItem(id) { it.copy(isSending = true) } }
            val result = action()
            _state.update { current -> current.copy(items = current.items.map { it.copy(isSending = false) }) }
            when (result) {
                is ResultState.Success -> lastAction = null
                is ResultState.Error -> {
                    val text = result.localizedMessage()
                    _state.update { it.copy(actionError = text) }
                }
                else -> Unit
            }
        }
    }

    /** Asks the network which devices are there; they are shown in a sheet and one of them can be added. */
    fun onSearchClicked() {
        searchJob?.cancel()
        _state.update { it.copy(search = SmartDeviceSearch()) }
        searchJob = viewModelScope.launch {
            val search = when (val result = smartDeviceUseCase.discover()) {
                is ResultState.Success -> SmartDeviceSearch(isSearching = false, found = result.data.orEmpty())
                is ResultState.Error -> SmartDeviceSearch(isSearching = false, errorMessage = result.localizedMessage())
                else -> SmartDeviceSearch(isSearching = false)
            }
            _state.update { it.copy(search = search) }
        }
    }

    fun dismissSearch() {
        searchJob?.cancel()
        _state.update { it.copy(search = null) }
    }

    /** The device that was chosen from the search goes to the form, where its name can be changed before it is added. */
    fun onFoundSelected(found: DiscoveredSmartDevice) {
        searchJob?.cancel()
        val name = if (found.deviceId.isBlank()) "" else "CozyLife ${found.deviceId.takeLast(DEVICE_ID_SUFFIX)}"
        _state.update { it.copy(search = null, form = SmartDeviceForm(name = name, host = found.host)) }
    }

    /** Opens the schedule of [device] on today's day of the week. */
    fun onScheduleClicked(device: SmartDevice) {
        val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).dayOfWeek.isoDayNumber
        _state.update { it.copy(scheduleDeviceId = device.id, scheduleDay = today) }
    }

    fun dismissSchedule() = _state.update { it.copy(scheduleDeviceId = null, periodForm = null, copyConfirm = false) }

    fun onScheduleDaySelected(day: Int) = _state.update { it.copy(scheduleDay = day) }

    /** Turns the schedule of the open device on or off; the periods are kept. */
    fun setScheduleEnabled(enabled: Boolean) = changeSchedule { it.copy(enabled = enabled) }

    fun onAddPeriodClicked() = _state.update { it.copy(periodForm = SchedulePeriodForm()) }

    fun onEditPeriodClicked(index: Int) {
        val state = _state.value
        val period = openSchedule()?.periodsOf(state.scheduleDay)?.getOrNull(index) ?: return
        _state.update { it.copy(periodForm = SchedulePeriodForm(index = index, startMinutes = period.startMinutes, endMinutes = period.endMinutes)) }
    }

    /** The slider moved; a period is never shorter than one step of it. */
    fun onPeriodRangeChanged(startMinutes: Int, endMinutes: Int) {
        var start = startMinutes
        var end = endMinutes
        if (end - start < PERIOD_STEP_MINUTES) {
            if (start + PERIOD_STEP_MINUTES <= DAY_MINUTES) end = start + PERIOD_STEP_MINUTES else start = end - PERIOD_STEP_MINUTES
        }
        _state.update { state -> state.copy(periodForm = state.periodForm?.copy(startMinutes = start, endMinutes = end)) }
    }

    fun dismissPeriod() = _state.update { it.copy(periodForm = null) }

    /** Saves the period on the selected day; periods of the day that overlap are joined. */
    fun savePeriod() {
        val form = _state.value.periodForm ?: return
        val day = _state.value.scheduleDay
        val period = SchedulePeriod(startMinutes = form.startMinutes, endMinutes = form.endMinutes)
        changeSchedule { schedule ->
            val periods = schedule.periodsOf(day)
            val changed = if (form.index != null && form.index in periods.indices) {
                periods.toMutableList().also { it[form.index] = period }
            } else {
                periods + period
            }
            schedule.withDay(day, changed)
        }
        _state.update { it.copy(periodForm = null) }
    }

    fun onDeletePeriodClicked(index: Int) {
        val day = _state.value.scheduleDay
        changeSchedule { schedule -> schedule.withDay(day, schedule.periodsOf(day).filterIndexed { i, _ -> i != index }) }
    }

    fun onCopyToAllClicked() = _state.update { it.copy(copyConfirm = true) }

    fun dismissCopy() = _state.update { it.copy(copyConfirm = false) }

    /** The periods of the selected day replace the periods of every other day. */
    fun confirmCopyToAll() {
        val day = _state.value.scheduleDay
        _state.update { it.copy(copyConfirm = false) }
        changeSchedule { it.withDayCopiedToAll(day) }
    }

    private fun openSchedule(): DeviceSchedule? =
        _state.value.items.firstOrNull { it.device.id == _state.value.scheduleDeviceId }?.device?.schedule

    private fun changeSchedule(transform: (DeviceSchedule) -> DeviceSchedule) {
        val state = _state.value
        val device = state.items.firstOrNull { it.device.id == state.scheduleDeviceId }?.device ?: return
        viewModelScope.launch { smartDeviceUseCase.setSchedule(device.id, transform(device.schedule)) }
    }

    fun onAddClicked() = _state.update { it.copy(form = SmartDeviceForm()) }

    fun onEditClicked(device: SmartDevice) =
        _state.update { it.copy(form = SmartDeviceForm(id = device.id, name = device.name, host = device.host)) }

    fun onNameChanged(value: String) = _state.update { state -> state.copy(form = state.form?.copy(name = value)) }

    fun onHostChanged(value: String) = _state.update { state -> state.copy(form = state.form?.copy(host = value, hostInvalid = false)) }

    fun dismissForm() = _state.update { it.copy(form = null) }

    fun saveForm() {
        val form = _state.value.form ?: return
        viewModelScope.launch {
            if (smartDeviceUseCase.saveDevice(form.id, form.name, form.host)) {
                _state.update { it.copy(form = null) }
            } else {
                _state.update { state -> state.copy(form = state.form?.copy(hostInvalid = true)) }
            }
        }
    }

    fun onDeleteClicked(item: SmartDeviceItem) = _state.update { it.copy(deviceToDelete = item) }

    fun dismissDelete() = _state.update { it.copy(deviceToDelete = null) }

    fun confirmDelete() {
        val item = _state.value.deviceToDelete ?: return
        _state.update { it.copy(deviceToDelete = null) }
        viewModelScope.launch { smartDeviceUseCase.removeDevice(item.device.id) }
    }

    private companion object {
        const val DEVICE_ID_SUFFIX = 4

        /** The step of the slider of a period, in minutes */
        const val PERIOD_STEP_MINUTES = 15
    }

    private fun updateItem(id: String, transform: (SmartDeviceItem) -> SmartDeviceItem) {
        _state.update { state -> state.copy(items = state.items.map { if (it.device.id == id) transform(it) else it }) }
    }
}
