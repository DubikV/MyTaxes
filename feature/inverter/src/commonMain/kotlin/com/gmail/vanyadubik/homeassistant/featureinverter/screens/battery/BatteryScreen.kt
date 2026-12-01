package com.gmail.vanyadubik.homeassistant.featureinverter.screens.battery

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gmail.vanyadubik.homeassistant.commonui.ui.adaptive.LocalWindowLayout
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignButton
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignColors
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.GlassCard
import com.gmail.vanyadubik.homeassistant.commonui.utils.formatNumber
import com.gmail.vanyadubik.homeassistant.domen.model.InverterSnapshot
import com.gmail.vanyadubik.homeassistant.domen.usecase.InverterUseCase
import com.gmail.vanyadubik.homeassistant.featureinverter.components.InverterHeader
import com.gmail.vanyadubik.homeassistant.featureinverter.components.InverterStateGate
import com.gmail.vanyadubik.homeassistant.featureinverter.components.kilowatts
import com.gmail.vanyadubik.homeassistant.featureinverter.model.BatteryUiState
import com.gmail.vanyadubik.homeassistant.featureinverter.model.InverterUiState
import com.gmail.vanyadubik.homeassistant.resource.Res
import com.gmail.vanyadubik.homeassistant.resource.inverter_battery_backup_caption
import com.gmail.vanyadubik.homeassistant.resource.inverter_battery_backup_setup
import com.gmail.vanyadubik.homeassistant.resource.inverter_battery_backup_title
import com.gmail.vanyadubik.homeassistant.resource.inverter_battery_charging
import com.gmail.vanyadubik.homeassistant.resource.inverter_battery_chart_title
import com.gmail.vanyadubik.homeassistant.resource.inverter_battery_current
import com.gmail.vanyadubik.homeassistant.resource.inverter_battery_discharging
import com.gmail.vanyadubik.homeassistant.resource.inverter_battery_eta
import com.gmail.vanyadubik.homeassistant.resource.inverter_battery_idle
import com.gmail.vanyadubik.homeassistant.resource.inverter_battery_temperature
import com.gmail.vanyadubik.homeassistant.resource.inverter_battery_voltage
import com.gmail.vanyadubik.homeassistant.resource.inverter_duration_hm
import com.gmail.vanyadubik.homeassistant.resource.inverter_duration_over_hours
import com.gmail.vanyadubik.homeassistant.resource.inverter_duration_m
import com.gmail.vanyadubik.homeassistant.resource.inverter_nav_battery
import com.gmail.vanyadubik.homeassistant.resource.inverter_open_settings
import com.gmail.vanyadubik.homeassistant.resource.inverter_today
import com.gmail.vanyadubik.homeassistant.resource.inverter_unit_a
import com.gmail.vanyadubik.homeassistant.resource.inverter_unit_c
import com.gmail.vanyadubik.homeassistant.resource.inverter_unit_kw
import com.gmail.vanyadubik.homeassistant.resource.inverter_unit_kwh
import com.gmail.vanyadubik.homeassistant.resource.inverter_unit_v
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToInt

private const val NO_VALUE = "—"
private const val SOC_HIGH = 50
private const val SOC_LOW = 25
private const val MAX_ETA_MINUTES = 48 * 60
private const val MAX_BACKUP_MINUTES = 72 * 60
private const val MIN_BACKUP_LOAD_W = 20
private const val MINUTES_IN_HOUR = 60
private const val CHART_HEIGHT = 60
private const val MIN_BAR_HEIGHT = 4

/** The colour of the battery by its charge: above 50% as in the design, 25-50% orange, below 25% red. */
private fun socColor(soc: Int): Color = when {
    soc > SOC_HIGH -> DesignColors.teal
    soc >= SOC_LOW -> DesignColors.orange
    else -> DesignColors.danger
}

