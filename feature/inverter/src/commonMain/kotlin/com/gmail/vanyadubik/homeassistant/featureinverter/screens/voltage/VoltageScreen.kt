package com.gmail.vanyadubik.homeassistant.featureinverter.screens.voltage

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignColors
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.GlassCard
import com.gmail.vanyadubik.homeassistant.commonui.utils.formatNumber
import com.gmail.vanyadubik.homeassistant.domen.model.GridVoltageSample
import com.gmail.vanyadubik.homeassistant.featureinverter.components.InverterHeader
import com.gmail.vanyadubik.homeassistant.featureinverter.model.InverterUiState
import com.gmail.vanyadubik.homeassistant.resource.Res
import com.gmail.vanyadubik.homeassistant.resource.inverter_unit_v
import com.gmail.vanyadubik.homeassistant.resource.inverter_voltage_above
import com.gmail.vanyadubik.homeassistant.resource.inverter_voltage_below
import com.gmail.vanyadubik.homeassistant.resource.inverter_voltage_collecting
import com.gmail.vanyadubik.homeassistant.resource.inverter_voltage_highest
import com.gmail.vanyadubik.homeassistant.resource.inverter_voltage_lowest
import com.gmail.vanyadubik.homeassistant.resource.inverter_voltage_margin
import com.gmail.vanyadubik.homeassistant.resource.inverter_voltage_margin_max
import com.gmail.vanyadubik.homeassistant.resource.inverter_voltage_minutes_ago
import com.gmail.vanyadubik.homeassistant.resource.inverter_voltage_now
import com.gmail.vanyadubik.homeassistant.resource.inverter_voltage_threshold
import com.gmail.vanyadubik.homeassistant.resource.inverter_voltage_threshold_max
import com.gmail.vanyadubik.homeassistant.resource.inverter_voltage_title
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

private const val VOLTAGE_CHART_HEIGHT = 96
private const val MIN_VOLTAGE_SPAN = 10.0
private const val VOLTAGE_WINDOW_MS = 30 * 60_000L

private val phaseColors = listOf(DesignColors.accent, DesignColors.teal, DesignColors.yellow)

/** The grid voltage of each phase over the last half hour with the limits at which the inverter disconnects from the grid. */
@Composable
fun VoltageScreen(state: InverterUiState, onBack: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        InverterHeader(title = stringResource(Res.string.inverter_voltage_title), onBack = onBack)
        GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                VoltageHistory(
                    history = state.voltageHistory,
                    // the inverter reports its limits, what the user entered is the fallback
                    minVoltage = state.snapshot?.minGridVoltage ?: state.minGridVoltage,
                    maxVoltage = state.snapshot?.maxGridVoltage,
                )
            }
        }
        Box(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun VoltageHistory(history: List<GridVoltageSample>, minVoltage: Double?, maxVoltage: Double?) {
    val unit = stringResource(Res.string.inverter_unit_v)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (history.size < 2) {
            Text(text = stringResource(Res.string.inverter_voltage_collecting), color = DesignColors.textMuted, fontSize = 13.sp)
            return@Column
        }
        if (minVoltage != null || maxVoltage != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                if (minVoltage != null) VoltageLegend(stringResource(Res.string.inverter_voltage_threshold), DesignColors.danger)
                if (maxVoltage != null) VoltageLegend(stringResource(Res.string.inverter_voltage_threshold_max), DesignColors.orange)
            }
        }
        // each phase has its own chart and its own scale, so that the small changes of one phase are not flattened by the others
        repeat(history.last().voltages.size) { phase ->
            val color = phaseColors[phase % phaseColors.size]
            Row(verticalAlignment = Alignment.CenterVertically) {
                VoltageLegend("L${phase + 1}", color)
                Text(
                    text = "${history.last().voltages[phase].formatNumber(1)} $unit",
                    color = DesignColors.text,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f),
                )
            }
            VoltageChart(history = history, phase = phase, color = color, minVoltage = minVoltage, maxVoltage = maxVoltage)
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(text = stringResource(Res.string.inverter_voltage_minutes_ago), color = DesignColors.textMuted, fontSize = 11.sp, modifier = Modifier.weight(1f))
            Text(text = stringResource(Res.string.inverter_voltage_now), color = DesignColors.textMuted, fontSize = 11.sp)
        }
        val lowest = history.minOf { sample -> sample.voltages.minOrNull() ?: Double.MAX_VALUE }
        VoltageFact(stringResource(Res.string.inverter_voltage_lowest), "${lowest.formatNumber(1)} $unit", DesignColors.text)
        if (minVoltage != null) {
            val margin = lowest - minVoltage
            VoltageFact(
                label = stringResource(if (margin >= 0) Res.string.inverter_voltage_margin else Res.string.inverter_voltage_below),
                value = "${abs(margin).formatNumber(1)} $unit",
                color = if (margin >= 0) DesignColors.teal else DesignColors.danger,
            )
        }
        if (maxVoltage != null) {
            val highest = history.maxOf { sample -> sample.voltages.maxOrNull() ?: 0.0 }
            VoltageFact(stringResource(Res.string.inverter_voltage_highest), "${highest.formatNumber(1)} $unit", DesignColors.text)
            val margin = maxVoltage - highest
            VoltageFact(
                label = stringResource(if (margin >= 0) Res.string.inverter_voltage_margin_max else Res.string.inverter_voltage_above),
                value = "${abs(margin).formatNumber(1)} $unit",
                color = if (margin >= 0) DesignColors.teal else DesignColors.danger,
            )
        }
    }
}

