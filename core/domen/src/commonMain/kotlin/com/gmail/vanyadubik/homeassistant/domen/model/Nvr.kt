package com.gmail.vanyadubik.homeassistant.domen.model

/** A Hikvision recorder (NVR) in the local network. */
data class NvrConnection(
    val host: String,
    val username: String,
    val password: String,
    /** The port of the ISAPI web interface */
    val httpPort: Int = DEFAULT_HTTP_PORT,
    val rtspPort: Int = DEFAULT_RTSP_PORT,
) {
    companion object {
        const val DEFAULT_HTTP_PORT = 80
        const val DEFAULT_RTSP_PORT = 554
    }
}

/** A camera (channel) of the recorder; [id] is the number of the channel on the recorder, starting with 1. */
data class NvrChannel(val id: Int, val name: String)

/** The main stream has the full quality, the sub stream is small and suits previews. */
enum class StreamQuality { Main, Sub }

/** A piece of recorded video of one channel; times are epoch milliseconds. */
data class RecordingSegment(val channelId: Int, val startMs: Long, val endMs: Long)