@Composable
fun BatteryScreen(
    state: InverterUiState,
    battery: BatteryUiState,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val unitV = stringResource(Res.string.inverter_unit_v)
    val unitKwh = stringResource(Res.string.inverter_unit_kwh)
    val subtitle = listOfNotNull(
        state.snapshot?.batteryVoltage?.let { "${it.formatNumber(1)} $unitV" },
        battery.capacityKwh?.let { "${it.formatNumber(2)} $unitKwh" },
    ).joinToString(" · ").ifEmpty { null }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        InverterHeader(title = stringResource(Res.string.inverter_nav_battery), subtitle = subtitle)
        InverterStateGate(state = state, onRetry = onRefresh, onOpenSettings = onOpenSettings) { snapshot ->
            if (LocalWindowLayout.current.isLandscape) {
                // the charge and the backup time on the left, the readings and the chart on the right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ChargeCard(snapshot, battery.capacityKwh)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        BackupCard(snapshot, battery.capacityKwh, onOpenSettings)
                        MetricsRow(snapshot)
                        ChargeChartCard(battery.socToday)
                    }
                }
            } else {
                ChargeCard(snapshot, battery.capacityKwh)
                BackupCard(snapshot, battery.capacityKwh, onOpenSettings)
                MetricsRow(snapshot)
                ChargeChartCard(battery.socToday)
            }
        }
        Box(modifier = Modifier.padding(bottom = 8.dp))
    }
}

/** Minutes until the battery is full while charging or empty while discharging; null when it cannot be estimated. */
private fun etaMinutes(snapshot: InverterSnapshot, capacityKwh: Double?): Int? {
    val capacity = capacityKwh ?: return null
    val powerKw = abs(snapshot.batteryPowerW) / 1000.0
    if (powerKw <= 0.0) return null
    val energyKwh = when {
        snapshot.isBatteryCharging -> capacity * (100 - snapshot.batterySoc) / 100.0
        snapshot.isBatteryDischarging -> capacity * snapshot.batterySoc / 100.0
        else -> return null
    }
    return (energyKwh / powerKw * MINUTES_IN_HOUR).roundToInt().takeIf { it in 1..MAX_ETA_MINUTES }
}

