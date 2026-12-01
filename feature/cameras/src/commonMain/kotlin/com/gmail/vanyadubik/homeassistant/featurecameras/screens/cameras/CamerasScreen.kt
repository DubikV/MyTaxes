package com.gmail.vanyadubik.homeassistant.featurecameras.screens.cameras

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gmail.vanyadubik.homeassistant.commonui.ui.adaptive.LocalWindowLayout
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignColors
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.GlassCard
import com.gmail.vanyadubik.homeassistant.domen.model.NvrChannel
import com.gmail.vanyadubik.homeassistant.domen.model.StreamQuality
import com.gmail.vanyadubik.homeassistant.featurecameras.components.CamerasHeader
import com.gmail.vanyadubik.homeassistant.featurecameras.components.CamerasStateGate
import com.gmail.vanyadubik.homeassistant.featurecameras.components.LiveView
import com.gmail.vanyadubik.homeassistant.featurecameras.components.displayName
import com.gmail.vanyadubik.homeassistant.featurecameras.model.CamerasUiState
import com.gmail.vanyadubik.homeassistant.resource.Res
import com.gmail.vanyadubik.homeassistant.resource.cameras_title
import org.jetbrains.compose.resources.stringResource

/** All cameras of the recorder as a grid of small live views; a tap opens the camera live. */
@Composable
fun CamerasScreen(
    state: CamerasUiState,
    liveUrl: (channelId: Int, quality: StreamQuality) -> String?,
    loadSnapshot: suspend (channelId: Int) -> ByteArray?,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCamera: (channelId: Int) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CamerasHeader(title = stringResource(Res.string.cameras_title))
        CamerasStateGate(state = state, onRetry = onRefresh, onOpenSettings = onOpenSettings) { channels ->
            LazyVerticalGrid(
                // two columns on a narrow window; as many as fit on a wide one (landscape)
                columns = if (LocalWindowLayout.current.isLandscape) GridCells.Adaptive(LANDSCAPE_TILE_WIDTH) else GridCells.Fixed(GRID_COLUMNS),
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(channels, key = { it.id }) { channel ->
                    CameraTile(channel = channel, liveUrl = liveUrl, loadSnapshot = loadSnapshot, onClick = { onOpenCamera(channel.id) })
                }
            }
        }
    }
}

@Composable
private fun CameraTile(
    channel: NvrChannel,
    liveUrl: (Int, StreamQuality) -> String?,
    loadSnapshot: suspend (Int) -> ByteArray?,
    onClick: () -> Unit,
) {
    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), onClick = onClick) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(TILE_RATIO)) {
            // only the tiles on screen are composed, so only they are streamed; the small stream keeps them light
            LiveView(
                url = liveUrl(channel.id, StreamQuality.Sub),
                loadSnapshot = { loadSnapshot(channel.id) },
                snapshotKey = channel.id,
                modifier = Modifier.fillMaxSize(),
                snapshotRefreshMs = TILE_REFRESH_MS,
            )
            // the video view takes the touches itself, so the tap is caught above it
            Box(modifier = Modifier.matchParentSize().clickable(onClick = onClick))
            Text(
                text = channel.displayName(),
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

private const val GRID_COLUMNS = 2
private val LANDSCAPE_TILE_WIDTH = 200.dp
private const val TILE_RATIO = 16f / 9f
private const val TILE_REFRESH_MS = 4000L
