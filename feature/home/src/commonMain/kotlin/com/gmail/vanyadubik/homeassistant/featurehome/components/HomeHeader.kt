package com.gmail.vanyadubik.homeassistant.featurehome.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignColors

/** The title of a screen; [trailing] puts the buttons of the screen at the end of it. */
@Composable
fun HomeHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: @Composable () -> Unit = {},
) {
    Row(modifier = modifier.fillMaxWidth().padding(top = 24.dp), verticalAlignment = Alignment.CenterVertically) {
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
