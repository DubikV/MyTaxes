package com.gmail.vanyadubik.homeassistant.featurecameras

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.gmail.vanyadubik.homeassistant.commonui.ui.adaptive.AdaptiveContent
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.BottomBarTab
import com.gmail.vanyadubik.homeassistant.domen.model.StreamQuality
import com.gmail.vanyadubik.homeassistant.featurecameras.screens.cameras.CamerasScreen
import com.gmail.vanyadubik.homeassistant.featurecameras.screens.cameras.CamerasViewModel
import com.gmail.vanyadubik.homeassistant.featurecameras.screens.live.LiveScreen
import com.gmail.vanyadubik.homeassistant.featurecameras.screens.live.LiveViewModel
import com.gmail.vanyadubik.homeassistant.featurecameras.screens.playback.PlaybackScreen
import com.gmail.vanyadubik.homeassistant.featurecameras.screens.playback.PlaybackViewModel
import com.gmail.vanyadubik.homeassistant.resource.Res
import com.gmail.vanyadubik.homeassistant.resource.cameras_title
import org.koin.compose.viewmodel.koinViewModel

/** The screens of a tab have routes below the route of the tab, so that the bar keeps the tab highlighted. */
object CamerasRoutes {
    const val CAMERAS = "cameras"
    const val LIVE = "cameras/live"

    /** The camera live, already full screen (from the card on the overview); leaving it goes back, not to the live page */
    const val LIVE_FULLSCREEN = "cameras/live_fullscreen"
    const val PLAYBACK = "cameras/playback"
}

/** Bottom bar destination of the cameras; the host adds it to its own bottom bar. */
val camerasTab = BottomBarTab(CamerasRoutes.CAMERAS, Res.string.cameras_title, Icons.Default.Videocam)

/**
 * The screens of the cameras: all cameras, one camera live and the recordings.
 * The camera that is selected on one screen (or on the overview) is the one the other screens open.
 */
fun NavGraphBuilder.camerasGraph(
    onOpenSettings: () -> Unit,
    onOpenLive: () -> Unit,
    onOpenPlayback: () -> Unit,
    onBack: () -> Unit,
) {
    screen(CamerasRoutes.CAMERAS) {
        val viewModel = koinViewModel<CamerasViewModel>()
        val state by viewModel.state.collectAsStateWithLifecycle()
        CamerasScreen(
            state = state,
            liveUrl = viewModel::liveUrl,
            loadSnapshot = { channelId -> viewModel.snapshot(channelId, StreamQuality.Sub) },
            onRefresh = viewModel::refresh,
            onOpenSettings = onOpenSettings,
            onOpenCamera = { channelId ->
                viewModel.selectChannel(channelId)
                onOpenLive()
            },
        )
    }
    screen(CamerasRoutes.LIVE) {
        LiveDestination(startFullscreen = false, onOpenSettings = onOpenSettings, onOpenPlayback = onOpenPlayback, onBack = onBack)
    }
    screen(CamerasRoutes.LIVE_FULLSCREEN) {
        LiveDestination(startFullscreen = true, onOpenSettings = onOpenSettings, onOpenPlayback = onOpenPlayback, onBack = onBack)
    }
    screen(CamerasRoutes.PLAYBACK) {
        val viewModel = koinViewModel<PlaybackViewModel>()
        val state by viewModel.state.collectAsStateWithLifecycle()
        val playback by viewModel.playback.collectAsStateWithLifecycle()
        PlaybackScreen(
            state = state,
            playback = playback,
            onBack = onBack,
            onRefresh = viewModel::refresh,
            onRetrySearch = viewModel::retrySearch,
            onOpenSettings = onOpenSettings,
            onSelectChannel = viewModel::selectChannel,
            onPreviousDay = viewModel::previousDay,
            onNextDay = viewModel::nextDay,
            onPlay = viewModel::play,
            onTogglePause = viewModel::togglePause,
            onSeek = viewModel::seekTo,
            onPosition = viewModel::onPosition,
            onEnded = viewModel::onEnded,
            onSpeedChange = viewModel::setSpeed,
            onStreamStarted = viewModel::onStreamStarted,
            onRestartAtPlayhead = viewModel::restartAtPlayhead,
        )
    }
}

/**
 * A screen of the cameras. A very wide window (a tablet) does not stretch it; the screens use the width they get for
 * their own layouts (a pane beside the video in landscape), and a video that fills the screen is not limited.
 */
private fun NavGraphBuilder.screen(route: String, content: @Composable () -> Unit) {
    composable(route) { AdaptiveContent(maxWidth = SCREEN_MAX_WIDTH) { content() } }
}

private val SCREEN_MAX_WIDTH = 1000.dp

@Composable
private fun LiveDestination(
    startFullscreen: Boolean,
    onOpenSettings: () -> Unit,
    onOpenPlayback: () -> Unit,
    onBack: () -> Unit,
) {
    val viewModel = koinViewModel<LiveViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    LiveScreen(
        state = state,
        liveUrl = viewModel::liveUrl,
        loadSnapshot = viewModel::snapshot,
        startFullscreen = startFullscreen,
        onBack = onBack,
        onRefresh = viewModel::refresh,
        onOpenSettings = onOpenSettings,
        onSelectChannel = viewModel::selectChannel,
        onOpenPlayback = onOpenPlayback,
    )
}
