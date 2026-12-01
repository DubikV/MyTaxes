package com.gmail.vanyadubik.homeassistant.featurecameras.screens.playback

import androidx.lifecycle.viewModelScope
import com.gmail.vanyadubik.homeassistant.commonui.utils.localizedMessage
import com.gmail.vanyadubik.homeassistant.domen.model.RecordingSegment
import com.gmail.vanyadubik.homeassistant.domen.model.ResultState
import com.gmail.vanyadubik.homeassistant.domen.usecase.NvrUseCase
import com.gmail.vanyadubik.homeassistant.featurecameras.ChannelsViewModel
import com.gmail.vanyadubik.homeassistant.featurecameras.model.PlaybackStatus
import com.gmail.vanyadubik.homeassistant.featurecameras.model.PlaybackUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import kotlin.math.abs
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * The recordings of the selected camera for the selected day and the playback along them:
 * the first recording is played from the start, and a jump to another moment plays the recording that is there
 * or, in a gap, the next one.
 */
@OptIn(ExperimentalTime::class)
class PlaybackViewModel(nvrUseCase: NvrUseCase) : ChannelsViewModel(nvrUseCase) {

    private val timeZone = TimeZone.currentSystemDefault()
    private val today: LocalDate = Clock.System.todayIn(timeZone)

    private val _playback = MutableStateFlow(dayState(today))
    val playback: StateFlow<PlaybackUiState> = _playback

    /** A playback has been asked for and has not shown its first picture yet; the positions the player reports now are not its own */
    private var awaitingStart = false
    private var startRequestedAtMs = 0L

    /** How long a new playback takes to show its first picture, measured (a moving average) because it depends on the recorder */
    private var sessionStartMs = SESSION_START_DEFAULT_MS

    init {
        // searches again when the camera or the day is changed
        viewModelScope.launch {
            combine(
                state.map { it.selectedChannelId }.distinctUntilChanged(),
                _playback.map { it.date }.distinctUntilChanged(),
            ) { channelId, date -> channelId to date }
                .collectLatest { (channelId, date) -> if (channelId != null) search(channelId, date) }
        }
    }

    fun retrySearch() {
        val channelId = state.value.selectedChannelId ?: return
        viewModelScope.launch { search(channelId, _playback.value.date) }
    }

    fun previousDay() {
        val current = _playback.value
        _playback.value = dayState(current.date.minus(1, DateTimeUnit.DAY), current.speed)
    }

    fun nextDay() {
        val current = _playback.value
        if (!current.isToday) _playback.value = dayState(current.date.plus(1, DateTimeUnit.DAY), current.speed)
    }

    fun setSpeed(speed: Float) {
        _playback.update { it.copy(speed = speed) }
    }

    /** Starts the first recording of the day, or goes on after a pause. */
    fun play() {
        val current = _playback.value
        when {
            current.segments.isEmpty() -> Unit
            !current.isStarted -> startAt(current.playheadMs)
            else -> _playback.update { it.copy(isPaused = false) }
        }
    }

    /**
     * The player is made again (it moved to or from the full screen): the playback goes on from the moment it has
     * reached, because a new player begins its address anew. A pause stays.
     */
    fun restartAtPlayhead() {
        val current = _playback.value
        if (!current.isStarted) return
        startAt(current.playheadMs)
        if (current.isPaused) _playback.update { it.copy(isPaused = true) }
    }

    fun togglePause() {
        _playback.update { if (it.isStarted) it.copy(isPaused = !it.isPaused) else it }
    }

    /**
     * The timeline was scrolled to [timeMs]. During the playback the recording at that moment goes on from there,
     * or the next recording starts if there is none; before it, only the place to start from is moved.
     */
    fun seekTo(timeMs: Long) {
        val current = _playback.value
        if (current.segments.isEmpty()) return
        if (current.isStarted) {
            if (abs(timeMs - current.playheadMs) >= SEEK_TOLERANCE_MS) startAt(timeMs)
        } else {
            resolve(current.segments, timeMs)?.let { place -> _playback.update { it.copy(playbackStartMs = place) } }
        }
    }

