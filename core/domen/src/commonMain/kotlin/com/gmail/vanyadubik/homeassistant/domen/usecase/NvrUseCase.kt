package com.gmail.vanyadubik.homeassistant.domen.usecase

import com.gmail.vanyadubik.homeassistant.domen.model.NvrChannel
import com.gmail.vanyadubik.homeassistant.domen.model.NvrConnection
import com.gmail.vanyadubik.homeassistant.domen.model.PreferenceKey
import com.gmail.vanyadubik.homeassistant.domen.model.RecordingSegment
import com.gmail.vanyadubik.homeassistant.domen.model.ResultState
import com.gmail.vanyadubik.homeassistant.domen.model.StreamQuality
import com.gmail.vanyadubik.homeassistant.domen.model.getData
import com.gmail.vanyadubik.homeassistant.domen.repository.NvrRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/** The Hikvision recorder in the local network: the connection, the cameras, the snapshots and the recordings. */
@OptIn(ExperimentalTime::class)
class NvrUseCase(
    private val nvrRepository: NvrRepository,
    private val dataStoreUseCase: DataStoreUseCase,
) {
    /** Null until the address and the account of the recorder are saved */
    val connection: Flow<NvrConnection?> = combine(
        dataStoreUseCase.getPreference(PreferenceKey.NvrHost),
        dataStoreUseCase.getPreference(PreferenceKey.NvrUsername),
        dataStoreUseCase.getPreference(PreferenceKey.NvrPassword),
        dataStoreUseCase.getPreference(PreferenceKey.NvrHttpPort),
        dataStoreUseCase.getPreference(PreferenceKey.NvrRtspPort),
    ) { host, username, password, httpPort, rtspPort ->
        if (host.isNullOrBlank() || username.isNullOrBlank()) {
            null
        } else {
            NvrConnection(
                host = host,
                username = username,
                password = password.orEmpty(),
                httpPort = httpPort ?: NvrConnection.DEFAULT_HTTP_PORT,
                rtspPort = rtspPort ?: NvrConnection.DEFAULT_RTSP_PORT,
            )
        }
    }.distinctUntilChanged()

    /** The camera that is shown on the overview and opened first on the other screens */
    val selectedChannelId: Flow<Int?> = dataStoreUseCase.getPreference(PreferenceKey.NvrSelectedChannel)

    private var cachedChannels: Pair<NvrConnection, List<NvrChannel>>? = null

    suspend fun selectChannel(channelId: Int) = dataStoreUseCase.setPreference(PreferenceKey.NvrSelectedChannel, channelId)

    /** The cameras are read once per connection, [forceRefresh] reads them again. */
    suspend fun channels(forceRefresh: Boolean = false): ResultState<List<NvrChannel>> {
        val connection = connection.first() ?: return ResultState.Inactive
        cachedChannels?.takeIf { !forceRefresh && it.first == connection }?.let { return ResultState.Success(it.second) }
        val result = nvrRepository.getChannels(connection)
        result.getData()?.let { cachedChannels = connection to it }
        return result
    }

    suspend fun snapshot(channelId: Int, quality: StreamQuality): ResultState<ByteArray> {
        val connection = connection.first() ?: return ResultState.Inactive
        return nvrRepository.getSnapshot(connection, channelId, quality)
    }

    suspend fun recordings(channelId: Int, fromMs: Long, toMs: Long): ResultState<List<RecordingSegment>> {
        val connection = connection.first() ?: return ResultState.Inactive
        return nvrRepository.searchRecordings(connection, channelId, fromMs, toMs)
    }

    /** The RTSP address of the live stream; the account is part of the address, so it must not be shown or logged. */
    fun liveUrl(connection: NvrConnection, channelId: Int, quality: StreamQuality): String =
        "${rtspBase(connection)}/Streaming/Channels/${trackId(channelId, quality)}"

    /** The RTSP address of the recording of [channelId] from [startMs] to [endMs] (epoch milliseconds). */
    fun playbackUrl(connection: NvrConnection, channelId: Int, startMs: Long, endMs: Long): String =
        "${rtspBase(connection)}/Streaming/tracks/${trackId(channelId, StreamQuality.Main)}" +
            "?starttime=${rtspTime(startMs)}&endtime=${rtspTime(endMs)}"

    /** Returns false when the address, the user name or the password is missing; an empty password keeps the saved one. */
    suspend fun saveConnection(
        host: String,
        httpPort: String,
        rtspPort: String,
        username: String,
        password: String,
    ): Boolean {
        val cleanHost = host.trim()
            .removePrefix("http://").removePrefix("https://").removePrefix("rtsp://")
            .substringBefore('/')
        val cleanUsername = username.trim()
        val cleanPassword = password.ifEmpty { dataStoreUseCase.getPreference(PreferenceKey.NvrPassword).first().orEmpty() }
        if (cleanHost.isEmpty() || cleanUsername.isEmpty() || cleanPassword.isEmpty()) return false

        dataStoreUseCase.setPreference(PreferenceKey.NvrHost, cleanHost)
        dataStoreUseCase.setPreference(PreferenceKey.NvrUsername, cleanUsername)
        dataStoreUseCase.setPreference(PreferenceKey.NvrPassword, cleanPassword)
        dataStoreUseCase.setPreference(PreferenceKey.NvrHttpPort, port(httpPort, NvrConnection.DEFAULT_HTTP_PORT))
        dataStoreUseCase.setPreference(PreferenceKey.NvrRtspPort, port(rtspPort, NvrConnection.DEFAULT_RTSP_PORT))
        return true
    }

    private fun port(text: String, default: Int): Int = text.trim().toIntOrNull()?.takeIf { it in 1..MAX_PORT } ?: default

    private fun rtspBase(c: NvrConnection) = "rtsp://${encode(c.username)}:${encode(c.password)}@${c.host}:${c.rtspPort}"

    /** The stream of channel 2 is 201 (main) or 202 (sub). */
    private fun trackId(channelId: Int, quality: StreamQuality) =
        channelId * TRACKS_PER_CHANNEL + if (quality == StreamQuality.Main) 1 else 2

    /** 20261126T083000Z */
    private fun rtspTime(epochMs: Long): String {
        val t = Instant.fromEpochMilliseconds(epochMs).toLocalDateTime(TimeZone.UTC)
        fun two(value: Int) = value.toString().padStart(2, '0')
        return "${t.year.toString().padStart(4, '0')}${two(t.month.ordinal + 1)}${two(t.day)}" +
            "T${two(t.hour)}${two(t.minute)}${two(t.second)}Z"
    }

    /** Percent-encoding for the account in the address, so that characters like @ or : in a password do not break it. */
    private fun encode(text: String): String = buildString {
        for (byte in text.encodeToByteArray()) {
            val code = byte.toInt() and BYTE_MASK
            val char = code.toChar()
            if (code < ASCII_LIMIT && (char.isLetterOrDigit() || char in UNRESERVED)) {
                append(char)
            } else {
                append('%').append(HEX[code shr 4]).append(HEX[code and NIBBLE_MASK])
            }
        }
    }

    private companion object {
        const val MAX_PORT = 65535
        const val TRACKS_PER_CHANNEL = 100
        const val BYTE_MASK = 0xFF
        const val NIBBLE_MASK = 0x0F
        const val ASCII_LIMIT = 128
        const val UNRESERVED = "-._~"
        const val HEX = "0123456789ABCDEF"
    }
}
