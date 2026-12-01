package com.gmail.vanyadubik.homeassistant.featurecameras.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gmail.vanyadubik.homeassistant.commonui.ui.design.DesignColors
import com.gmail.vanyadubik.homeassistant.domen.model.RecordingSegment
import com.gmail.vanyadubik.homeassistant.featurecameras.utils.formatClock
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * The day as a scale of hours that is scrolled under a fixed marker. The periods with recordings are marked.
 * Two fingers stretch the scale, from the scale it starts with to minutes.
 * The scale follows [playheadMs] while the playback goes; when the user has scrolled it, [onSeek] gets the moment
 * under the marker as soon as the scrolling stops. While the recordings are being searched ([isLoading]) a light
 * band runs along the track.
 */
@Composable
fun RecordingTimeline(
    dayStartMs: Long,
    dayEndMs: Long,
    segments: List<RecordingSegment>,
    playheadMs: Long,
    onSeek: (timeMs: Long) -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
) {
    val density = LocalDensity.current
    val baseHourPx = with(density) { HOUR_WIDTH.toPx() }
    var zoom by remember { mutableFloatStateOf(1f) }
    val hourPx = baseHourPx * zoom
    val msPerPx = MS_IN_HOUR / hourPx
    val dayWidthPx = (dayEndMs - dayStartMs) / msPerPx
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = TextStyle(color = DesignColors.textMuted, fontSize = 10.sp)
    val segmentColor = DesignColors.accent
    val trackColor = DesignColors.tile
    val tickColor = DesignColors.textMuted

    val scrollState = rememberScrollState()
    val draggedState = scrollState.interactionSource.collectIsDraggedAsState()
    val dragged by draggedState
    // the user has touched the scale and it has not come to rest yet
    var scrolledByUser by remember { mutableStateOf(false) }
    val currentOnSeek by rememberUpdatedState(onSeek)
    // these change while the effect below is running: the scale is stretched, the day is changed
    val currentMsPerPx by rememberUpdatedState(msPerPx)
    val currentDayStartMs by rememberUpdatedState(dayStartMs)
    val currentDayEndMs by rememberUpdatedState(dayEndMs)
    val currentPlayheadMs by rememberUpdatedState(playheadMs)

    LaunchedEffect(scrollState) {
        snapshotFlow { draggedState.value to scrollState.isScrollInProgress }.collect { (isDragged, inProgress) ->
            if (isDragged) {
                scrolledByUser = true
            } else if (scrolledByUser && !inProgress) {
                // the scale came to rest: the moment under the marker is the one to play
                scrolledByUser = false
                val playheadBefore = currentPlayheadMs
                val time = currentDayStartMs + (scrollState.value * currentMsPerPx).toLong()
                currentOnSeek(time.coerceIn(currentDayStartMs, currentDayEndMs))
                // a jump that leads nowhere (after the last recording) puts the scale back on the playhead
                delay(SEEK_SETTLE_MS)
                if (currentPlayheadMs == playheadBefore) {
                    scrollState.scrollTo(((playheadBefore - currentDayStartMs) / currentMsPerPx).roundToInt().coerceAtLeast(0))
                }
            }
        }
    }
    // the scale goes with the playback, and stays on the playhead when the scale is stretched
    LaunchedEffect(playheadMs, scrollState.maxValue, hourPx, dragged) {
        if (!dragged && !scrolledByUser && !scrollState.isScrollInProgress) {
            scrollState.scrollTo(((playheadMs - dayStartMs) / msPerPx).roundToInt().coerceAtLeast(0))
        }
    }

    // 0..1 position of the light band across the visible part of the track, only while the recordings are searched
    val shimmer = if (isLoading) {
        rememberInfiniteTransition(label = "timeline-loading").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(durationMillis = SHIMMER_MS, easing = LinearEasing), RepeatMode.Restart),
            label = "timeline-shimmer",
        )
    } else {
        null
    }

    val shownMs = dayStartMs + (scrollState.value * msPerPx).toLong()

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = shownMs.coerceIn(dayStartMs, dayEndMs).formatClock(),
            color = DesignColors.text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().height(TIMELINE_HEIGHT)) {
            val hours = ((dayEndMs - dayStartMs) / MS_IN_HOUR).toInt()
            val visibleWidth = constraints.maxWidth.toFloat()
            // the scale it starts with is the smallest
            val minZoom = 1f
            val maxZoom = with(density) { MAX_HOUR_WIDTH.toPx() } / baseHourPx
            val currentMinZoom by rememberUpdatedState(minZoom)
            val currentMaxZoom by rememberUpdatedState(maxZoom)
            val hourDp = with(density) { hourPx.toDp() }
            // half of the screen on both sides lets every moment of the day reach the marker
            val halfWidth = maxWidth / 2

            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    // two fingers change the scale; they are watched before the scroll gets the touches
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            do {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                if (event.changes.count { it.pressed } >= 2) {
                                    val change = event.calculateZoom()
                                    if (change != 1f) {
                                        zoom = (zoom * change).coerceIn(currentMinZoom, currentMaxZoom)
                                        // the scrolling that came with the fingers is not a jump to another moment
                                        scrolledByUser = false
                                        event.changes.forEach { it.consume() }
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    }
                    .horizontalScroll(scrollState, flingBehavior = NoFling),
            ) {
                Spacer(modifier = Modifier.width(halfWidth))
                Canvas(modifier = Modifier.width(with(density) { dayWidthPx.toDp() }).fillMaxHeight()) {
                    val trackTop = size.height * TRACK_TOP_RATIO
                    val trackHeight = TRACK_HEIGHT.toPx()
                    val corner = CornerRadius(4.dp.toPx())
                    drawRoundRect(trackColor, Offset(0f, trackTop), Size(size.width, trackHeight), corner)
                    val progress = shimmer?.value
                    if (progress != null) {
                        // the band runs across what is on screen, wherever the scale is scrolled to
                        val band = visibleWidth * SHIMMER_BAND_RATIO
                        val bandStart = scrollState.value + progress * (visibleWidth + band) - band
                        val left = bandStart.coerceIn(0f, size.width)
                        val right = (bandStart + band).coerceIn(0f, size.width)
                        if (right > left) {
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(Color.Transparent, segmentColor.copy(alpha = SHIMMER_ALPHA), Color.Transparent),
                                    startX = bandStart,
                                    endX = bandStart + band,
                                ),
                                topLeft = Offset(left, trackTop),
                                size = Size(right - left, trackHeight),
                                cornerRadius = corner,
                            )
                        }
                    }
                    segments.forEach { segment ->
                        val left = ((segment.startMs - dayStartMs) / msPerPx).coerceIn(0f, size.width)
                        val right = ((segment.endMs - dayStartMs) / msPerPx).coerceIn(0f, size.width)
                        // a very short recording is still visible
                        drawRoundRect(segmentColor, Offset(left, trackTop), Size((right - left).coerceAtLeast(2.dp.toPx()), trackHeight), corner)
                    }
                    // the scale gets half hours when it is stretched
                    for (hour in 0..hours) {
                        val x = hour * hourPx
                        drawLine(tickColor, Offset(x, trackTop - 6.dp.toPx()), Offset(x, trackTop + trackHeight), strokeWidth = 1.dp.toPx())
                        val label = textMeasurer.measure(hour.toString().padStart(2, '0'), labelStyle)
                        drawText(label, topLeft = Offset(x - label.size.width / 2f, 0f))
                        if (hour < hours && hourDp >= HALF_HOUR_TICK_FROM) {
                            val half = x + hourPx / 2
                            drawLine(tickColor.copy(alpha = 0.5f), Offset(half, trackTop), Offset(half, trackTop + trackHeight / 2), strokeWidth = 1.dp.toPx())
                            if (hourDp >= HALF_HOUR_LABEL_FROM) {
                                val label = textMeasurer.measure("${hour.toString().padStart(2, '0')}:30", labelStyle)
                                drawText(label, topLeft = Offset(half - label.size.width / 2f, 0f))
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.width(halfWidth))
            }
            // the marker stands still in the middle
            Spacer(
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(2.dp)
                    .fillMaxHeight()
                    .background(DesignColors.orange),
            )
        }
    }
}

/** The scale stops where the finger leaves it, so that the recording at the marker starts at once. */
private val NoFling = object : FlingBehavior {
    override suspend fun ScrollScope.performFling(initialVelocity: Float): Float = initialVelocity
}

private val HOUR_WIDTH = 90.dp
private val MAX_HOUR_WIDTH = 1200.dp
private val HALF_HOUR_TICK_FROM = 45.dp
private val HALF_HOUR_LABEL_FROM = 300.dp
private val TIMELINE_HEIGHT = 64.dp
private val TRACK_HEIGHT = 28.dp
private const val TRACK_TOP_RATIO = 0.4f
private const val MS_IN_HOUR = 3_600_000f
private const val SEEK_SETTLE_MS = 100L
private const val SHIMMER_MS = 1300
private const val SHIMMER_BAND_RATIO = 0.35f
private const val SHIMMER_ALPHA = 0.55f
