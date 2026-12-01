package com.gmail.vanyadubik.homeassistant.featureinverter.screens.overview

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Battery0Bar
import androidx.compose.material.icons.filled.Battery1Bar
import androidx.compose.material.icons.filled.Battery2Bar
import androidx.compose.material.icons.filled.Battery3Bar
import androidx.compose.material.icons.filled.Battery4Bar
import androidx.compose.material.icons.filled.Battery5Bar
import androidx.compose.material.icons.filled.Battery6Bar
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import com.gmail.vanyadubik.homeassistant.domen.model.GridVoltageSample
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignButton
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignColors
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.GlassCard
import com.gmail.vanyadubik.homeassistant.commonui.utils.formatNumber
import com.gmail.vanyadubik.homeassistant.domen.model.InverterSnapshot
import com.gmail.vanyadubik.homeassistant.domen.model.InverterSource
import com.gmail.vanyadubik.homeassistant.featureinverter.components.InverterStateGate
import com.gmail.vanyadubik.homeassistant.featureinverter.components.kilowatts
import com.gmail.vanyadubik.homeassistant.featureinverter.model.InverterStatus
import com.gmail.vanyadubik.homeassistant.featureinverter.model.InverterUiState
import com.gmail.vanyadubik.homeassistant.featureinverter.rememberLocalNetworkAccess
import com.gmail.vanyadubik.homeassistant.resource.Res
import com.gmail.vanyadubik.homeassistant.resource.ic_chevron_right
import com.gmail.vanyadubik.homeassistant.resource.ic_generator
import com.gmail.vanyadubik.homeassistant.resource.ic_globe
import com.gmail.vanyadubik.homeassistant.resource.ic_grid
import com.gmail.vanyadubik.homeassistant.resource.ic_grid_status
import com.gmail.vanyadubik.homeassistant.resource.ic_house
import com.gmail.vanyadubik.homeassistant.resource.ic_refresh
import com.gmail.vanyadubik.homeassistant.resource.ic_sun
import com.gmail.vanyadubik.homeassistant.resource.ic_wave
import com.gmail.vanyadubik.homeassistant.resource.inverter_charging_short
import com.gmail.vanyadubik.homeassistant.resource.inverter_cloud_badge
import com.gmail.vanyadubik.homeassistant.resource.inverter_discharging_short
import com.gmail.vanyadubik.homeassistant.resource.inverter_from_grid
import com.gmail.vanyadubik.homeassistant.resource.inverter_generator
import com.gmail.vanyadubik.homeassistant.resource.inverter_generator_subtitle
import com.gmail.vanyadubik.homeassistant.resource.inverter_grid_absent
import com.gmail.vanyadubik.homeassistant.resource.inverter_grid_present
import com.gmail.vanyadubik.homeassistant.resource.inverter_house
import com.gmail.vanyadubik.homeassistant.resource.inverter_local
import com.gmail.vanyadubik.homeassistant.resource.inverter_local_network_allow
import com.gmail.vanyadubik.homeassistant.resource.inverter_local_network_needed
import com.gmail.vanyadubik.homeassistant.resource.inverter_refresh
import com.gmail.vanyadubik.homeassistant.resource.inverter_solar
import com.gmail.vanyadubik.homeassistant.resource.inverter_source_cloud
import com.gmail.vanyadubik.homeassistant.resource.inverter_to_grid
import com.gmail.vanyadubik.homeassistant.resource.inverter_unit_kw
import com.gmail.vanyadubik.homeassistant.resource.inverter_unit_v
import com.gmail.vanyadubik.homeassistant.resource.inverter_voltage_below
import com.gmail.vanyadubik.homeassistant.resource.inverter_voltage_collecting
import com.gmail.vanyadubik.homeassistant.resource.inverter_voltage_hint
import com.gmail.vanyadubik.homeassistant.resource.inverter_voltage_lowest
import com.gmail.vanyadubik.homeassistant.resource.inverter_voltage_margin
import com.gmail.vanyadubik.homeassistant.resource.inverter_voltage_minutes_ago
import com.gmail.vanyadubik.homeassistant.resource.inverter_voltage_now
import com.gmail.vanyadubik.homeassistant.resource.inverter_voltage_above
import com.gmail.vanyadubik.homeassistant.resource.inverter_voltage_highest
import com.gmail.vanyadubik.homeassistant.resource.inverter_voltage_margin_max
import com.gmail.vanyadubik.homeassistant.resource.inverter_voltage_threshold
import com.gmail.vanyadubik.homeassistant.resource.inverter_voltage_threshold_max
import com.gmail.vanyadubik.homeassistant.resource.inverter_voltage_title
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.abs