    /**
     * The player reports how long the recording has been played. The recorder sends a recording only in the real time
     * and the player cannot ask it for more, so a higher speed plays a short piece and then jumps ahead: after
     * [PLAY_WINDOW_MS] the playback continues further on, by as much as makes the average speed come out.
     */
    fun onPosition(positionMs: Long) {
        // the player may still report the recording that was played before the jump
        if (awaitingStart && nowMs() - startRequestedAtMs < AWAIT_START_LIMIT_MS) return
        awaitingStart = false
        _playback.update { if (it.isStarted) it.copy(positionMs = positionMs) else it }
        val current = _playback.value
        if (current.isStarted && !current.isPaused && current.speed > 1f && positionMs >= PLAY_WINDOW_MS) {
            // a piece of PLAY_WINDOW_MS plus the time a new session takes to start has to cover `speed` times as much
            val jumpMs = (current.speed * (PLAY_WINDOW_MS + sessionStartMs) - PLAY_WINDOW_MS).toLong()
            startAt(current.playheadMs + jumpMs)
        }
    }

    /** The first picture of the playback is shown: the time it took is what the jumps of a higher speed have to allow for. */
    fun onStreamStarted() {
        if (!awaitingStart) return
        awaitingStart = false
        val measured = nowMs() - startRequestedAtMs
        sessionStartMs = ((sessionStartMs + measured) / 2).coerceIn(SESSION_START_MIN_MS, SESSION_START_MAX_MS)
    }

    /** A recording is over: the next one follows, after the last one the playback stops. */
    fun onEnded() {
        val current = _playback.value
        val next = current.segments.firstOrNull { it.startMs >= current.playingUntilMs }
        if (next != null) {
            startAt(next.startMs)
        } else {
            _playback.update { it.copy(playbackUrl = null, positionMs = 0, playbackStartMs = current.playingUntilMs, isPaused = false) }
        }
    }

    /** A day without recordings yet; the rate of the playback stays when the day is changed. */
    private fun dayState(date: LocalDate, speed: Float = 1f): PlaybackUiState {
        val start = date.atStartOfDayIn(timeZone).toEpochMilliseconds()
        val end = date.plus(1, DateTimeUnit.DAY).atStartOfDayIn(timeZone).toEpochMilliseconds()
        return PlaybackUiState(
            date = date,
            isToday = date >= today,
            dayStartMs = start,
            dayEndMs = end,
            playbackStartMs = start,
            speed = speed,
        )
    }

    /** The moment to play from: [timeMs] itself inside a recording, otherwise the start of the next one. */
    private fun resolve(segments: List<RecordingSegment>, timeMs: Long): Long? =
        if (segments.any { timeMs >= it.startMs && timeMs < it.endMs }) timeMs else segments.firstOrNull { it.startMs > timeMs }?.startMs

    private fun startAt(timeMs: Long) {
        val segments = _playback.value.segments
        val from = resolve(segments, timeMs) ?: return
        val segment = segments.first { from >= it.startMs && from < it.endMs }
        val url = connection?.let { nvrUseCase.playbackUrl(it, segment.channelId, from, segment.endMs) } ?: return
        awaitingStart = true
        startRequestedAtMs = nowMs()
        _playback.update {
            it.copy(playbackUrl = url, playbackStartMs = from, positionMs = 0, playingUntilMs = segment.endMs, isPaused = false)
        }
    }

    private fun nowMs(): Long = Clock.System.now().toEpochMilliseconds()

    private suspend fun search(channelId: Int, date: LocalDate) {
        val day = dayState(date, _playback.value.speed)
        _playback.update { day.copy(status = PlaybackStatus.Loading) }
        // the end of the search is inclusive, so the last second of the day
        when (val result = nvrUseCase.recordings(channelId, day.dayStartMs, day.dayEndMs - MS_IN_SECOND)) {
            is ResultState.Success -> {
                val segments = result.data.orEmpty()
                _playback.update {
                    it.copy(
                        status = PlaybackStatus.Ready,
                        segments = segments,
                        // the timeline starts at the first recording
                        playbackStartMs = segments.firstOrNull()?.startMs ?: day.dayStartMs,
                    )
                }
            }
            is ResultState.Error -> {
                val text = result.localizedMessage()
                _playback.update { it.copy(status = PlaybackStatus.Error, errorMessage = text) }
            }
            else -> Unit
        }
    }

    private companion object {
        const val MS_IN_SECOND = 1000L

        /** How much of a recording a higher speed plays before it jumps ahead */
        const val PLAY_WINDOW_MS = 2000L

        /** What a new playback is taken to need for its first picture until it has been measured */
        const val SESSION_START_DEFAULT_MS = 1500L
        const val SESSION_START_MIN_MS = 300L
        const val SESSION_START_MAX_MS = 6000L

        /** The positions of a playback are waited for no longer than this */
        const val AWAIT_START_LIMIT_MS = 8000L

        /** A jump shorter than this is the playback itself moving the timeline */
        const val SEEK_TOLERANCE_MS = 2000L
    }
}
