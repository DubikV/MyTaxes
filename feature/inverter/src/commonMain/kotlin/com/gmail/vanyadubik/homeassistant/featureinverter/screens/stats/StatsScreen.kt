package com.gmail.vanyadubik.homeassistant.featureinverter.screens.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import kotlin.math.ceil
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gmail.vanyadubik.homeassistant.commonui.ui.adaptive.LocalWindowLayout
import com.gmail.vanyadubik.homeassistant.commonui.utils.formatNumber
import com.gmail.vanyadubik.homeassistant.domen.model.EnergyBucket
import com.gmail.vanyadubik.homeassistant.domen.model.EnergyStats
import com.gmail.vanyadubik.homeassistant.domen.model.StatsPeriod
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.GlassCard
import com.gmail.vanyadubik.homeassistant.featureinverter.components.InverterHeader
import com.gmail.vanyadubik.homeassistant.featureinverter.model.StatsUiState
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignColors
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignSegmentedControl
import com.gmail.vanyadubik.homeassistant.resource.Res
import com.gmail.vanyadubik.homeassistant.resource.inverter_chart_reset_zoom
import com.gmail.vanyadubik.homeassistant.resource.inverter_chart_title
import com.gmail.vanyadubik.homeassistant.resource.inverter_consumption
import com.gmail.vanyadubik.homeassistant.resource.inverter_currency
import com.gmail.vanyadubik.homeassistant.resource.inverter_export
import com.gmail.vanyadubik.homeassistant.resource.inverter_generation
import com.gmail.vanyadubik.homeassistant.resource.inverter_import
import com.gmail.vanyadubik.homeassistant.resource.inverter_period_day
import com.gmail.vanyadubik.homeassistant.resource.inverter_period_month
import com.gmail.vanyadubik.homeassistant.resource.inverter_period_week
import com.gmail.vanyadubik.homeassistant.resource.inverter_period_year
import com.gmail.vanyadubik.homeassistant.resource.inverter_savings
import com.gmail.vanyadubik.homeassistant.resource.inverter_stats_note
import com.gmail.vanyadubik.homeassistant.resource.inverter_stats_title
import com.gmail.vanyadubik.homeassistant.resource.inverter_unit_kwh
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val periods = listOf(
    StatsPeriod.Day to Res.string.inverter_period_day,
    StatsPeriod.Week to Res.string.inverter_period_week,
    StatsPeriod.Month to Res.string.inverter_period_month,
    StatsPeriod.Year to Res.string.inverter_period_year,
)

@Composable
fun StatsScreen(state: StatsUiState, onSelectPeriod: (StatsPeriod) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        InverterHeader(
            title = stringResource(Res.string.inverter_stats_title),
            trailing = {
                state.stats?.let { Text(text = it.periodLabel, color = DesignColors.accent, fontWeight = FontWeight.Bold, fontSize = 14.sp) }
            },
        )
        PeriodTabs(selected = state.period, onSelect = onSelectPeriod)
        state.stats?.let { stats ->
            if (LocalWindowLayout.current.isLandscape) {
                // the chart on the left, the totals and the details on the right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        ChartCard(stats)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Totals(stats)
                        DetailsCard(stats)
                    }
                }
            } else {
                ChartCard(stats)
                Totals(stats)
                DetailsCard(stats)
            }
        }
        Text(
            text = stringResource(Res.string.inverter_stats_note),
            color = DesignColors.textMuted,
            fontSize = 12.sp,
            modifier = Modifier.padding(bottom = 8.dp),
        )
    }
}

@Composable
private fun PeriodTabs(selected: StatsPeriod, onSelect: (StatsPeriod) -> Unit) {
    DesignSegmentedControl(
        options = periods.map { (period, label) -> period to stringResource(label) },
        selected = selected,
        onSelect = onSelect,
    )
}

@Composable
private fun Totals(stats: EnergyStats) {
    Row(modifier = Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Total(Modifier.weight(1f).fillMaxHeight(), Res.string.inverter_generation, stats.generationKwh, DesignColors.teal)
        Total(Modifier.weight(1f).fillMaxHeight(), Res.string.inverter_consumption, stats.consumptionKwh, DesignColors.accent)
        Total(Modifier.weight(1f).fillMaxHeight(), Res.string.inverter_import, stats.importKwh, DesignColors.orange)
    }
}

