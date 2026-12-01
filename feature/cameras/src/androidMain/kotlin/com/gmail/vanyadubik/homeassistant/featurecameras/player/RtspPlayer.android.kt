package com.gmail.vanyadubik.homeassistant.featurecameras.player

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.gmail.vanyadubik.homeassistant.resource.Res
import com.gmail.vanyadubik.homeassistant.resource.cameras_stream_error
import org.jetbrains.compose.resources.stringResource
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.util.VLCVideoLayout
import java.util.concurrent.Executors

actual val isRtspSupported: Boolean = true

/** One LibVLC instance serves every player; creating one for each is slow. */
private object VlcLibrary {
    private var instance: LibVLC? = null

    fun get(context: Context): LibVLC = instance ?: LibVLC(
        context.applicationContext,
        // RTP over TCP is the reliable choice in a home Wi-Fi; a small buffer keeps the delay short; no sound is played
        arrayListOf("--rtsp-tcp", "--network-caching=300", "--no-audio"),
    ).also { instance = it }
}

/**
 * Starting and stopping an RTSP stream waits for the recorder, which must not hold the screen back.
 * One thread does it in order, so that the last address wins and a player is never released while it is being started.
 */
private val vlcExecutor = Executors.newSingleThreadExecutor()

/** What the events of the player are about; the player and its view stay while the address changes. */
private class PlayerState {
    var layout: VLCVideoLayout? = null
    var url: String? = null

    /** The current address plays, so its events are the ones that count (those of the one before are not) */
    var ready = false
    var startedReported = false
}

@Composable
actual fun RtspPlayer(
    url: String,
    modifier: Modifier,
    paused: Boolean,
    onPosition: (positionMs: Long) -> Unit,
    onEnded: () -> Unit,
    onError: () -> Unit,
    onVideoAspect: (Float) -> Unit,
    onStarted: () -> Unit,
    useTextureView: Boolean,
) {
    val context = LocalContext.current
    val currentOnError by rememberUpdatedState(onError)
    val currentOnPosition by rememberUpdatedState(onPosition)
    val currentOnEnded by rememberUpdatedState(onEnded)
    val currentOnVideoAspect by rememberUpdatedState(onVideoAspect)
    val currentOnStarted by rememberUpdatedState(onStarted)
    val currentPaused by rememberUpdatedState(paused)
    var failed by remember { mutableStateOf(false) }
    val state = remember { PlayerState() }
    // One player and one view for as long as the screen is there: a new address only changes the media, so the
    // picture does not have to be built again (which made its size jump).
    val player = remember { MediaPlayer(VlcLibrary.get(context)) }

    DisposableEffect(player) {
        player.setEventListener { event ->
            when (event.type) {
                MediaPlayer.Event.EncounteredError -> {
                    failed = true
                    currentOnError()
                }
                MediaPlayer.Event.Playing -> state.ready = true
                // the picture is there: its shape is known
                MediaPlayer.Event.Vout -> if (event.voutCount > 0) {
                    if (!state.startedReported) {
                        state.startedReported = true
                        currentOnStarted()
                    }
                    player.currentVideoTrack?.let { track ->
                        if (track.width > 0 && track.height > 0) {
                            val pixelRatio = if (track.sarNum > 0 && track.sarDen > 0) track.sarNum.toFloat() / track.sarDen else 1f
                            currentOnVideoAspect(track.width * pixelRatio / track.height)
                        }
                    }
                }
                // the time of the recording that has been played, counted from its start
                MediaPlayer.Event.TimeChanged -> if (state.ready) {
                    // the time runs, so the stream has started even if the picture was not announced
                    if (!state.startedReported && event.timeChanged > 0) {
                        state.startedReported = true
                        currentOnStarted()
                    }
                    currentOnPosition(event.timeChanged)
                }
                MediaPlayer.Event.EndReached -> if (state.ready) currentOnEnded()
            }
        }
        onDispose {
            player.setEventListener(null)
            player.detachViews()
            state.layout = null
            vlcExecutor.execute {
                player.stop()
                player.release()
            }
        }
    }

    LaunchedEffect(url) { failed = false }

    // no video is decoded while the app is in the background
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(player, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> if (!currentPaused) player.play()
                Lifecycle.Event.ON_STOP -> player.pause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(paused, player) {
        if (paused) player.pause() else player.play()
    }

    Box(modifier = modifier.background(Color.Black), contentAlignment = Alignment.Center) {
        AndroidView(
            factory = { VLCVideoLayout(it) },
            update = { layout ->
                if (state.layout !== layout) {
                    state.layout = layout
                    // the last argument picks a TextureView, whose picture turns with the view (a SurfaceView's does not)
                    player.attachViews(layout, null, false, useTextureView)
                    // the whole picture is shown; the view takes the shape of it (see onVideoAspect)
                    player.videoScale = MediaPlayer.ScaleType.SURFACE_BEST_FIT
                }
                if (state.url != url) {
                    state.url = url
                    state.ready = false
                    state.startedReported = false
                    val media = Media(VlcLibrary.get(context), Uri.parse(url))
                    vlcExecutor.execute {
                        player.media = media
                        media.release()
                        player.play()
                    }
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
        if (failed) Text(text = stringResource(Res.string.cameras_stream_error), color = Color.White)
    }
}