private const val ACTIVE_POWER_W = 20
private const val FLOW_DOTS = 1
private const val FLOW_DURATION_MS = 2400
private const val DIAGRAM_WIDTH = 354f
private const val DIAGRAM_HEIGHT = 272f
private const val LOADER_DURATION_MS = 1400
private const val LOADER_SEGMENT = 0.28f

/** The live inverter cards (energy flow, grid, generator); the host puts them on its own overview screen. */
@Composable
fun InverterOverview(
    onOpenGenerator: () -> Unit,
    onOpenVoltage: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: InverterViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val localNetwork = rememberLocalNetworkAccess(
        enabled = state.source == InverterSource.Local,
        onGranted = viewModel::refresh,
    )
    InverterOverviewContent(
        state = state,
        showLocalNetworkHint = state.source == InverterSource.Local && !localNetwork.isGranted,
        onAllowLocalNetwork = localNetwork.request,
        onRefresh = viewModel::refresh,
        onOpenGenerator = onOpenGenerator,
        onOpenVoltage = onOpenVoltage,
        onOpenSettings = onOpenSettings,
    )
}

@Composable
private fun InverterOverviewContent(
    state: InverterUiState,
    showLocalNetworkHint: Boolean,
    onAllowLocalNetwork: () -> Unit,
    onRefresh: () -> Unit,
    onOpenGenerator: () -> Unit,
    onOpenVoltage: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        InverterStateGate(state = state, onRetry = onRefresh, onOpenSettings = onOpenSettings) { snapshot ->
            GridStatusCard(
                snapshot = snapshot,
                isRefreshing = state.status == InverterStatus.Connecting,
                onRefresh = onRefresh,
            )
            EnergyFlowDiagram(snapshot = snapshot, isRefreshing = state.status == InverterStatus.Connecting)
            // the card is hidden when no generator is connected or the source does not report it
            snapshot.generatorPowerW?.let { GeneratorCard(powerW = it, onClick = onOpenGenerator) }
            if (snapshot.gridVoltages.isNotEmpty()) {
                GridVoltageCard(snapshot = snapshot, onClick = onOpenVoltage)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(Res.drawable.ic_globe), contentDescription = null, tint = DesignColors.accent, modifier = Modifier.size(18.dp))
            Text(
                text = stringResource(if (state.source == InverterSource.Cloud) Res.string.inverter_cloud_badge else Res.string.inverter_local),
                color = DesignColors.accent,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        if (showLocalNetworkHint) LocalNetworkHintCard(onAllow = onAllowLocalNetwork)
    }
}

@Composable
private fun LocalNetworkHintCard(onAllow: () -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = stringResource(Res.string.inverter_local_network_needed), color = DesignColors.textSecondary, fontSize = 14.sp)
            DesignButton(text = stringResource(Res.string.inverter_local_network_allow), onClick = onAllow)
        }
    }
}

