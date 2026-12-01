package com.gmail.vanyadubik.homeassistant.featureinverter.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Battery5Bar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gmail.vanyadubik.homeassistant.domen.model.InverterSnapshot
import com.gmail.vanyadubik.homeassistant.featureinverter.model.InverterStatus
import com.gmail.vanyadubik.homeassistant.featureinverter.model.InverterUiState
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignButton
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignColors
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignErrorCard
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.GlassCard
import com.gmail.vanyadubik.homeassistant.resource.Res
import com.gmail.vanyadubik.homeassistant.resource.back
import com.gmail.vanyadubik.homeassistant.resource.inverter_brand
import com.gmail.vanyadubik.homeassistant.resource.inverter_connecting
import com.gmail.vanyadubik.homeassistant.resource.inverter_nav_battery
import com.gmail.vanyadubik.homeassistant.resource.inverter_nav_overview
import com.gmail.vanyadubik.homeassistant.resource.inverter_nav_settings
import com.gmail.vanyadubik.homeassistant.resource.inverter_nav_stats
import com.gmail.vanyadubik.homeassistant.resource.inverter_not_configured
import com.gmail.vanyadubik.homeassistant.resource.inverter_not_configured_hint
import com.gmail.vanyadubik.homeassistant.resource.inverter_open_settings
import com.gmail.vanyadubik.homeassistant.resource.inverter_unreachable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun InverterHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    Column(modifier = modifier.fillMaxWidth().padding(top = 24.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.back), tint = DesignColors.accent)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "HOME ASSISTANT / ${title.uppercase()}",
                    color = DesignColors.accent,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.sp,
                )
                if (subtitle != null) {
                    Text(text = subtitle, color = DesignColors.textMuted, fontSize = 14.sp, modifier = Modifier.padding(top = 2.dp))
                }
            }
            trailing()
        }
    }
}

/** Shows [content] once a reading is available, otherwise the matching connection state. */
@Composable
fun InverterStateGate(
    state: InverterUiState,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    content: @Composable (InverterSnapshot) -> Unit,
) {
    val snapshot = state.snapshot
    when {
        snapshot != null -> content(snapshot)
        state.status == InverterStatus.NotConfigured -> GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(Res.string.inverter_not_configured),
                    color = DesignColors.text,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(Res.string.inverter_not_configured_hint),
                    color = DesignColors.textMuted,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                )
                DesignButton(text = stringResource(Res.string.inverter_open_settings), onClick = onOpenSettings)
            }
        }
        state.status == InverterStatus.Error -> DesignErrorCard(
            title = stringResource(Res.string.inverter_unreachable),
            message = state.errorMessage,
            onRetry = onRetry,
        )
        else -> Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = DesignColors.accent)
            Text(
                text = stringResource(Res.string.inverter_connecting),
                color = DesignColors.textMuted,
                fontSize = 14.sp,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
    }
}

/** A power in watts as kW with two decimals: 680 -> 0.68 */
fun Int.kilowatts(): Double = this / 1000.0
