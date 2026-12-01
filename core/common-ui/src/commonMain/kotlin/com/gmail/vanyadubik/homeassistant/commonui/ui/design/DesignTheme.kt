package com.gmail.vanyadubik.homeassistant.commonui.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** Palette of the inverter screens, they are always dark regardless of the app theme. */
object DesignColors {
    val background = Color(0xFF050C14)
    val text = Color(0xFFF1F6FA)
    val textSecondary = Color(0xFFB7C6D3)
    val textMuted = Color(0xFF8FA3B5)
    val accent = Color(0xFF38BDF8)
    val teal = Color(0xFF2DD4BF)
    val yellow = Color(0xFFFACC15)
    val orange = Color(0xFFFB923C)
    val danger = Color(0xFFF87171)
    val border = Color(0x297DB4D7)
    val tile = Color(0xB3142838)
    val cardTop = Color(0xC7223444)
    val cardBottom = Color(0xC7121E2A)
    val switchTrackOff = Color(0xFF2A3B4C)
}

@Composable
fun DesignTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = DesignColors.accent,
            onPrimary = Color(0xFF04121C),
            background = DesignColors.background,
            onBackground = DesignColors.text,
            surface = DesignColors.background,
            onSurface = DesignColors.text,
            onSurfaceVariant = DesignColors.textMuted,
            outline = DesignColors.textMuted,
            error = DesignColors.danger,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DesignColors.background)
                .drawBehind {
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(Color(0x610E7490), Color.Transparent),
                            center = Offset(size.width, size.height * 0.45f),
                            radius = size.width * 1.1f,
                        ),
                    )
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(Color(0x590C4A6E), Color.Transparent),
                            center = Offset(0f, size.height * 0.6f),
                            radius = size.width * 1.1f,
                        ),
                    )
                },
        ) {
            content()
        }
    }
}
