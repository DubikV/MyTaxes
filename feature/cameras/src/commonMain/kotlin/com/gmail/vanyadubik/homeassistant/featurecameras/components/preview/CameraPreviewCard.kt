package com.gmail.vanyadubik.homeassistant.featurecameras.components.preview

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignButton
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignColors
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignErrorCard
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.GlassCard
import com.gmail.vanyadubik.homeassistant.domen.model.StreamQuality
import com.gmail.vanyadubik.homeassistant.featurecameras.components.ChannelSelector
import com.gmail.vanyadubik.homeassistant.featurecameras.components.FullscreenToggle
import com.gmail.vanyadubik.homeassistant.featurecameras.components.displayName
import com.gmail.vanyadubik.homeassistant.featurecameras.components.LiveView
import com.gmail.vanyadubik.homeassistant.featurecameras.model.CamerasStatus
import com.gmail.vanyadubik.homeassistant.resource.Res
import com.gmail.vanyadubik.homeassistant.resource.cameras_open_all
import com.gmail.vanyadubik.homeassistant.resource.cameras_title
import com.gmail.vanyadubik.homeassistant.resource.cameras_unreachable
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * A live view of the selected camera with a switch between the cameras; tapping the picture opens it on its own screen,
 * and a button in the corner opens it full screen. It shows nothing until the recorder is connected.
 */
@Composable
fun CameraPreviewCard(
    onOpenCameras: () -> Unit,
    onOpenLive: () -> Unit,
    onOpenFullscreen: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CameraPreviewViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val selected = state.channels.firstOrNull { it.id == state.selectedChannelId }

    when {
        state.status == CamerasStatus.NotConfigured -> Unit
        selected == null && state.status == CamerasStatus.Error -> DesignErrorCard(
            title = stringResource(Res.string.cameras_unreachable),
            message = state.errorMessage,
            onRetry = viewModel::refresh,
            modifier = modifier,
        )
        selected == null && state.status == CamerasStatus.Loading -> GlassCard(modifier = modifier.fillMaxWidth()) {
            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp, color = DesignColors.accent)
            }
        }
        selected == null -> Unit
        else -> GlassCard(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.Videocam, contentDescription = null, tint = DesignColors.accent, modifier = Modifier.size(22.dp))
                    Text(
                        text = stringResource(Res.string.cameras_title),
                        color = DesignColors.text,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    Text(text = selected.displayName(), color = DesignColors.textMuted, fontSize = 12.sp, maxLines = 1)
                }
                Box(modifier = Modifier.fillMaxWidth().aspectRatio(VIDEO_RATIO).clip(RoundedCornerShape(16.dp))) {
                    LiveView(
                        url = viewModel.liveUrl(selected.id, StreamQuality.Sub),
                        loadSnapshot = { viewModel.snapshot(selected.id, StreamQuality.Sub) },
                        snapshotKey = selected.id,
                        modifier = Modifier.fillMaxSize(),
                    )
                    // the video view takes the touches itself, so the tap is caught above it
                    Box(modifier = Modifier.matchParentSize().clickable(onClick = onOpenLive))
                    FullscreenToggle(
                        isFullscreen = false,
                        onClick = onOpenFullscreen,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
                    )
                }
                ChannelSelector(channels = state.channels, selectedId = selected.id, onSelect = viewModel::selectChannel)
                DesignButton(text = stringResource(Res.string.cameras_open_all), onClick = onOpenCameras, outlined = true)
            }
        }
    }
}

private const val VIDEO_RATIO = 16f / 9f
