package com.gmail.vanyadubik.homeassistant.featurecameras.screens.live

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.gmail.vanyadubik.homeassistant.commonui.ui.adaptive.LocalWindowLayout
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignButton
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignColors
import com.gmail.vanyadubik.homeassistant.commonui.ui.fullscreen.FullscreenRequest
import com.gmail.vanyadubik.homeassistant.domen.model.StreamQuality
import com.gmail.vanyadubik.homeassistant.featurecameras.components.CamerasHeader
import com.gmail.vanyadubik.homeassistant.featurecameras.components.CamerasStateGate
import com.gmail.vanyadubik.homeassistant.featurecameras.components.ChannelSelector
import com.gmail.vanyadubik.homeassistant.featurecameras.components.FullscreenToggle
import com.gmail.vanyadubik.homeassistant.featurecameras.components.LiveView
import com.gmail.vanyadubik.homeassistant.featurecameras.components.OverlayIconButton
import com.gmail.vanyadubik.homeassistant.featurecameras.components.TURN_NONE
import com.gmail.vanyadubik.homeassistant.featurecameras.components.nextTurn
import com.gmail.vanyadubik.homeassistant.featurecameras.components.turned
import com.gmail.vanyadubik.homeassistant.featurecameras.model.CamerasUiState
import com.gmail.vanyadubik.homeassistant.resource.Res
import com.gmail.vanyadubik.homeassistant.resource.cameras_live_title
import com.gmail.vanyadubik.homeassistant.resource.cameras_open_recordings
import com.gmail.vanyadubik.homeassistant.resource.cameras_turn_video
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

/**
 * The selected camera live in the full quality, with a switch between the cameras and a way to its recordings.
 * A button makes the video fill the screen (no bars; the orientation is the one of the device).
 * With [startFullscreen] the screen opens that way, and leaving the full screen leaves the screen too.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun LiveScreen(
    state: CamerasUiState,
    liveUrl: (channelId: Int, quality: StreamQuality) -> String?,
    loadSnapshot: suspend (channelId: Int, quality: StreamQuality) -> ByteArray?,
    startFullscreen: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectChannel: (Int) -> Unit,
    onOpenPlayback: () -> Unit,
) {
    // the picture takes the shape of the stream, so that it is whole and fills the view
    var videoAspect by remember { mutableFloatStateOf(VIDEO_RATIO) }
    var fullscreen by rememberSaveable { mutableStateOf(startFullscreen) }
    // the video can be turned a quarter in the full screen, while the app keeps its orientation
    var turn by rememberSaveable { mutableIntStateOf(TURN_NONE) }
    FullscreenRequest(fullscreen)
    // a screen that was opened full screen has nothing else to show, so leaving the full screen leaves the screen
    val exitFullscreen = { if (startFullscreen) onBack() else fullscreen = false }
    // the back button leaves the full screen first
    BackHandler(enabled = fullscreen) { exitFullscreen() }

    if (fullscreen) {
        val channelId = state.selectedChannelId ?: state.channels.firstOrNull()?.id
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            // the buttons turn with the video, as if the screen were on its side
            Box(modifier = Modifier.fillMaxSize().turned(turn), contentAlignment = Alignment.Center) {
                if (channelId != null) {
                    LiveView(
                        url = liveUrl(channelId, StreamQuality.Main),
                        loadSnapshot = { loadSnapshot(channelId, StreamQuality.Main) },
                        snapshotKey = channelId,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit,
                        // a view that turns with the content around it
                        useTextureView = true,
                    )
                } else {
                    // the cameras are not known yet
                    CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.dp, color = DesignColors.accent)
                }
                Row(
                    modifier = Modifier.align(Alignment.TopEnd).padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OverlayIconButton(
                        icon = Icons.Default.ScreenRotation,
                        contentDescription = stringResource(Res.string.cameras_turn_video),
                        onClick = { turn = nextTurn(turn) },
                    )
                    FullscreenToggle(isFullscreen = true, onClick = exitFullscreen)
                }
            }
        }
        return
    }

    // in landscape the video takes the height there is, and the choices are beside it
    if (LocalWindowLayout.current.isLandscape && state.channels.isNotEmpty()) {
        val channelId = state.selectedChannelId ?: state.channels.first().id
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(modifier = Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(20.dp)).background(Color.Black)) {
                LiveView(
                    url = liveUrl(channelId, StreamQuality.Main),
                    loadSnapshot = { loadSnapshot(channelId, StreamQuality.Main) },
                    snapshotKey = channelId,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                )
                FullscreenToggle(
                    isFullscreen = false,
                    onClick = { fullscreen = true },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
                )
            }
            Column(
                modifier = Modifier.width(RIGHT_PANE_WIDTH).fillMaxHeight().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CamerasHeader(
                    title = stringResource(Res.string.cameras_live_title),
                    onBack = onBack,
                    topPadding = 0.dp,
                    trailing = {
                        IconButton(onClick = onOpenPlayback) {
                            Icon(
                                Icons.Default.History,
                                contentDescription = stringResource(Res.string.cameras_open_recordings),
                                tint = DesignColors.accent,
                            )
                        }
                    },
                )
                ChannelSelector(channels = state.channels, selectedId = channelId, onSelect = onSelectChannel)
                DesignButton(text = stringResource(Res.string.cameras_open_recordings), onClick = onOpenPlayback, outlined = true)
            }
        }
        return
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CamerasHeader(
            title = stringResource(Res.string.cameras_live_title),
            onBack = onBack,
            trailing = {
                IconButton(onClick = onOpenPlayback) {
                    Icon(
                        Icons.Default.History,
                        contentDescription = stringResource(Res.string.cameras_open_recordings),
                        tint = DesignColors.accent,
                    )
                }
            },
        )
        CamerasStateGate(state = state, onRetry = onRefresh, onOpenSettings = onOpenSettings) { channels ->
            val channelId = state.selectedChannelId ?: channels.first().id
            Box(modifier = Modifier.fillMaxWidth().aspectRatio(videoAspect).clip(RoundedCornerShape(20.dp))) {
                LiveView(
                    url = liveUrl(channelId, StreamQuality.Main),
                    loadSnapshot = { loadSnapshot(channelId, StreamQuality.Main) },
                    snapshotKey = channelId,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                    // a small change is noise and would make the view jump
                    onVideoAspect = { aspect ->
                        if (abs(aspect - videoAspect) > ASPECT_TOLERANCE) videoAspect = aspect.coerceIn(MIN_ASPECT, MAX_ASPECT)
                    },
                )
                FullscreenToggle(
                    isFullscreen = false,
                    onClick = { fullscreen = true },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
                )
            }
            ChannelSelector(channels = channels, selectedId = channelId, onSelect = onSelectChannel)
            DesignButton(text = stringResource(Res.string.cameras_open_recordings), onClick = onOpenPlayback, outlined = true)
        }
        Column(modifier = Modifier.padding(bottom = 8.dp)) {}
    }
}

private const val VIDEO_RATIO = 16f / 9f
private val RIGHT_PANE_WIDTH = 260.dp
private const val ASPECT_TOLERANCE = 0.02f
private const val MIN_ASPECT = 0.5f
private const val MAX_ASPECT = 3f