@Composable
private fun VoltageLegend(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(8.dp).background(color, CircleShape))
        Text(text = label, color = DesignColors.textSecondary, fontSize = 12.sp, modifier = Modifier.padding(start = 6.dp))
    }
}

@Composable
private fun VoltageFact(label: String, value: String, color: Color) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text = label, color = DesignColors.textSecondary, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Text(text = value, color = color, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun VoltageChart(history: List<GridVoltageSample>, phase: Int, color: Color, minVoltage: Double?, maxVoltage: Double?) {
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = TextStyle(color = DesignColors.textMuted, fontSize = 10.sp)
    Canvas(modifier = Modifier.fillMaxWidth().height(VOLTAGE_CHART_HEIGHT.dp)) {
        val readings = history.mapNotNull { it.voltages.getOrNull(phase) }
        val values = readings + listOfNotNull(minVoltage, maxVoltage)
        val span = (values.max() - values.min()).coerceAtLeast(MIN_VOLTAGE_SPAN)
        // a margin, so that a line does not run along the edge
        val low = values.min() - span * 0.1
        val high = values.max() + span * 0.1
        val left = 30.dp.toPx()
        val top = 6.dp.toPx()
        val plotWidth = size.width - left
        val plotHeight = size.height - 2 * top
        fun yOf(voltage: Double) = top + plotHeight * (1f - ((voltage - low) / (high - low)).toFloat())

        listOf(high, (high + low) / 2, low).forEach { voltage ->
            val y = yOf(voltage)
            drawLine(DesignColors.border, Offset(left, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
            val layout = textMeasurer.measure(voltage.toInt().toString(), labelStyle)
            drawText(layout, topLeft = Offset(0f, (y - layout.size.height / 2f).coerceIn(0f, size.height - layout.size.height)))
        }

        val end = history.last().timeMs
        val start = end - VOLTAGE_WINDOW_MS
        fun xOf(timeMs: Long) = left + plotWidth * ((timeMs - start).toFloat() / VOLTAGE_WINDOW_MS)

        listOfNotNull(minVoltage?.let { it to DesignColors.danger }, maxVoltage?.let { it to DesignColors.orange }).forEach { (limit, limitColor) ->
            val y = yOf(limit)
            drawLine(
                limitColor,
                Offset(left, y),
                Offset(size.width, y),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 6.dp.toPx())),
            )
        }
        val path = Path()
        var started = false
        history.forEach { sample ->
            val voltage = sample.voltages.getOrNull(phase) ?: return@forEach
            val point = Offset(xOf(sample.timeMs), yOf(voltage))
            if (started) path.lineTo(point.x, point.y) else path.moveTo(point.x, point.y)
            started = true
        }
        drawPath(path, color, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
