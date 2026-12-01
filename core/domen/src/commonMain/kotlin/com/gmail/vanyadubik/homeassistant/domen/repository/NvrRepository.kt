package com.gmail.vanyadubik.homeassistant.domen.repository

import com.gmail.vanyadubik.homeassistant.domen.model.NvrChannel
import com.gmail.vanyadubik.homeassistant.domen.model.NvrConnection
import com.gmail.vanyadubik.homeassistant.domen.model.RecordingSegment
import com.gmail.vanyadubik.homeassistant.domen.model.ResultState
import com.gmail.vanyadubik.homeassistant.domen.model.StreamQuality

interface NvrRepository {
    suspend fun getChannels(connection: NvrConnection): ResultState<List<NvrChannel>>

    /** The recorded segments of [channelId] that overlap the period from [fromMs] to [toMs] (epoch milliseconds). */
    suspend fun searchRecordings(
        connection: NvrConnection,
        channelId: Int,
        fromMs: Long,
        toMs: Long,
    ): ResultState<List<RecordingSegment>>

    /** A JPEG picture of the camera. */
    suspend fun getSnapshot(connection: NvrConnection, channelId: Int, quality: StreamQuality): ResultState<ByteArray>
}
