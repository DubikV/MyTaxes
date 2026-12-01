package com.gmail.vanyadubik.homeassistant.featurecameras.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.gmail.vanyadubik.homeassistant.resource.Res
import com.gmail.vanyadubik.homeassistant.resource.cameras_fullscreen
import com.gmail.vanyadubik.homeassistant.resource.cameras_fullscreen_exit
import org.jetbrains.compose.resources.stringResource

/** A round button over a video. */
@Composable
fun OverlayIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.5f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(imageVector = icon, contentDescription = contentDescription, tint = Color.White, modifier = Modifier.size(24.dp))
    }
}

/** A button over a video that fills the screen with it, or gives the screen back when [isFullscreen]. */
@Composable
fun FullscreenToggle(isFullscreen: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OverlayIconButton(
        icon = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
        contentDescription = stringResource(if (isFullscreen) Res.string.cameras_fullscreen_exit else Res.string.cameras_fullscreen),
        onClick = onClick,
        modifier = modifier,
    )
}
