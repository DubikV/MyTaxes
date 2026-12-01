package com.gmail.vanyadubik.homeassistant.commonui.ui.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

val CardShape = RoundedCornerShape(24.dp)

private val cardBrush = Brush.verticalGradient(listOf(DesignColors.cardTop, DesignColors.cardBottom))

/** Translucent card used by every block of the dark design. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = CardShape,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val base = modifier
        .clip(shape)
        .background(cardBrush)
        .border(BorderStroke(1.dp, DesignColors.border), shape)
    Column(modifier = if (onClick != null) base.clickable(onClick = onClick) else base) { content() }
}
