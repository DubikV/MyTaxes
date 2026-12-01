package com.gmail.vanyadubik.homeassistant.featurecameras.screens.playback

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gmail.vanyadubik.homeassistant.commonui.ui.adaptive.LocalWindowLayout
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignChipGroup
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignColors
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignErrorCard
import com.gmail.vanyadubik.homeassistant.commonui.ui.fullscreen.FullscreenRequest
import com.gmail.vanyadubik.homeassistant.commonui.utils.formatDate
import com.gmail.vanyadubik.homeassistant.featurecameras.components.CamerasHeader
import com.gmail.vanyadubik.homeassistant.featurecameras.components.CamerasStateGate
import com.gmail.vanyadubik.homeassistant.featurecameras.components.ChannelSelector
import com.gmail.vanyadubik.homeassistant.featurecameras.components.FullscreenToggle
import com.gmail.vanyadubik.homeassistant.featurecameras.components.OverlayIconButton
import com.gmail.vanyadubik.homeassistant.featurecameras.components.RecordingTimeline
import com.gmail.vanyadubik.homeassistant.featurecameras.components.TURN_NONE
import com.gmail.vanyadubik.homeassistant.featurecameras.components.nextTurn
import com.gmail.vanyadubik.homeassistant.featurecameras.components.turned
import com.gmail.vanyadubik.homeassistant.featurecameras.model.CamerasUiState
import com.gmail.vanyadubik.homeassistant.featurecameras.model.PlaybackStatus
import com.gmail.vanyadubik.homeassistant.featurecameras.model.PlaybackUiState
import com.gmail.vanyadubik.homeassistant.featurecameras.player.RtspPlayer
import com.gmail.vanyadubik.homeassistant.featurecameras.player.isRtspSupported
import com.gmail.vanyadubik.homeassistant.resource.Res
import com.gmail.vanyadubik.homeassistant.resource.cameras_next_day
import com.gmail.vanyadubik.homeassistant.resource.cameras_no_recordings
import com.gmail.vanyadubik.homeassistant.resource.cameras_play
import com.gmail.vanyadubik.homeassistant.resource.cameras_playback_title
import com.gmail.vanyadubik.homeassistant.resource.cameras_playback_unsupported
import com.gmail.vanyadubik.homeassistant.resource.cameras_previous_day
import com.gmail.vanyadubik.homeassistant.resource.cameras_speed_hint
import com.gmail.vanyadubik.homeassistant.resource.cameras_timeline_hide
import com.gmail.vanyadubik.homeassistant.resource.cameras_timeline_show
import com.gmail.vanyadubik.homeassistant.resource.cameras_turn_video
import com.gmail.vanyadubik.homeassistant.resource.cameras_unreachable
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

/** What the parts of the screen can do; the layouts (portrait, landscape, full screen) share them. */
private class PlaybackActions(
    val onSelectChannel: (Int) -> Unit,
    val onRetrySearch: () -> Unit,
    val onPreviousDay: () -> Unit,
    val onNextDay: () -> Unit,
    val onPlay: () -> Unit,
    val onTogglePause: () -> Unit,
    val onSeek: (timeMs: Long) -> Unit,
    val onPosition: (positionMs: Long) -> Unit,
    val onEnded: () -> Unit,
    val onSpeedChange: (Float) -> Unit,
    val onStreamStarted: () -> Unit,
    val onStreamFailed: () -> Unit,
    val onToggleFullscreen: () -> Unit,
)