@Composable
private fun GridStatusCard(snapshot: InverterSnapshot, isRefreshing: Boolean, onRefresh: () -> Unit) {
    val present = snapshot.isGridPresent
    val color = when (present) {
        true -> DesignColors.teal
        false -> DesignColors.danger
        null -> DesignColors.accent
    }
    GlassCard(modifier = Modifier.fillMaxWidth().height(64.dp), shape = RoundedCornerShape(24.dp)) {
        Row(
            modifier = Modifier.fillMaxSize().padding(start = 18.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .background(color.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(Res.drawable.ic_grid_status), contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
            }
            Text(
                text = stringResource(
                    when (present) {
                        true -> Res.string.inverter_grid_present
                        false -> Res.string.inverter_grid_absent
                        null -> Res.string.inverter_source_cloud
                    },
                ),
                color = color,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1f),
            )
            if (isRefreshing) {
                // same size as the button so that the card does not jump
                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = DesignColors.accent)
                }
            } else {
                IconButton(onClick = onRefresh) {
                    Icon(
                        painterResource(Res.drawable.ic_refresh),
                        contentDescription = stringResource(Res.string.inverter_refresh),
                        tint = DesignColors.textMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

private fun getBatteryIconAndColor(soc: Int, charging: Boolean): Pair<ImageVector, Color> {
    val icon = when {
        charging -> Icons.Default.BatteryChargingFull
        soc >= 95 -> Icons.Default.BatteryFull
        soc >= 80 -> Icons.Default.Battery6Bar
        soc >= 65 -> Icons.Default.Battery5Bar
        soc >= 50 -> Icons.Default.Battery4Bar
        soc >= 35 -> Icons.Default.Battery3Bar
        soc >= 20 -> Icons.Default.Battery2Bar
        soc >= 10 -> Icons.Default.Battery1Bar
        else -> Icons.Default.Battery0Bar
    }

    val color = when {
        charging -> DesignColors.teal
        soc <= 15 -> DesignColors.danger
        soc <= 30 -> DesignColors.orange
        else -> DesignColors.teal
    }

    return icon to color
}

@Composable
private fun EnergyFlowDiagram(snapshot: InverterSnapshot, isRefreshing: Boolean) {
    val pv = snapshot.pvPowerW
    val grid = snapshot.gridPowerW
    val battery = snapshot.batteryPowerW
    val load = snapshot.loadPowerW

    // 0..1 position of the moving energy dots along the connectors
    val flow = rememberInfiniteTransition().animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = FLOW_DURATION_MS, easing = LinearEasing), RepeatMode.Restart),
    )

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val scale = maxWidth.value / DIAGRAM_WIDTH
        fun scaled(value: Float): Dp = (value * scale).dp
        Box(modifier = Modifier.fillMaxWidth().height(scaled(DIAGRAM_HEIGHT))) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val k = size.width / DIAGRAM_WIDTH
                val progress = flow.value
                // Every connector is drawn from its tile to the inverter; `reverse` flips the direction of the dots.
                // sun -> inverter
                drawLink(k, listOf(110f to 92f, 110f to 114f, 132f to 136f, 137f to 136f), DesignColors.yellow, pv > ACTIVE_POWER_W, progress)
                // grid -> inverter while importing, inverter -> grid while exporting
                drawLink(k, listOf(243f to 92f, 243f to 114f, 221f to 136f, 217f to 136f), DesignColors.accent, abs(grid) > ACTIVE_POWER_W, progress, reverse = grid < 0)
                // battery -> inverter while discharging, inverter -> battery while charging
                drawLink(k, listOf(110f to 180f, 110f to 158f, 132f to 136f, 137f to 136f), DesignColors.teal, abs(battery) > ACTIVE_POWER_W, progress, reverse = battery > 0)
                // inverter -> home
                drawLink(k, listOf(243f to 180f, 243f to 158f, 221f to 136f, 217f to 136f), DesignColors.accent, load > ACTIVE_POWER_W, progress, reverse = true)
            }

            FlowTile(
                modifier = Modifier.offset(0.dp, 0.dp).width(scaled(162f)).height(scaled(92f)),
                icon = Res.drawable.ic_sun,
                iconTint = DesignColors.yellow,
                label = stringResource(Res.string.inverter_solar),
                value = pv.kilowatts().formatNumber(2),
                caption = stringResource(Res.string.inverter_unit_kw),
            )
            FlowTile(
                modifier = Modifier.offset(scaled(192f), 0.dp).width(scaled(162f)).height(scaled(92f)),
                icon = Res.drawable.ic_grid,
                iconTint = DesignColors.accent,
                label = stringResource(if (grid >= 0) Res.string.inverter_from_grid else Res.string.inverter_to_grid),
                value = abs(grid).kilowatts().formatNumber(2),
                caption = stringResource(Res.string.inverter_unit_kw),
            )
            Box(
                modifier = Modifier
                    .offset(scaled(137f), scaled(96f))
                    .size(scaled(80f))
                    .background(
                        Brush.verticalGradient(listOf(Color(0xF2283C4E), Color(0xF2142230))),
                        RoundedCornerShape(22.dp),
                    )
                    .perimeterLoader(active = isRefreshing, color = DesignColors.accent, cornerRadius = 22.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "Deye", color = DesignColors.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Box(modifier = Modifier.width(30.dp).height(3.dp).background(DesignColors.accent, RoundedCornerShape(2.dp)))
                }
            }
            val charging = battery >= 0
            val (batteryIcon, batteryColor) = getBatteryIconAndColor(snapshot.batterySoc, charging)

            FlowTile(
                modifier = Modifier.offset(0.dp, scaled(180f)).width(scaled(162f)).height(scaled(92f)),
                icon = null,
                iconVector = batteryIcon,
                iconTint = batteryColor,
                label = stringResource(if (charging) Res.string.inverter_charging_short else Res.string.inverter_discharging_short),
                value = abs(battery).kilowatts().formatNumber(2),
                caption = listOfNotNull(
                    "${snapshot.batterySoc}%",
                    snapshot.batteryVoltage?.let { "${it.formatNumber(1)} ${stringResource(Res.string.inverter_unit_v)}" },
                ).joinToString(" · "),
                captionColor = batteryColor,
            )
            FlowTile(
                modifier = Modifier.offset(scaled(192f), scaled(180f)).width(scaled(162f)).height(scaled(92f)),
                icon = Res.drawable.ic_house,
                iconTint = DesignColors.accent,
                label = stringResource(Res.string.inverter_house),
                value = load.kilowatts().formatNumber(2),
                caption = stringResource(Res.string.inverter_unit_kw),
            )
        }
    }
}

