package com.gmail.vanyadubik.homeassistant.network.smartdevice

import com.gmail.vanyadubik.homeassistant.common.logger.LogE
import com.gmail.vanyadubik.homeassistant.common.logger.LogI
import com.gmail.vanyadubik.homeassistant.domen.model.ErrorCode
import com.gmail.vanyadubik.homeassistant.network.ApiException
import com.gmail.vanyadubik.homeassistant.domen.model.DiscoveredSmartDevice
import io.ktor.network.selector.SelectorManager
import io.ktor.network.sockets.Datagram
import io.ktor.network.sockets.InetSocketAddress
import io.ktor.network.sockets.aSocket
import io.ktor.network.sockets.isClosed
import io.ktor.network.sockets.openReadChannel
import io.ktor.network.sockets.openWriteChannel
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.ByteWriteChannel
import io.ktor.utils.io.core.buildPacket
import io.ktor.utils.io.core.readText
import io.ktor.utils.io.core.writeText
import io.ktor.utils.io.readUTF8Line
import io.ktor.utils.io.writeStringUtf8
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Clock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/**
 * Talks to a CozyLife smart plug in the local network. The plug listens on TCP port 5555 and every message
 * is one JSON object ended with CRLF: `{"pv":0,"cmd":N,"sn":"…","msg":{…}}`; the answer has the same `cmd` and `sn`
 * and `"res":0` when it is fine. cmd 0 is the device info, 2 the query of the state, 3 the change of the state.
 * The protocol is taken from the open source integration of CozyLife for Home Assistant and is not verified
 * on a real BSD33 plug.
 */
class CozyLifeClient(private val json: Json) {
    private var sequence = 0L

    /** The state of the switch and the id of the device. */
    suspend fun readSwitch(host: String): Pair<Boolean, String> = connect(host) { session ->
        // the id is only for the log, some plugs answer the info command with an error
        val deviceId = try {
            session.request(CMD_INFO, buildJsonObject {}).msg["did"]?.jsonPrimitive?.contentOrNull.orEmpty()
        } catch (e: ApiException) {
            LogI(TAG, "device info is not available: ${e.message}")
            ""
        }
        val state = session.request(CMD_QUERY, buildJsonObject { put("attr", JsonArray(listOf(JsonPrimitive(0)))) })
        val data = state.msg["data"]?.jsonObject ?: throw badReply("no data in the state")
        val value = data[SWITCH]?.jsonPrimitive?.intOrNull ?: throw badReply("no switch value in the state")
        (value != 0) to deviceId
    }