@Composable
private fun Total(modifier: Modifier, label: StringResource, valueKwh: Double, color: Color) {
    GlassCard(modifier = modifier, shape = RoundedCornerShape(20.dp)) {
        // the label on top, the value at the bottom, so the values of cards with a one and a two line label stay level
        Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.Top) {
                Box(modifier = Modifier.padding(top = 5.dp).size(8.dp).background(color, CircleShape))
                Text(text = stringResource(label), color = DesignColors.textSecondary, fontSize = 12.sp, modifier = Modifier.padding(start = 6.dp))
            }
            Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 6.dp)) {
                Text(text = valueKwh.formatNumber(1), color = DesignColors.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = stringResource(Res.string.inverter_unit_kwh),
                    color = DesignColors.textMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChartCard(stats: EnergyStats) {
    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(Res.string.inverter_chart_title),
                color = DesignColors.text,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
            val series = listOf(
                ChartSeries(Res.string.inverter_generation, DesignColors.teal) { it.generationKwh },
                ChartSeries(Res.string.inverter_consumption, DesignColors.accent) { it.consumptionKwh },
                ChartSeries(Res.string.inverter_import, DesignColors.orange) { it.importKwh },
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                series.forEach { Legend(it.label, it.color) }
            }
            val max = stats.buckets.maxOf { bucket -> series.maxOf { it.value(bucket) } }.takeIf { it > 0 } ?: 1.0
            // pinch to zoom along the time axis, drag to move while zoomed
            var zoom by remember(stats.period) { mutableFloatStateOf(1f) }
            var offset by remember(stats.period) { mutableFloatStateOf(0f) }
            val textMeasurer = rememberTextMeasurer()
            val labelStyle = TextStyle(color = DesignColors.textMuted, fontSize = 11.sp)
            Canvas(
                modifier = Modifier.fillMaxWidth().height((CHART_HEIGHT + LABEL_HEIGHT).dp).pointerInput(stats.period) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        do {
                            val event = awaitPointerEvent()
                            // one finger keeps scrolling the screen until the chart is zoomed
                            if (event.changes.count { it.pressed } >= 2 || zoom > 1f) {
                                val zoomChange = event.calculateZoom()
                                val pan = event.calculatePan()
                                if (zoomChange != 1f || pan != Offset.Zero) {
                                    val centroid = event.calculateCentroid()
                                    val newZoom = (zoom * zoomChange).coerceIn(1f, MAX_ZOOM)
                                    val anchor = (centroid.x - offset) / zoom
                                    offset = (centroid.x - anchor * newZoom + pan.x).coerceIn(size.width * (1f - newZoom), 0f)
                                    zoom = newZoom
                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                },
            ) {
                val slot = size.width / stats.buckets.size * zoom
                val pad = 4.dp.toPx()
                val plotBottom = CHART_HEIGHT.dp.toPx()
                val plotHeight = plotBottom - 2 * pad
                val grid = DesignColors.border
                fun xOf(index: Int) = slot * index + slot / 2 + offset
                repeat(GRID_LINES) { line ->
                    val y = pad + plotHeight * line / (GRID_LINES - 1)
                    drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                }
                val dotRadius = if (slot >= 14.dp.toPx()) 3.dp.toPx() else 0f
                clipRect(bottom = plotBottom) {
                    series.forEach { s ->
                        val points = stats.buckets.mapIndexed { index, bucket ->
                            Offset(xOf(index), pad + plotHeight * (1f - (s.value(bucket) / max).toFloat()))
                        }
                        val path = Path()
                        points.forEachIndexed { index, p ->
                            if (index == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                        }
                        drawPath(path, s.color, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                        if (dotRadius > 0f) points.forEach { drawCircle(s.color, radius = dotRadius, center = it) }
                        else if (points.size == 1) drawCircle(s.color, radius = 3.dp.toPx(), center = points.first())
                    }
                }
                // labels that do not fit next to each other are skipped, more of them show up while zooming in
                val widest = textMeasurer.measure("88", labelStyle).size.width
                val step = ceil((widest + 8.dp.toPx()) / slot).toInt().coerceAtLeast(1)
                stats.buckets.forEachIndexed { index, bucket ->
                    val x = xOf(index)
                    if (index % step == 0 && x >= 0f && x <= size.width) {
                        val layout = textMeasurer.measure(bucket.label, labelStyle, maxLines = 1)
                        val left = (x - layout.size.width / 2f).coerceIn(0f, size.width - layout.size.width)
                        drawText(layout, topLeft = Offset(left, plotBottom + 4.dp.toPx()))
                    }
                }
            }
            if (zoom > 1f) {
                Text(
                    text = stringResource(Res.string.inverter_chart_reset_zoom),
                    color = DesignColors.accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable {
                        zoom = 1f
                        offset = 0f
                    },
                )
            }
        }
    }
}

@Composable
private fun DetailsCard(stats: EnergyStats) {
    val unit = stringResource(Res.string.inverter_unit_kwh)
    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            DetailRow(stringResource(Res.string.inverter_export), "${stats.exportKwh.formatNumber(1)} $unit")
            DetailRow(
                stringResource(Res.string.inverter_savings),
                "${stats.savings.formatNumber(0)} ${stringResource(Res.string.inverter_currency)}",
                valueColor = DesignColors.teal,
            )
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, valueColor: Color = DesignColors.text) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text = label, color = DesignColors.textSecondary, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(text = value, color = valueColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

private class ChartSeries(val label: StringResource, val color: Color, val value: (EnergyBucket) -> Double)

@Composable
private fun Legend(label: StringResource, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(8.dp).background(color, CircleShape))
        Text(text = stringResource(label), color = DesignColors.textSecondary, fontSize = 12.sp, modifier = Modifier.padding(start = 6.dp))
    }
}

private const val CHART_HEIGHT = 140
private const val LABEL_HEIGHT = 20
private const val MAX_ZOOM = 8f
private const val GRID_LINES = 4