/** While [active], a bright segment runs along the outline of the element, over a faint track. */
@Composable
private fun Modifier.perimeterLoader(active: Boolean, color: Color, cornerRadius: Dp): Modifier {
    if (!active) return this
    val progress = rememberInfiniteTransition().animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = LOADER_DURATION_MS, easing = LinearEasing), RepeatMode.Restart),
    )
    return drawWithContent {
        drawContent()
        val strokeWidth = 3.dp.toPx()
        val inset = strokeWidth / 2
        val outline = Path().apply {
            addRoundRect(RoundRect(inset, inset, size.width - inset, size.height - inset, CornerRadius(cornerRadius.toPx())))
        }
        val measure = PathMeasure()
        measure.setPath(outline, false)
        val length = measure.length
        val start = progress.value * length
        val end = start + length * LOADER_SEGMENT
        val segment = Path()
        measure.getSegment(start, minOf(end, length), segment, true)
        // the segment runs over the start of the outline
        if (end > length) measure.getSegment(0f, end - length, segment, true)
        drawPath(outline, color.copy(alpha = 0.18f), style = Stroke(strokeWidth))
        drawPath(segment, color, style = Stroke(strokeWidth, cap = StrokeCap.Round))
    }
}

/**
 * Draws a connector through [points] (diagram coordinates) with a rounded corner. While energy flows it is bright and
 * glowing dots travel along it from the first point to the last one, or the other way round with [reverse].
 */
