package com.gmail.vanyadubik.homeassistant.network.inverter

import io.ktor.network.selector.SelectorManager
import io.ktor.network.sockets.aSocket
import io.ktor.network.sockets.isClosed
import io.ktor.network.sockets.openReadChannel
import io.ktor.network.sockets.openWriteChannel
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.ByteWriteChannel
import io.ktor.utils.io.readFully
import io.ktor.utils.io.writeFully
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout

/**
 * Reads Modbus holding registers from a Deye inverter through its Wi-Fi data logger.
 * The logger listens on TCP port 8899 and wraps every Modbus RTU frame into a Solarman V5 frame.
 */
class SolarmanV5Client(
    private val host: String,
    private val port: Int,
    private val loggerSerial: Long,
    private val slaveId: Int,
) {
    private var sequence = 0

    /** Opens one connection, runs [block] with it and closes it again. */
    suspend fun <T> connect(block: suspend (Session) -> T): T {
        val selector = SelectorManager(Dispatchers.Default)
        try {
            val socket = withTimeout(CONNECT_TIMEOUT_MS) { aSocket(selector).tcp().connect(host, port) }
            try {
                return block(Session(socket.openReadChannel(), socket.openWriteChannel(autoFlush = true)))
            } finally {
                if (!socket.isClosed) socket.close()
            }
        } finally {
            selector.close()
        }
    }

    inner class Session(private val input: ByteReadChannel, private val output: ByteWriteChannel) {

        /** Returns [count] register values starting at [start]. */
        suspend fun readHoldingRegisters(start: Int, count: Int, attempts: Int = MAX_ATTEMPTS): IntArray {
            var lastAnswer = ""
            for (attempt in 1..attempts) {
                val seq = (++sequence) and 0xFFFF
                output.writeFully(buildRequest(seq, modbusReadRequest(start, count)))
                val modbus = awaitModbus(seq)
                if (modbus.size >= MODBUS_MIN_RESPONSE) return parseRegisters(modbus, count)
                // the logger is reachable but the inverter did not answer it, this is often temporary
                lastAnswer = lastPayloadHex
                if (attempt < attempts) delay(RETRY_DELAY_MS)
            }
            throw IllegalStateException(
                "The logger answered without data from the inverter after $attempts attempts (reply: $lastAnswer). " +
                    "Check the Modbus address of the inverter and that the register exists",
            )
        }

        /** Waits for the answer to [seq]; the Modbus part may be empty when the inverter did not answer the logger. */
        private suspend fun awaitModbus(seq: Int): ByteArray {
            while (true) {
                try {
                    return withTimeout(RESPONSE_TIMEOUT_MS) { readFrame(seq) } ?: continue
                } catch (e: TimeoutCancellationException) {
                    throw IllegalStateException("The logger did not answer in ${RESPONSE_TIMEOUT_MS / 1000} s. Check the logger serial number")
                }
            }
        }

        private var lastPayloadHex = ""

        /** Reads one V5 frame; returns the Modbus payload of the answer to [seq] or null for any other frame. */
        private suspend fun readFrame(seq: Int): ByteArray? {
            val header = ByteArray(HEADER_SIZE)
            input.readFully(header, 0, HEADER_SIZE)
            check(header[0] == START) { "Not a Solarman V5 frame" }
            val payloadLength = (header[1].toInt() and 0xFF) or ((header[2].toInt() and 0xFF) shl 8)
            val rest = ByteArray(payloadLength + TRAILER_SIZE)
            input.readFully(rest, 0, rest.size)
            val control = (header[3].toInt() and 0xFF) or ((header[4].toInt() and 0xFF) shl 8)
            val responseSeq = (header[5].toInt() and 0xFF) or ((header[6].toInt() and 0xFF) shl 8)
            if (control != CONTROL_RESPONSE || (responseSeq and 0xFF) != (seq and 0xFF)) return null
            lastPayloadHex = rest.take(payloadLength.coerceAtMost(MAX_HEX_BYTES)).joinToString(" ") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') }
            return if (payloadLength > RESPONSE_PAYLOAD_OFFSET) rest.copyOfRange(RESPONSE_PAYLOAD_OFFSET, payloadLength) else ByteArray(0)
        }
    }

    private fun buildRequest(seq: Int, modbus: ByteArray): ByteArray {
        val payloadLength = REQUEST_PAYLOAD_OVERHEAD + modbus.size
        val frame = ByteArray(HEADER_SIZE + payloadLength + TRAILER_SIZE)
        frame[0] = START
        frame[1] = payloadLength.toByte()
        frame[2] = (payloadLength shr 8).toByte()
        frame[3] = (CONTROL_REQUEST and 0xFF).toByte()
        frame[4] = (CONTROL_REQUEST shr 8).toByte()
        frame[5] = seq.toByte()
        frame[6] = (seq shr 8).toByte()
        for (i in 0 until 4) frame[7 + i] = (loggerSerial shr (8 * i)).toByte()
        frame[HEADER_SIZE] = FRAME_TYPE_REQUEST
        // sensor type, total working time, power on time and offset time stay zero
        modbus.copyInto(frame, HEADER_SIZE + REQUEST_PAYLOAD_OVERHEAD)
        var checksum = 0
        for (i in 1 until frame.size - TRAILER_SIZE) checksum += frame[i].toInt() and 0xFF
        frame[frame.size - 2] = checksum.toByte()
        frame[frame.size - 1] = END
        return frame
    }

    private fun modbusReadRequest(start: Int, count: Int): ByteArray {
        val body = byteArrayOf(
            slaveId.toByte(), FUNCTION_READ_HOLDING.toByte(),
            (start shr 8).toByte(), start.toByte(),
            (count shr 8).toByte(), count.toByte(),
        )
        val crc = crc16(body)
        return body + byteArrayOf(crc.toByte(), (crc shr 8).toByte())
    }

    private fun parseRegisters(modbus: ByteArray, count: Int): IntArray {
        check(modbus.size >= MODBUS_MIN_RESPONSE) { "Short Modbus response" }
        val function = modbus[1].toInt() and 0xFF
        check(function == FUNCTION_READ_HOLDING) { "Modbus error 0x${function.toString(16)}" }
        val byteCount = modbus[2].toInt() and 0xFF
        check(byteCount == count * 2 && modbus.size >= 3 + byteCount) { "Unexpected register count" }
        return IntArray(count) { i ->
            ((modbus[3 + i * 2].toInt() and 0xFF) shl 8) or (modbus[4 + i * 2].toInt() and 0xFF)
        }
    }

    private fun crc16(data: ByteArray): Int {
        var crc = 0xFFFF
        for (byte in data) {
            crc = crc xor (byte.toInt() and 0xFF)
            repeat(8) { crc = if (crc and 1 != 0) (crc shr 1) xor 0xA001 else crc shr 1 }
        }
        return crc
    }

    private companion object {
        const val CONNECT_TIMEOUT_MS = 4_000L
        const val RESPONSE_TIMEOUT_MS = 5_000L
        const val START: Byte = 0xA5.toByte()
        const val END: Byte = 0x15
        const val HEADER_SIZE = 11
        const val TRAILER_SIZE = 2
        const val CONTROL_REQUEST = 0x4510
        const val CONTROL_RESPONSE = 0x1510
        const val FRAME_TYPE_REQUEST: Byte = 0x02
        /** frame type + sensor type + total working, power on and offset time */
        const val REQUEST_PAYLOAD_OVERHEAD = 15
        /** frame type + status + total working, power on and offset time */
        const val RESPONSE_PAYLOAD_OFFSET = 14
        const val FUNCTION_READ_HOLDING = 0x03
        const val MODBUS_MIN_RESPONSE = 5
        const val MAX_ATTEMPTS = 5
        const val RETRY_DELAY_MS = 1_000L
        const val MAX_HEX_BYTES = 40
    }
}
