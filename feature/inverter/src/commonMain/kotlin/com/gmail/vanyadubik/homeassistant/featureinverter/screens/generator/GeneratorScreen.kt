package com.gmail.vanyadubik.homeassistant.featureinverter.screens.generator

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.GlassCard
import com.gmail.vanyadubik.homeassistant.featureinverter.components.InverterHeader
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignColors
import com.gmail.vanyadubik.homeassistant.resource.Res
import com.gmail.vanyadubik.homeassistant.resource.inverter_generator
import com.gmail.vanyadubik.homeassistant.resource.inverter_generator_frequency
import com.gmail.vanyadubik.homeassistant.resource.inverter_generator_hint
import com.gmail.vanyadubik.homeassistant.resource.inverter_generator_power
import com.gmail.vanyadubik.homeassistant.resource.inverter_generator_status
import com.gmail.vanyadubik.homeassistant.resource.inverter_generator_subtitle
import com.gmail.vanyadubik.homeassistant.resource.inverter_generator_voltage
import org.jetbrains.compose.resources.stringResource

private const val NO_VALUE = "—"

/** The generator port values are not read from the inverter yet, the screen only reserves their place. */
@Composable
fun GeneratorScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        InverterHeader(
            title = stringResource(Res.string.inverter_generator),
            subtitle = stringResource(Res.string.inverter_generator_subtitle),
            onBack = onBack,
        )
        GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier.size(52.dp).background(DesignColors.orange.copy(alpha = 0.12f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = DesignColors.orange, modifier = Modifier.size(28.dp))
                }
                Column {
                    Text(
                        text = stringResource(Res.string.inverter_generator_status),
                        color = DesignColors.text,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(text = stringResource(Res.string.inverter_generator_hint), color = DesignColors.textMuted, fontSize = 13.sp)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Placeholder(Modifier.weight(1f), stringResource(Res.string.inverter_generator_power))
            Placeholder(Modifier.weight(1f), stringResource(Res.string.inverter_generator_voltage))
            Placeholder(Modifier.weight(1f), stringResource(Res.string.inverter_generator_frequency))
        }
    }
}

@Composable
private fun Placeholder(modifier: Modifier, label: String) {
    GlassCard(modifier = modifier, shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            Text(text = label, color = DesignColors.textSecondary, fontSize = 12.sp, maxLines = 1)
            Text(text = NO_VALUE, color = DesignColors.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
    }
}
