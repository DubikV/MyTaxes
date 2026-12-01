package com.gmail.vanyadubik.homeassistant.featurecameras.player

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Whether this platform can play RTSP video; where it cannot, the screens show pictures of the cameras instead. */
expect val isRtspSupported: Boolean

/**
 * Plays the RTSP stream or recording at [url] (it contains the account of the recorder) while it is on screen.
 * While [paused] the picture stands still. [onPosition] reports how long the recording has been played,
 * [onEnded] is called when it is over and [onError] when it cannot be played.
 * [onStarted] is called when the first picture is shown, which ends the time the stream takes to start.
 * [useTextureView] draws the picture in a view that can be turned and moved with the content around it (the full screen
 * turns the video); the other kind is lighter, but its picture stays where it is whatever the content does.
 * [onVideoAspect] reports the width to height ratio of the picture once it is known, so that the view can take its shape.
 * The recording is always played in the real time: the recorder does not send it faster.
 */
@Composable
expect fun RtspPlayer(
    url: String,
    modifier: Modifier = Modifier,
    paused: Boolean = false,
    onPosition: (positionMs: Long) -> Unit = {},
    onEnded: () -> Unit = {},
    onError: () -> Unit = {},
    onVideoAspect: (Float) -> Unit = {},
    onStarted: () -> Unit = {},
    useTextureView: Boolean = false,
)
