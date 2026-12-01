package com.gmail.vanyadubik.homeassistant.commonui.ui.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource

/** The width the rail takes, for the layout next to it. */
val NavigationRailWidth: Dp = 76.dp

/**
 * The tabs of the app in a column at the side, for a window that is wider than it is high (landscape),
 * where a bar at the bottom would take the little height there is. It looks like [DesignBottomBar].
 */
@Composable
fun DesignNavigationRail(
    tabs: List<BottomBarTab>,
    selected: BottomBarTab?,
    onSelect: (BottomBarTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier = modifier
            .width(NavigationRailWidth)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xEB1E2E3C), Color(0xEB101A26))))
            .border(BorderStroke(1.dp, DesignColors.border), shape)
            .padding(6.dp)
            // the tabs may be more than the height holds
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        tabs.forEach { tab ->
            val isSelected = tab == selected
            val color = if (isSelected) DesignColors.accent else DesignColors.textSecondary
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(if (isSelected) DesignColors.accent.copy(alpha = 0.16f) else Color.Transparent)
                    .clickable { onSelect(tab) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(tab.icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                Text(
                    text = stringResource(tab.label),
                    color = color,
                    fontSize = 10.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}