/**
 * The recordings of the selected camera for a day: a player with a play button, and under it the scale of the day
 * with the periods that have recordings. A scroll of the scale plays the recording at that moment or the next one.
 * In landscape the player and the scale are on the left and the choices on the right. A button makes the player fill
 * the screen (no bars; the orientation is the one of the device) with the scale over it, which can be put away;
 * the playback goes on from where it was.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun PlaybackScreen(
    state: CamerasUiState,
    playback: PlaybackUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onRetrySearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectChannel: (Int) -> Unit,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onPlay: () -> Unit,
    onTogglePause: () -> Unit,
    onSeek: (timeMs: Long) -> Unit,
    onPosition: (positionMs: Long) -> Unit,
    onEnded: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onStreamStarted: () -> Unit,
    onRestartAtPlayhead: () -> Unit,
) {
    // a new playback (the first one, or after the timeline was scrolled) takes a moment to show its first picture
    var streamStarting by remember(playback.playbackUrl) { mutableStateOf(playback.playbackUrl != null && isRtspSupported) }

    var fullscreen by rememberSaveable { mutableStateOf(false) }
    FullscreenRequest(fullscreen)
    // The player is made again when it moves between the full screen and the page; the playback goes on from its moment.
    val toggleFullscreen = {
        fullscreen = !fullscreen
        onRestartAtPlayhead()
    }
    // the back button leaves the full screen first
    BackHandler(enabled = fullscreen) { toggleFullscreen() }

    val actions = PlaybackActions(
        onSelectChannel = onSelectChannel,
        onRetrySearch = onRetrySearch,
        onPreviousDay = onPreviousDay,
        onNextDay = onNextDay,
        onPlay = onPlay,
        onTogglePause = onTogglePause,
        onSeek = onSeek,
        onPosition = onPosition,
        onEnded = onEnded,
        onSpeedChange = onSpeedChange,
        onStreamStarted = {
            streamStarting = false
            onStreamStarted()
        },
        onStreamFailed = { streamStarting = false },
        onToggleFullscreen = toggleFullscreen,
    )

    when {
        fullscreen -> FullscreenPlayback(playback = playback, streamStarting = streamStarting, actions = actions)
        // the choices are shown beside the video when the window is wider than it is high
        LocalWindowLayout.current.isLandscape && state.channels.isNotEmpty() -> LandscapePlayback(
            state = state,
            playback = playback,
            streamStarting = streamStarting,
            actions = actions,
            onBack = onBack,
        )
        else -> PortraitPlayback(
            state = state,
            playback = playback,
            streamStarting = streamStarting,
            actions = actions,
            onBack = onBack,
            onRefresh = onRefresh,
            onOpenSettings = onOpenSettings,
        )
    }
}

@Composable
private fun FullscreenPlayback(playback: PlaybackUiState, streamStarting: Boolean, actions: PlaybackActions) {
    // the timeline is over the video; it can be put away to see the whole picture
    var timelineVisible by rememberSaveable { mutableStateOf(true) }
    // the video can be turned a quarter, while the app keeps its orientation
    var turn by rememberSaveable { mutableIntStateOf(TURN_NONE) }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        // the buttons and the timeline turn with the video, as if the screen were on its side
        Box(modifier = Modifier.fillMaxSize().turned(turn)) {
            PlayerArea(playback = playback, streamStarting = streamStarting, actions = actions, mode = PlayerMode.Fullscreen)
            Row(
                modifier = Modifier.align(Alignment.TopEnd).padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OverlayIconButton(
                    icon = Icons.Default.ScreenRotation,
                    contentDescription = stringResource(Res.string.cameras_turn_video),
                    onClick = { turn = nextTurn(turn) },
                )
                OverlayIconButton(
                    icon = Icons.Default.Timeline,
                    contentDescription = stringResource(
                        if (timelineVisible) Res.string.cameras_timeline_hide else Res.string.cameras_timeline_show,
                    ),
                    onClick = { timelineVisible = !timelineVisible },
                )
                FullscreenToggle(isFullscreen = true, onClick = actions.onToggleFullscreen)
            }
            if (timelineVisible) {
                RecordingTimeline(
                    dayStartMs = playback.dayStartMs,
                    dayEndMs = playback.dayEndMs,
                    segments = playback.segments,
                    playheadMs = playback.playheadMs,
                    onSeek = actions.onSeek,
                    isLoading = playback.status == PlaybackStatus.Loading || streamStarting,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun LandscapePlayback(
    state: CamerasUiState,
    playback: PlaybackUiState,
    streamStarting: Boolean,
    actions: PlaybackActions,
    onBack: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // the video takes the height there is, with the scale under it
        Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (playback.status == PlaybackStatus.Error) {
                DesignErrorCard(
                    title = stringResource(Res.string.cameras_unreachable),
                    message = playback.errorMessage,
                    onRetry = actions.onRetrySearch,
                )
            } else {
                PlayerArea(
                    playback = playback,
                    streamStarting = streamStarting,
                    actions = actions,
                    mode = PlayerMode.Pane,
                    modifier = Modifier.weight(1f),
                )
                RecordingTimeline(
                    dayStartMs = playback.dayStartMs,
                    dayEndMs = playback.dayEndMs,
                    segments = playback.segments,
                    playheadMs = playback.playheadMs,
                    onSeek = actions.onSeek,
                    isLoading = playback.status == PlaybackStatus.Loading || streamStarting,
                )
            }
        }
        Column(
            modifier = Modifier.width(RIGHT_PANE_WIDTH).fillMaxHeight().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CamerasHeader(title = stringResource(Res.string.cameras_playback_title), onBack = onBack, topPadding = 0.dp)
            ChannelSelector(channels = state.channels, selectedId = state.selectedChannelId, onSelect = actions.onSelectChannel)
            DayRow(playback = playback, onPreviousDay = actions.onPreviousDay, onNextDay = actions.onNextDay)
            SpeedChoice(playback = playback, onSpeedChange = actions.onSpeedChange)
        }
    }
}

@Composable
private fun PortraitPlayback(
    state: CamerasUiState,
    playback: PlaybackUiState,
    streamStarting: Boolean,
    actions: PlaybackActions,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CamerasHeader(title = stringResource(Res.string.cameras_playback_title), onBack = onBack)
        CamerasStateGate(state = state, onRetry = onRefresh, onOpenSettings = onOpenSettings) { channels ->
            ChannelSelector(channels = channels, selectedId = state.selectedChannelId, onSelect = actions.onSelectChannel)
            DayRow(playback = playback, onPreviousDay = actions.onPreviousDay, onNextDay = actions.onNextDay)
            if (playback.status == PlaybackStatus.Error) {
                DesignErrorCard(
                    title = stringResource(Res.string.cameras_unreachable),
                    message = playback.errorMessage,
                    onRetry = actions.onRetrySearch,
                )
            } else {
                PlayerArea(playback = playback, streamStarting = streamStarting, actions = actions, mode = PlayerMode.Page)
                SpeedChoice(playback = playback, onSpeedChange = actions.onSpeedChange)
                RecordingTimeline(
                    dayStartMs = playback.dayStartMs,
                    dayEndMs = playback.dayEndMs,
                    segments = playback.segments,
                    playheadMs = playback.playheadMs,
                    onSeek = actions.onSeek,
                    isLoading = playback.status == PlaybackStatus.Loading || streamStarting,
                )
            }
        }
        Column(modifier = Modifier.padding(bottom = 8.dp)) {}
    }
}

@Composable
private fun DayRow(playback: PlaybackUiState, onPreviousDay: () -> Unit, onNextDay: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPreviousDay) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = stringResource(Res.string.cameras_previous_day),
                tint = DesignColors.accent,
            )
        }
        Text(
            text = playback.date.formatDate(),
            color = DesignColors.text,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onNextDay, enabled = !playback.isToday) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringResource(Res.string.cameras_next_day),
                tint = if (playback.isToday) DesignColors.textMuted else DesignColors.accent,
            )
        }
    }
}

/** The speeds of the playback; a higher one plays pieces of the recording and jumps ahead between them. */
private val SPEEDS = listOf(1f, 2f, 4f, 8f)

