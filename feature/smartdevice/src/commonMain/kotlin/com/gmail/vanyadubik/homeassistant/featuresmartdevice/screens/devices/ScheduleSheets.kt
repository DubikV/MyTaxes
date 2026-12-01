package com.gmail.vanyadubik.homeassistant.featuresmartdevice.screens.devices

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignButton
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignChipGroup
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignColors
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.GlassCard
import com.gmail.vanyadubik.homeassistant.commonui.ui.dialog.ConfirmBottomSheet
import com.gmail.vanyadubik.homeassistant.domen.model.DAY_MINUTES
import com.gmail.vanyadubik.homeassistant.domen.model.SchedulePeriod
import com.gmail.vanyadubik.homeassistant.featuresmartdevice.model.SchedulePeriodForm
import com.gmail.vanyadubik.homeassistant.featuresmartdevice.model.SmartDeviceItem
import com.gmail.vanyadubik.homeassistant.resource.Res
import com.gmail.vanyadubik.homeassistant.resource.inverter_save
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_day_fri
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_day_mon
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_day_sat
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_day_sun
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_day_thu
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_day_tue
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_day_wed
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_delete
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_period_add
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_period_from
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_period_title
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_period_to
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_schedule_copy
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_schedule_day_empty
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_schedule_hint
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_schedule_off
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_schedule_on
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_schedule_title
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_schedule_turn_off
import com.gmail.vanyadubik.homeassistant.resource.smartdevice_schedule_turn_on
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/** The schedule of a device: the button that turns it on or off, and the periods of work of every day. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ScheduleSheet(
    item: SmartDeviceItem,
    day: Int,
    onDaySelected: (Int) -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onAddPeriod: () -> Unit,
    onEditPeriod: (Int) -> Unit,
    onDeletePeriod: (Int) -> Unit,
    onCopyToAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    val schedule = item.device.schedule
    val periods = schedule.periodsOf(day)
    val dayNames = dayNames()
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(Res.string.smartdevice_schedule_title, item.device.name),
                color = DesignColors.text,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(if (schedule.enabled) Res.string.smartdevice_schedule_on else Res.string.smartdevice_schedule_off),
                color = if (schedule.enabled) DesignColors.teal else DesignColors.textMuted,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
            if (schedule.enabled) {
                DesignButton(
                    text = stringResource(Res.string.smartdevice_schedule_turn_off),
                    onClick = { onEnabledChange(false) },
                    outlined = true,
                    color = DesignColors.danger,
                )
            } else {
                // a schedule without periods would switch the device off for good
                DesignButton(
                    text = stringResource(Res.string.smartdevice_schedule_turn_on),
                    onClick = { onEnabledChange(true) },
                    enabled = schedule.hasPeriods,
                )
            }

            DesignChipGroup(
                options = dayNames.mapIndexed { index, name -> (index + 1) to name },
                selected = day,
                onSelect = onDaySelected,
            )
            DayTimeline(periods = periods)

            if (periods.isEmpty()) {
                Text(text = stringResource(Res.string.smartdevice_schedule_day_empty), color = DesignColors.textMuted, fontSize = 14.sp)
            }
            periods.forEachIndexed { index, period ->
                PeriodRow(period = period, onClick = { onEditPeriod(index) }, onDelete = { onDeletePeriod(index) })
            }
            DesignButton(
                text = stringResource(Res.string.smartdevice_period_add),
                onClick = onAddPeriod,
                outlined = true,
                icon = Icons.Default.Add,
            )
            DesignButton(
                text = stringResource(Res.string.smartdevice_schedule_copy),
                onClick = onCopyToAll,
                outlined = true,
                enabled = periods.isNotEmpty(),
                icon = Icons.Default.ContentCopy,
            )
            Text(text = stringResource(Res.string.smartdevice_schedule_hint), color = DesignColors.textMuted, fontSize = 12.sp)
            Spacer(modifier = Modifier.size(8.dp))
        }
    }
}

@Composable
private fun PeriodRow(period: SchedulePeriod, onClick: () -> Unit, onDelete: () -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${formatTime(period.startMinutes)} – ${formatTime(period.endMinutes)}",
                color = DesignColors.text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = stringResource(Res.string.smartdevice_delete), tint = DesignColors.textMuted)
            }
        }
    }
}

/** The day as a scale of 24 hours with the periods of work filled in. */
@Composable
private fun DayTimeline(periods: List<SchedulePeriod>, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val track = DesignColors.border
        val fill = DesignColors.accent
        Canvas(modifier = Modifier.fillMaxWidth().height(14.dp)) {
            val radius = CornerRadius(size.height / 2, size.height / 2)
            drawRoundRect(color = track, size = size, cornerRadius = radius)
            periods.forEach { period ->
                val left = size.width * period.startMinutes / DAY_MINUTES
                val right = size.width * period.endMinutes / DAY_MINUTES
                drawRoundRect(color = fill, topLeft = Offset(left, 0f), size = Size(right - left, size.height), cornerRadius = radius)
            }
        }
        HourScale()
    }
}

/** The hours under a scale or a slider. */
@Composable
private fun HourScale(modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        SCALE_HOURS.forEach { hour -> Text(text = hour.toString(), color = DesignColors.textMuted, fontSize = 11.sp) }
    }
}

/** One period of work on the selected day, set with a slider over the 24 hours of the day. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PeriodSheet(
    form: SchedulePeriodForm,
    onRangeChanged: (startMinutes: Int, endMinutes: Int) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    ConfirmBottomSheet(
        title = stringResource(Res.string.smartdevice_period_title),
        confirmText = stringResource(Res.string.inverter_save),
        onConfirm = onSave,
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                TimeLabel(caption = stringResource(Res.string.smartdevice_period_from), minutes = form.startMinutes)
                TimeLabel(caption = stringResource(Res.string.smartdevice_period_to), minutes = form.endMinutes)
            }
            RangeSlider(
                value = (form.startMinutes.toFloat() / STEP_MINUTES)..(form.endMinutes.toFloat() / STEP_MINUTES),
                onValueChange = { range ->
                    onRangeChanged(range.start.roundToInt() * STEP_MINUTES, range.endInclusive.roundToInt() * STEP_MINUTES)
                },
                valueRange = 0f..(DAY_MINUTES / STEP_MINUTES).toFloat(),
                // one step is a quarter of an hour: the slider has a stop at each of them
                steps = DAY_MINUTES / STEP_MINUTES - 1,
            )
            HourScale(modifier = Modifier.padding(horizontal = 10.dp))
        }
    }
}

@Composable
private fun TimeLabel(caption: String, minutes: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = caption, color = DesignColors.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Text(text = formatTime(minutes), color = DesignColors.text, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
    }
}

/** The short name of [day] (1 = Monday … 7 = Sunday). */
@Composable
internal fun dayName(day: Int): String = dayNames()[day - 1]

/** The short names of the days, Monday first. */
@Composable
private fun dayNames(): List<String> = listOf(
    stringResource(Res.string.smartdevice_day_mon),
    stringResource(Res.string.smartdevice_day_tue),
    stringResource(Res.string.smartdevice_day_wed),
    stringResource(Res.string.smartdevice_day_thu),
    stringResource(Res.string.smartdevice_day_fri),
    stringResource(Res.string.smartdevice_day_sat),
    stringResource(Res.string.smartdevice_day_sun),
)

internal fun formatTime(minutes: Int): String =
    "${(minutes / 60).toString().padStart(2, '0')}:${(minutes % 60).toString().padStart(2, '0')}"

private const val STEP_MINUTES = 15
private val SCALE_HOURS = listOf(0, 6, 12, 18, 24)
