package com.gmail.vanyadubik.homeassistant.network.nvr

import com.gmail.vanyadubik.homeassistant.domen.model.ErrorCode
import com.gmail.vanyadubik.homeassistant.domen.model.NvrChannel
import com.gmail.vanyadubik.homeassistant.domen.model.NvrConnection
import com.gmail.vanyadubik.homeassistant.domen.model.RecordingSegment
import com.gmail.vanyadubik.homeassistant.domen.model.StreamQuality
import com.gmail.vanyadubik.homeassistant.network.ApiException
import io.ktor.client.HttpClient
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BasicAuthCredentials
import io.ktor.client.plugins.auth.providers.DigestAuthCredentials
import io.ktor.client.plugins.auth.providers.basic
import io.ktor.client.plugins.auth.providers.digest
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.content.TextContent
import io.ktor.http.isSuccess
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * ISAPI, the HTTP interface of Hikvision recorders (digest or basic authorization):
 * the list of the cameras, the search of the recordings and the pictures of the cameras.
 * The live video and the playback are RTSP and are played by the app directly.
 */
@OptIn(ExperimentalTime::class)
class HikvisionIsapiClient(private val httpClient: HttpClient) {

    private val mutex = Mutex()
    private var cached: Pair<String, HttpClient>? = null

    /** The dialect of the search request that the recorder accepted last time (see [searchRequest]). */
    private var searchVariant = 0

    /** The client that answers the authorization challenge of the recorder with the account of [connection]. */
    private suspend fun client(connection: NvrConnection): HttpClient = mutex.withLock {
        val key = "${connection.username}@${connection.host}:${connection.httpPort}|${connection.password}"
        cached?.takeIf { it.first == key }?.second ?: run {
            // closing a derived client does not close the shared engine
            cached?.second?.close()
            httpClient.config {
                install(Auth) {
                    digest { credentials { DigestAuthCredentials(connection.username, connection.password) } }
                    basic { credentials { BasicAuthCredentials(connection.username, connection.password) } }
                }
            }.also { cached = key to it }
        }
    }

    private suspend fun get(connection: NvrConnection, path: String): HttpResponse =
        client(connection).get("http://${connection.host}:${connection.httpPort}$path") {
            header(HttpHeaders.Accept, "*/*")
        }

    /** Throws [ApiException] unless the answer is a success; the message has the reason the recorder gave, if any. */
    private suspend fun HttpResponse.ensureOk() {
        if (status.value == HTTP_UNAUTHORIZED) {
            throw ApiException(message = "The recorder refused the user name or the password", code = ErrorCode.NvrWrongCredentials)
        }
        if (status.isSuccess()) return
        // the recorder explains an error in the XML body: <statusString>Invalid Operation</statusString><subStatusCode>badXmlContent</subStatusCode>
        val reason = runCatching { bodyAsText() }.getOrNull()?.let { body ->
            listOfNotNull(tag(body, "statusString"), tag(body, "subStatusCode"), tag(body, "errorMsg")).joinToString(": ")
        }?.takeIf { it.isNotEmpty() }
        throw ApiException(
            message = "The recorder answered HTTP ${status.value}" + (reason?.let { " ($it)" } ?: ""),
            code = ErrorCode.NvrHttpError,
            args = listOfNotNull(status.value.toString(), reason),
        )
    }

    suspend fun channels(connection: NvrConnection): List<NvrChannel> {
        // IP cameras added to the recorder; a recorder of analog cameras does not have this resource
        val proxied = get(connection, "/ISAPI/ContentMgmt/InputProxy/channels")
        if (proxied.status.value == HTTP_UNAUTHORIZED) proxied.ensureOk()
        if (proxied.status.isSuccess()) {
            val channels = blocks(proxied.bodyAsText(), "InputProxyChannel").mapNotNull { block ->
                val id = tag(block, "id")?.toIntOrNull() ?: return@mapNotNull null
                // an unnamed camera gets its name from the screen, in the language of the user
                NvrChannel(id, tag(block, "name")?.unescapeXml().orEmpty())
            }
            if (channels.isNotEmpty()) return channels.sortedBy { it.id }
        }

        // the streams of the recorder: 101, 102 are the main and the sub stream of channel 1, 201, 202 of channel 2, ...
        val streaming = get(connection, "/ISAPI/Streaming/channels")
        streaming.ensureOk()
        return blocks(streaming.bodyAsText(), "StreamingChannel").mapNotNull { block ->
            val streamId = tag(block, "id")?.toIntOrNull() ?: return@mapNotNull null
            if (streamId % TRACKS_PER_CHANNEL != MAIN_STREAM) return@mapNotNull null
            val id = streamId / TRACKS_PER_CHANNEL
            NvrChannel(id, tag(block, "channelName")?.unescapeXml().orEmpty())
        }.distinctBy { it.id }.sortedBy { it.id }
    }