private fun DrawScope.drawLink(
    k: Float,
    points: List<Pair<Float, Float>>,
    color: Color,
    active: Boolean,
    progress: Float,
    reverse: Boolean = false,
) {
    val path = Path().apply {
        moveTo(points[0].first * k, points[0].second * k)
        lineTo(points[1].first * k, points[1].second * k)
        quadraticTo(points[1].first * k, points[2].second * k, points[2].first * k, points[2].second * k)
        lineTo(points[3].first * k, points[3].second * k)
    }
    val width = 2.dp.toPx()
    if (active) {
        drawPath(path, color.copy(alpha = 0.25f), style = Stroke(width * 4, cap = StrokeCap.Round))
        drawPath(path, color, style = Stroke(width, cap = StrokeCap.Round))
        val measure = PathMeasure()
        measure.setPath(path, false)
        val length = measure.length
        repeat(FLOW_DOTS) { index ->
            val t = (progress + index.toFloat() / FLOW_DOTS) % 1f
            val position = measure.getPosition((if (reverse) 1f - t else t) * length)
            // the dots fade in and out at the ends of the connector
            val alpha = (minOf(t, 1f - t) * 4f).coerceAtMost(1f)
            drawCircle(color.copy(alpha = 0.35f * alpha), radius = 7.dp.toPx(), center = position)
            drawCircle(Color.White.copy(alpha = alpha), radius = 3.dp.toPx(), center = position)
        }
    } else {
        drawPath(path, color.copy(alpha = 0.25f), style = Stroke(width, cap = StrokeCap.Round))
    }
}

@Composable
private fun FlowTile(
    modifier: Modifier,
    icon: DrawableResource? = null,
    iconVector: ImageVector? = null,
    iconTint: Color,
    label: String,
    value: String,
    caption: String,
    captionColor: Color = DesignColors.textMuted,
) {
    GlassCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (icon != null) {
                Icon(painterResource(icon), contentDescription = null, tint = iconTint, modifier = Modifier.size(32.dp))
            } else if (iconVector != null) {
                Icon(iconVector, contentDescription = null, tint = iconTint, modifier = Modifier.size(32.dp))
            } else {
                Box(modifier = Modifier.size(width = 34.dp, height = 18.dp).background(iconTint, RoundedCornerShape(6.dp)))
            }
            Column {
                Text(text = label, color = DesignColors.textSecondary, fontSize = 13.sp, maxLines = 1)
                Text(text = value, color = DesignColors.text, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(
                    text = caption,
                    color = captionColor,
                    fontSize = 11.sp,
                    fontWeight = if (captionColor == DesignColors.textMuted) FontWeight.Normal else FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun GeneratorCard(powerW: Int, onClick: () -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth().height(60.dp), shape = RoundedCornerShape(22.dp), onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier.size(36.dp).background(DesignColors.orange.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(Res.drawable.ic_generator), contentDescription = null, tint = DesignColors.orange, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.inverter_generator),
                    color = DesignColors.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(text = stringResource(Res.string.inverter_generator_subtitle), color = DesignColors.textMuted, fontSize = 12.sp, maxLines = 1)
            }
            Text(
                text = "${powerW.kilowatts().formatNumber(2)} ${stringResource(Res.string.inverter_unit_kw)}",
                color = DesignColors.text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
            Icon(painterResource(Res.drawable.ic_chevron_right), contentDescription = null, tint = DesignColors.textMuted, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun GridVoltageCard(snapshot: InverterSnapshot, onClick: () -> Unit) {
    // a tap opens the screen with the chart of the last half hour
    GlassCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(28.dp)) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(painterResource(Res.drawable.ic_wave), contentDescription = null, tint = DesignColors.text, modifier = Modifier.size(22.dp))
                Text(
                    text = stringResource(Res.string.inverter_voltage_title),
                    color = DesignColors.text,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Text(text = stringResource(Res.string.inverter_voltage_hint), color = DesignColors.textMuted, fontSize = 12.sp)
                Icon(painterResource(Res.drawable.ic_chevron_right), contentDescription = null, tint = DesignColors.textMuted, modifier = Modifier.size(16.dp))
            }
            Row(modifier = Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                snapshot.gridVoltages.forEachIndexed { index, voltage ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .background(DesignColors.tile, RoundedCornerShape(18.dp))
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(text = "L${index + 1}", color = DesignColors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(text = voltage.formatNumber(1), color = DesignColors.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text(text = stringResource(Res.string.inverter_unit_v), color = DesignColors.textMuted, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

