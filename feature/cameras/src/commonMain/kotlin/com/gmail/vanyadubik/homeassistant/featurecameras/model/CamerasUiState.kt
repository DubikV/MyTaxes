package com.gmail.vanyadubik.homeassistant.featurecameras.model

import com.gmail.vanyadubik.homeassistant.domen.model.NvrChannel
import com.gmail.vanyadubik.homeassistant.domen.model.RecordingSegment
import kotlinx.datetime.LocalDate

enum class CamerasStatus { NotConfigured, Loading, Ready, Error }

/** The cameras of the recorder and the one that is selected; shared by every screen of the feature. */
data class CamerasUiState(
    val status: CamerasStatus = CamerasStatus.Loading,
    val channels: List<NvrChannel> = emptyList(),
    val selectedChannelId: Int? = null,
    val errorMessage: String? = null,
)

enum class PlaybackStatus { Loading, Ready, Error }

/** The recordings of a day and the playback along them; all times are epoch milliseconds. */
data class PlaybackUiState(
    val date: LocalDate,
    /** The next day does not exist yet */
    val isToday: Boolean = true,
    val dayStartMs: Long = 0,
    val dayEndMs: Long = 0,
    val status: PlaybackStatus = PlaybackStatus.Loading,
    val segments: List<RecordingSegment> = emptyList(),
    /** Null until the playback is started; contains the account of the recorder, so it must not be shown or logged */
    val playbackUrl: String? = null,
    /** The moment of the day where the current playback begins; before the start of the playback, the place on the timeline */
    val playbackStartMs: Long = 0,
    /** How long the current playback has been played */
    val positionMs: Long = 0,
    /** The end of the recording that is played */
    val playingUntilMs: Long = 0,
    val isPaused: Boolean = false,
    /** 1 plays the recording as it is; more plays a piece of it and jumps ahead, see [PlaybackViewModel] */
    val speed: Float = 1f,
    val errorMessage: String? = null,
) {
    val isStarted: Boolean get() = playbackUrl != null

    /** The moment of the day that is on screen */
    val playheadMs: Long get() = playbackStartMs + positionMs
}

data class CamerasSettingsUiState(
    val host: String = "",
    val httpPort: String = "",
    val rtspPort: String = "",
    val username: String = "",
    /** What the user typed; the stored password is never shown */
    val password: String = "",
    val hasSavedPassword: Boolean = false,
    val isLoaded: Boolean = false,
    val message: CamerasSettingsMessage? = null,
)

enum class CamerasSettingsMessage { Saved, Invalid }