    suspend fun recordings(connection: NvrConnection, channelId: Int, fromMs: Long, toMs: Long): List<RecordingSegment> {
        val from = Instant.fromEpochMilliseconds(fromMs).toString()
        val to = Instant.fromEpochMilliseconds(toMs).toString()
        val segments = mutableListOf<RecordingSegment>()
        var position = 0
        while (position < MAX_RESULTS) {
            val text = searchPage(connection, channelId, from, to, position)
            val items = blocks(text, "searchMatchItem")
            items.forEach { item ->
                val start = tag(item, "startTime")?.let(::parseTime)
                val end = tag(item, "endTime")?.let(::parseTime)
                if (start != null && end != null && end > start) segments += RecordingSegment(channelId, start, end)
            }
            position += items.size
            if (items.isEmpty() || tag(text, "responseStatusStrg") != "MORE") break
        }
        return segments.sortedBy { it.startMs }
    }

    /**
     * One page of the search. Firmwares differ in what they accept, so when the recorder answers 400 the next
     * dialect of the request is tried, and the one that works is remembered.
     */
    private suspend fun searchPage(connection: NvrConnection, channelId: Int, from: String, to: String, position: Int): String {
        var variant = searchVariant
        while (true) {
            val request = searchRequest(variant, channelId * TRACKS_PER_CHANNEL + MAIN_STREAM, from, to, position)
            val response = client(connection).post("http://${connection.host}:${connection.httpPort}/ISAPI/ContentMgmt/search") {
                header(HttpHeaders.Accept, "*/*")
                setBody(TextContent(request, ContentType.Application.Xml))
            }
            if (response.status.value == HTTP_BAD_REQUEST && variant < SEARCH_VARIANTS - 1) {
                variant++
                continue
            }
            response.ensureOk()
            searchVariant = variant
            return response.bodyAsText()
        }
    }

    /** Variant 0 asks for the video records, 1 for every kind of record, 2 leaves the kind out. */
    private fun searchRequest(variant: Int, trackId: Int, from: String, to: String, position: Int): String {
        val metadata = when (variant) {
            0 -> "<metadataList><metadataDescriptor>//recordType.meta.hikvision.com/video</metadataDescriptor></metadataList>"
            1 -> "<metadataList><metadataDescriptor>//recordType.meta.hikvision.com/dataType</metadataDescriptor></metadataList>"
            else -> ""
        }
        return """<?xml version="1.0" encoding="utf-8"?>
<CMSearchDescription>
<searchID>C7B1F3A0-5C1E-4D5B-9E27-000000000001</searchID>
<trackList><trackID>$trackId</trackID></trackList>
<timeSpanList><timeSpan><startTime>$from</startTime><endTime>$to</endTime></timeSpan></timeSpanList>
<maxResults>$PAGE_SIZE</maxResults>
<searchResultPostion>$position</searchResultPostion>
$metadata
</CMSearchDescription>"""
    }

    /** A picture of the camera; the sub stream gives a smaller one and some recorders only have the main stream. */
    suspend fun snapshot(connection: NvrConnection, channelId: Int, quality: StreamQuality): ByteArray {
        val streams = if (quality == StreamQuality.Sub) listOf(SUB_STREAM, MAIN_STREAM) else listOf(MAIN_STREAM)
        for (stream in streams) {
            val response = get(connection, "/ISAPI/Streaming/channels/${channelId * TRACKS_PER_CHANNEL + stream}/picture")
            if (response.status.value == HTTP_UNAUTHORIZED) response.ensureOk()
            if (!response.status.isSuccess()) continue
            val bytes = response.bodyAsBytes()
            if (bytes.size > MIN_PICTURE_BYTES) return bytes
        }
        throw ApiException(
            message = "The recorder gave no picture of camera $channelId",
            code = ErrorCode.NvrNoPicture,
            args = listOf(channelId.toString()),
        )
    }

    /** `2026-11-26T08:00:00Z`; a time without a zone is taken as UTC. */
    private fun parseTime(text: String): Long? =
        runCatching { Instant.parse(text) }.recoverCatching { Instant.parse(text + "Z") }.getOrNull()?.toEpochMilliseconds()

    private fun blocks(xml: String, tag: String): List<String> =
        Regex("<$tag(?:\\s[^>]*)?>([\\s\\S]*?)</$tag>").findAll(xml).map { it.groupValues[1] }.toList()

    private fun tag(xml: String, name: String): String? =
        Regex("<$name(?:\\s[^>]*)?>([\\s\\S]*?)</$name>").find(xml)?.groupValues?.get(1)?.trim()

    private fun String.unescapeXml(): String =
        replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&apos;", "'").replace("&amp;", "&")

    private companion object {
        const val HTTP_UNAUTHORIZED = 401
        const val HTTP_BAD_REQUEST = 400
        const val TRACKS_PER_CHANNEL = 100
        const val MAIN_STREAM = 1
        const val SUB_STREAM = 2
        const val SEARCH_VARIANTS = 3

        // some firmwares reject a larger page
        const val PAGE_SIZE = 40
        const val MAX_RESULTS = 1000
        const val MIN_PICTURE_BYTES = 100
    }
}