@Composable
private fun SpeedChoice(playback: PlaybackUiState, onSpeedChange: (Float) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DesignChipGroup(
            options = SPEEDS.map { speed -> speed to "${if (speed % 1f == 0f) speed.toInt().toString() else speed.toString()}×" },
            selected = playback.speed,
            onSelect = onSpeedChange,
        )
        if (playback.speed > 1f) {
            Text(
                text = stringResource(Res.string.cameras_speed_hint),
                color = DesignColors.textMuted,
                fontSize = 12.sp,
            )
        }
    }
}

/** Where the video is: on the page (its own shape), in a pane (the room there is) or on the whole screen. */
private enum class PlayerMode { Page, Pane, Fullscreen }

/** The video, with the play button in the middle until the playback has started or while it is paused. */
@Composable
private fun PlayerArea(
    playback: PlaybackUiState,
    streamStarting: Boolean,
    actions: PlaybackActions,
    mode: PlayerMode,
    modifier: Modifier = Modifier,
) {
    val url = playback.playbackUrl
    val fullscreen = mode == PlayerMode.Fullscreen
    // the picture takes the shape of the stream, so that it is whole and fills the view
    var videoAspect by remember { mutableFloatStateOf(VIDEO_RATIO) }
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = when (mode) {
            PlayerMode.Page -> modifier.fillMaxWidth().aspectRatio(videoAspect).clip(shape)
            PlayerMode.Pane -> modifier.fillMaxWidth().clip(shape)
            PlayerMode.Fullscreen -> modifier.fillMaxSize()
        }.background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        when {
            url != null && isRtspSupported -> {
                RtspPlayer(
                    url = url,
                    modifier = Modifier.fillMaxSize(),
                    paused = playback.isPaused,
                    onPosition = actions.onPosition,
                    onEnded = actions.onEnded,
                    // a stream that cannot be played has finished starting as well
                    onError = actions.onStreamFailed,
                    onStarted = actions.onStreamStarted,
                    // a small change is noise and would make the view jump
                    onVideoAspect = { aspect ->
                        if (abs(aspect - videoAspect) > ASPECT_TOLERANCE) videoAspect = aspect.coerceIn(MIN_ASPECT, MAX_ASPECT)
                    },
                    // the full screen can turn the video, which a view of the other kind cannot follow
                    useTextureView = fullscreen,
                )
                // a tap on the picture pauses it, and goes on
                Box(modifier = Modifier.matchParentSize().clickable(onClick = actions.onTogglePause))
            }
            url != null -> Text(
                text = stringResource(Res.string.cameras_playback_unsupported),
                color = DesignColors.textMuted,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(16.dp),
            )
        }

        when {
            playback.status == PlaybackStatus.Loading || (url != null && streamStarting) ->
                CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.dp, color = DesignColors.accent)
            playback.segments.isEmpty() -> Text(
                text = stringResource(Res.string.cameras_no_recordings),
                color = DesignColors.textMuted,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(16.dp),
            )
            url == null || playback.isPaused -> Box(
                modifier = Modifier
                    .size(PLAY_BUTTON_SIZE)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable(onClick = actions.onPlay),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.PlayArrow,
                    contentDescription = stringResource(Res.string.cameras_play),
                    tint = Color.White,
                    modifier = Modifier.size(40.dp),
                )
            }
        }

        // in the full screen the buttons are in the corner of the screen, with the ones for the timeline and the turn
        if (!fullscreen) {
            FullscreenToggle(
                isFullscreen = false,
                onClick = actions.onToggleFullscreen,
                modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
            )
        }
    }
}

private const val VIDEO_RATIO = 16f / 9f
private const val ASPECT_TOLERANCE = 0.02f
private const val MIN_ASPECT = 0.5f
private const val MAX_ASPECT = 3f
private val PLAY_BUTTON_SIZE = 72.dp
private val RIGHT_PANE_WIDTH = 260.dp