    /**
     * Asks the local network which CozyLife devices are there: the info command is broadcast to UDP port 6095 and every
     * device answers with its id and address (`msg.did`, `msg.ip`). It listens for [DISCOVERY_MS] and sends the question
     * a few times, as UDP loses packets.
     */
    suspend fun discover(): List<DiscoveredSmartDevice> {
        val found = LinkedHashMap<String, DiscoveredSmartDevice>()
        val selector = SelectorManager(Dispatchers.Default)
        try {
            val socket = aSocket(selector).udp().bind(InetSocketAddress("0.0.0.0", 0)) { broadcast = true }
            try {
                val target = InetSocketAddress(BROADCAST_ADDRESS, UDP_PORT)
                withTimeoutOrNull(DISCOVERY_MS) {
                    coroutineScope {
                        launch {
                            repeat(DISCOVERY_SENDS) {
                                sequence = maxOf(Clock.System.now().toEpochMilliseconds(), sequence + 1)
                                val text = """{"cmd":0,"pv":0,"sn":"$sequence","msg":{}}""" + "\r\n"
                                LogI(TAG, "broadcast -> $text")
                                socket.send(Datagram(buildPacket { writeText(text) }, target))
                                delay(DISCOVERY_SEND_INTERVAL_MS)
                            }
                        }
                        while (true) {
                            val datagram = socket.receive()
                            val line = datagram.packet.readText().substringBefore("\r\n")
                            LogI(TAG, "broadcast <- ${datagram.address}: $line")
                            val msg = runCatching { json.parseToJsonElement(line).jsonObject["msg"]?.jsonObject }.getOrNull() ?: continue
                            val deviceId = msg["did"]?.jsonPrimitive?.contentOrNull.orEmpty()
                            // the address the device says, or the one the answer came from
                            val host = msg["ip"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                                ?: (datagram.address as? InetSocketAddress)?.hostname
                                ?: continue
                            if (host !in found) found[host] = DiscoveredSmartDevice(host = host, deviceId = deviceId)
                        }
                    }
                }
            } finally {
                if (!socket.isClosed) socket.close()
            }
        } finally {
            selector.close()
        }
        LogI(TAG, "found ${found.size} device(s): ${found.keys}")
        return found.values.toList()
    }

    suspend fun writeSwitch(host: String, on: Boolean) {
        connect(host) { session ->
            val value = if (on) VALUE_ON else VALUE_OFF
            val answer = session.request(
                CMD_SET,
                buildJsonObject {
                    put("attr", JsonArray(listOf(JsonPrimitive(SWITCH.toInt()))))
                    put("data", buildJsonObject { put(SWITCH, value) })
                },
            )
            val echoed = answer.msg["data"]?.jsonObject?.get(SWITCH)?.jsonPrimitive?.intOrNull
            if (echoed != null && (echoed != 0) != on) throw badReply("the plug did not take the command")
        }
    }

    private class Reply(val msg: JsonObject)

    private inner class Session(private val input: ByteReadChannel, private val output: ByteWriteChannel) {
        /** Sends one command and waits for the answer to it; messages the plug pushes by itself (cmd 10) are skipped. */
        suspend fun request(cmd: Int, msg: JsonObject): Reply {
            // like the app of the plug: the time in milliseconds, never repeated or going back
            sequence = maxOf(Clock.System.now().toEpochMilliseconds(), sequence + 1)
            val sn = sequence.toString()
            val message = buildJsonObject {
                put("pv", 0)
                put("cmd", cmd)
                put("sn", sn)
                put("msg", msg)
            }
            val text = json.encodeToString(JsonObject.serializer(), message)
            LogI(TAG, "-> $text")
            output.writeStringUtf8(text + "\r\n")
            output.flush()
            while (true) {
                val line = try {
                    withTimeout(RESPONSE_TIMEOUT_MS) { input.readUTF8Line() }
                } catch (e: TimeoutCancellationException) {
                    throw ApiException(message = "The plug did not answer in ${RESPONSE_TIMEOUT_MS / 1000} s", code = ErrorCode.SmartDeviceTimeout)
                } ?: throw badReply("the connection was closed")
                LogI(TAG, "<- $line")
                if (line.isBlank()) continue
                val answer = runCatching { json.parseToJsonElement(line).jsonObject }.getOrNull() ?: continue
                if (answer["cmd"]?.jsonPrimitive?.intOrNull != cmd || answer["sn"]?.jsonPrimitive?.contentOrNull != sn) continue
                if (answer["res"]?.jsonPrimitive?.int != 0) throw badReply("the plug answered with an error: $line")
                return Reply(answer["msg"]?.jsonObject ?: JsonObject(emptyMap()))
            }
        }
    }

    private suspend fun <T> connect(host: String, block: suspend (Session) -> T): T {
        val selector = SelectorManager(Dispatchers.Default)
        try {
            LogI(TAG, "connecting to $host:$PORT")
            val socket = try {
                withTimeout(CONNECT_TIMEOUT_MS) { aSocket(selector).tcp().connect(host, PORT) }
            } catch (e: TimeoutCancellationException) {
                LogE(TAG, "connect to $host:$PORT timed out", e)
                throw ApiException(message = "The plug did not answer in ${CONNECT_TIMEOUT_MS / 1000} s", code = ErrorCode.SmartDeviceTimeout)
            }
            catch (e: Exception) {
                LogE(TAG, "connect to $host:$PORT failed: ${e::class.simpleName}: ${e.message}", e)
                throw e
            }
            LogI(TAG, "connected to $host:$PORT")
            try {
                return block(Session(socket.openReadChannel(), socket.openWriteChannel(autoFlush = true)))
            } finally {
                if (!socket.isClosed) socket.close()
            }
        } finally {
            selector.close()
        }
    }

    private fun badReply(reason: String) = ApiException(message = "Unexpected answer of the plug: $reason", code = ErrorCode.SmartDeviceBadReply)

    private companion object {
        const val TAG = "CozyLife"
        const val PORT = 5555
        const val UDP_PORT = 6095
        const val BROADCAST_ADDRESS = "255.255.255.255"
        const val DISCOVERY_MS = 5_000L
        const val DISCOVERY_SENDS = 3
        const val DISCOVERY_SEND_INTERVAL_MS = 1_500L
        const val CONNECT_TIMEOUT_MS = 4_000L
        const val RESPONSE_TIMEOUT_MS = 4_000L
        const val CMD_INFO = 0
        const val CMD_QUERY = 2
        const val CMD_SET = 3
        /** The data point of the switch; 255 turns it on, 0 off */
        const val SWITCH = "1"
        const val VALUE_ON = 255
        const val VALUE_OFF = 0
    }
}