@Composable
private fun ChargeCard(snapshot: InverterSnapshot, capacityKwh: Double?) {
    val color = socColor(snapshot.batterySoc)
    val status = when {
        snapshot.isBatteryCharging -> Res.string.inverter_battery_charging
        snapshot.isBatteryDischarging -> Res.string.inverter_battery_discharging
        else -> Res.string.inverter_battery_idle
    }
    val eta = etaMinutes(snapshot, capacityKwh)
    val etaText = eta?.let { minutes ->
        stringResource(Res.string.inverter_battery_eta, durationText(minutes), if (snapshot.isBatteryCharging) "100%" else "0%")
    }
    val sign = if (snapshot.batteryPowerW > 0) "+" else if (snapshot.batteryPowerW < 0) "-" else ""

    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(modifier = Modifier.size(200.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 16.dp.toPx()
                    val inset = stroke / 2
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    drawArc(
                        color = DesignColors.border,
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = color,
                        startAngle = 135f,
                        sweepAngle = 270f * snapshot.batterySoc / 100f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(text = snapshot.batterySoc.toString(), color = DesignColors.text, fontSize = 56.sp, fontWeight = FontWeight.ExtraBold)
                        Text(
                            text = "%",
                            color = DesignColors.textMuted,
                            fontSize = 20.sp,
                            modifier = Modifier.padding(start = 2.dp, bottom = 10.dp),
                        )
                    }
                    Text(text = stringResource(status), color = color, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "$sign${abs(snapshot.batteryPowerW).kilowatts().formatNumber(2)} ${stringResource(Res.string.inverter_unit_kw)}",
                    color = color,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
                if (etaText != null) Text(text = etaText, color = DesignColors.textMuted, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun durationText(minutes: Int): String = when {
    minutes > MAX_BACKUP_MINUTES -> stringResource(Res.string.inverter_duration_over_hours, MAX_BACKUP_MINUTES / MINUTES_IN_HOUR)
    minutes >= MINUTES_IN_HOUR -> stringResource(Res.string.inverter_duration_hm, minutes / MINUTES_IN_HOUR, minutes % MINUTES_IN_HOUR)
    else -> stringResource(Res.string.inverter_duration_m, minutes)
}

/**
 * How long the energy left in the battery lasts at the current consumption of the house, down to 0%.
 * Solar production is not counted, so it is the time of an outage without sun. Shows a dash at a negligible load
 * and asks for the battery capacity while it is unknown.
 */
@Composable
private fun BackupCard(snapshot: InverterSnapshot, capacityKwh: Double?, onOpenSettings: () -> Unit) {
    if (capacityKwh == null) {
        // the capacity is not known to the inverter, the user has to enter it
        GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(text = stringResource(Res.string.inverter_battery_backup_title), color = DesignColors.textSecondary, fontSize = 13.sp)
                Text(text = stringResource(Res.string.inverter_battery_backup_setup), color = DesignColors.textMuted, fontSize = 14.sp)
                DesignButton(text = stringResource(Res.string.inverter_open_settings), onClick = onOpenSettings, outlined = true)
            }
        }
        return
    }
    val loadKw = snapshot.loadPowerW / 1000.0
    val minutes = if (snapshot.loadPowerW > MIN_BACKUP_LOAD_W) {
        (capacityKwh * snapshot.batterySoc / 100.0 / loadKw * MINUTES_IN_HOUR).roundToInt()
    } else {
        null
    }
    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text(text = stringResource(Res.string.inverter_battery_backup_title), color = DesignColors.textSecondary, fontSize = 13.sp)
            Text(
                text = minutes?.let { durationText(it) } ?: NO_VALUE,
                color = socColor(snapshot.batterySoc),
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 2.dp),
            )
            Text(
                text = stringResource(
                    Res.string.inverter_battery_backup_caption,
                    "${loadKw.formatNumber(2)} ${stringResource(Res.string.inverter_unit_kw)}",
                ),
                color = DesignColors.textMuted,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun MetricsRow(snapshot: InverterSnapshot) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Metric(
            modifier = Modifier.weight(1f),
            label = stringResource(Res.string.inverter_battery_voltage),
            value = snapshot.batteryVoltage?.formatNumber(1) ?: NO_VALUE,
            unit = stringResource(Res.string.inverter_unit_v),
        )
        Metric(
            modifier = Modifier.weight(1f),
            label = stringResource(Res.string.inverter_battery_current),
            value = snapshot.batteryCurrent?.formatNumber(1) ?: NO_VALUE,
            unit = stringResource(Res.string.inverter_unit_a),
        )
        Metric(
            modifier = Modifier.weight(1f),
            label = stringResource(Res.string.inverter_battery_temperature),
            value = snapshot.batteryTempC?.formatNumber(0) ?: NO_VALUE,
            unit = stringResource(Res.string.inverter_unit_c),
        )
    }
}

@Composable
private fun Metric(label: String, value: String, unit: String, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier, shape = RoundedCornerShape(20.dp)) {
        // the block of the texts is centered in the card, the texts inside it are aligned to the left
        Box(modifier = Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.Start) {
                Text(text = label, color = DesignColors.textSecondary, fontSize = 13.sp, maxLines = 1)
                Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 2.dp)) {
                    Text(text = value, color = DesignColors.text, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(text = unit, color = DesignColors.textMuted, fontSize = 12.sp, modifier = Modifier.padding(start = 3.dp, bottom = 3.dp))
                }
            }
        }
    }
}

/** Charge of today in slots of two hours; slots without a reading are shown as thin dim bars. */
@Composable
private fun ChargeChartCard(socToday: List<Int?>) {
    val slots = socToday.ifEmpty { List(InverterUseCase.SOC_SLOTS) { null } }
    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(Res.string.inverter_battery_chart_title),
                    color = DesignColors.textSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f),
                )
                Text(text = stringResource(Res.string.inverter_today), color = DesignColors.textMuted, fontSize = 12.sp)
            }
            Canvas(modifier = Modifier.fillMaxWidth().height(CHART_HEIGHT.dp)) {
                val slot = size.width / slots.size
                val barWidth = slot * 0.55f
                val radius = CornerRadius(4.dp.toPx())
                slots.forEachIndexed { index, soc ->
                    val barHeight = if (soc == null) MIN_BAR_HEIGHT.dp.toPx() else (size.height * soc / 100f).coerceAtLeast(MIN_BAR_HEIGHT.dp.toPx())
                    drawRoundRect(
                        color = if (soc == null) DesignColors.border else socColor(soc),
                        topLeft = Offset(slot * index + (slot - barWidth) / 2, size.height - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = radius,
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("00:00", "06:00", "12:00", "18:00", "24:00").forEach { label ->
                    Text(text = label, color = DesignColors.textMuted, fontSize = 11.sp)
                }
            }
        }
    }
}
