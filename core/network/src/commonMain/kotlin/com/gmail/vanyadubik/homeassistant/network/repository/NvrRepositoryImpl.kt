package com.gmail.vanyadubik.homeassistant.network.repository

import com.gmail.vanyadubik.homeassistant.domen.model.NvrChannel
import com.gmail.vanyadubik.homeassistant.domen.model.NvrConnection
import com.gmail.vanyadubik.homeassistant.domen.model.RecordingSegment
import com.gmail.vanyadubik.homeassistant.domen.model.ResultState
import com.gmail.vanyadubik.homeassistant.domen.model.StreamQuality
import com.gmail.vanyadubik.homeassistant.domen.repository.NvrRepository
import com.gmail.vanyadubik.homeassistant.network.apiCall
import com.gmail.vanyadubik.homeassistant.network.nvr.HikvisionIsapiClient

class NvrRepositoryImpl(private val client: HikvisionIsapiClient) : NvrRepository {

    override suspend fun getChannels(connection: NvrConnection): ResultState<List<NvrChannel>> =
        apiCall { client.channels(connection) }

    override suspend fun searchRecordings(
        connection: NvrConnection,
        channelId: Int,
        fromMs: Long,
        toMs: Long,
    ): ResultState<List<RecordingSegment>> = apiCall { client.recordings(connection, channelId, fromMs, toMs) }

    override suspend fun getSnapshot(
        connection: NvrConnection,
        channelId: Int,
        quality: StreamQuality,
    ): ResultState<ByteArray> = apiCall { client.snapshot(connection, channelId, quality) }
}
