package com.gmail.vanyadubik.homeassistant.featurecameras.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignButton
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignChipGroup
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignColors
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignErrorCard
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.GlassCard
import com.gmail.vanyadubik.homeassistant.domen.model.NvrChannel
import com.gmail.vanyadubik.homeassistant.featurecameras.model.CamerasStatus
import com.gmail.vanyadubik.homeassistant.featurecameras.model.CamerasUiState
import com.gmail.vanyadubik.homeassistant.featurecameras.player.RtspPlayer
import com.gmail.vanyadubik.homeassistant.featurecameras.player.isRtspSupported
import com.gmail.vanyadubik.homeassistant.resource.Res
import com.gmail.vanyadubik.homeassistant.resource.back
import com.gmail.vanyadubik.homeassistant.resource.cameras_default_name
import com.gmail.vanyadubik.homeassistant.resource.cameras_no_channels
import com.gmail.vanyadubik.homeassistant.resource.cameras_not_configured
import com.gmail.vanyadubik.homeassistant.resource.cameras_not_configured_hint
import com.gmail.vanyadubik.homeassistant.resource.cameras_open_settings
import com.gmail.vanyadubik.homeassistant.resource.cameras_unreachable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.stringResource

@Composable
fun CamerasHeader(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    topPadding: Dp = 24.dp,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(top = topPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(Res.string.back),
                    tint = DesignColors.accent,
                )
            }
        }
        Text(
            text = "HOME ASSISTANT / ${title.uppercase()}",
            color = DesignColors.accent,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 2.sp,
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
}

/** The name of the camera; one without a name is called "Camera N" in the language of the user. */
@Composable
fun NvrChannel.displayName(): String = name.ifBlank { stringResource(Res.string.cameras_default_name, id) }

/** The cameras to switch between, as chips that wrap onto the next line, so that none is out of sight. */
@Composable
fun ChannelSelector(
    channels: List<NvrChannel>,
    selectedId: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    DesignChipGroup(
        options = channels.map { it.id to it.displayName() },
        selected = selectedId,
        onSelect = onSelect,
        modifier = modifier,
    )
}

/**
 * Pictures of a camera that are read again every [refreshMs] while the screen is shown; [load] gives the next JPEG.
 * The last picture stays while the next one is loaded. [key] restarts it, e.g. for another camera.
 */
@Composable
fun SnapshotView(
    load: suspend () -> ByteArray?,
    refreshMs: Long,
    key: Any?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val currentLoad by rememberUpdatedState(load)
    var picture by remember(key) { mutableStateOf<ImageBitmap?>(null) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    LaunchedEffect(key) {
        // nothing is loaded while the app is in the background
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val bytes = currentLoad()
                if (bytes != null) {
                    val decoded = withContext(Dispatchers.Default) { runCatching { bytes.decodeToImageBitmap() }.getOrNull() }
                    if (decoded != null) picture = decoded
                }
                delay(refreshMs)
            }
        }
    }

    Box(modifier = modifier.background(DesignColors.tile), contentAlignment = Alignment.Center) {
        val image = picture
        if (image != null) {
            Image(bitmap = image, contentDescription = null, contentScale = contentScale, modifier = Modifier.fillMaxSize())
        } else {
            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp, color = DesignColors.accent)
        }
    }
}

/**
 * The video of a camera where the platform plays RTSP; otherwise, or when the stream cannot be played,
 * pictures that are read again every [snapshotRefreshMs].
 */
@Composable
fun LiveView(
    url: String?,
    loadSnapshot: suspend () -> ByteArray?,
    snapshotKey: Any?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    snapshotRefreshMs: Long = LIVE_SNAPSHOT_MS,
    onVideoAspect: (Float) -> Unit = {},
    useTextureView: Boolean = false,
) {
    var streamFailed by remember(url) { mutableStateOf(false) }
    // the stream takes a moment to show its first picture
    var streamStarted by remember(url) { mutableStateOf(false) }
    if (url != null && isRtspSupported && !streamFailed) {
        Box(modifier = modifier.background(DesignColors.tile), contentAlignment = Alignment.Center) {
            RtspPlayer(
                url = url,
                modifier = Modifier.fillMaxSize(),
                onError = { streamFailed = true },
                onStarted = { streamStarted = true },
                onVideoAspect = onVideoAspect,
                useTextureView = useTextureView,
            )
            if (!streamStarted) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp, color = DesignColors.accent)
            }
        }
    } else {
        SnapshotView(load = loadSnapshot, refreshMs = snapshotRefreshMs, key = snapshotKey, modifier = modifier, contentScale = contentScale)
    }
}

/** Shows [content] once the cameras are known, otherwise the matching state of the connection to the recorder. */
@Composable
fun CamerasStateGate(
    state: CamerasUiState,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    content: @Composable (List<NvrChannel>) -> Unit,
) {
    when {
        state.status == CamerasStatus.NotConfigured -> GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(Res.string.cameras_not_configured),
                    color = DesignColors.text,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(Res.string.cameras_not_configured_hint),
                    color = DesignColors.textMuted,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                )
                DesignButton(text = stringResource(Res.string.cameras_open_settings), onClick = onOpenSettings)
            }
        }
        state.channels.isNotEmpty() -> content(state.channels)
        state.status == CamerasStatus.Error -> DesignErrorCard(
            title = stringResource(Res.string.cameras_unreachable),
            message = state.errorMessage,
            onRetry = onRetry,
        )
        state.status == CamerasStatus.Ready -> Text(
            text = stringResource(Res.string.cameras_no_channels),
            color = DesignColors.textMuted,
            fontSize = 14.sp,
            modifier = Modifier.padding(vertical = 24.dp),
        )
        else -> Box(modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp, color = DesignColors.accent)
        }
    }
}

private const val LIVE_SNAPSHOT_MS = 1000L
