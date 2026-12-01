@file:OptIn(ExperimentalUnsignedTypes::class)

package com.gmail.vanyadubik.homeassistant.common.utils

private val K = uintArrayOf(
    0x428a2f98u, 0x71374491u, 0xb5c0fbcfu, 0xe9b5dba5u, 0x3956c25bu, 0x59f111f1u, 0x923f82a4u, 0xab1c5ed5u,
    0xd807aa98u, 0x12835b01u, 0x243185beu, 0x550c7dc3u, 0x72be5d74u, 0x80deb1feu, 0x9bdc06a7u, 0xc19bf174u,
    0xe49b69c1u, 0xefbe4786u, 0x0fc19dc6u, 0x240ca1ccu, 0x2de92c6fu, 0x4a7484aau, 0x5cb0a9dcu, 0x76f988dau,
    0x983e5152u, 0xa831c66du, 0xb00327c8u, 0xbf597fc7u, 0xc6e00bf3u, 0xd5a79147u, 0x06ca6351u, 0x14292967u,
    0x27b70a85u, 0x2e1b2138u, 0x4d2c6dfcu, 0x53380d13u, 0x650a7354u, 0x766a0abbu, 0x81c2c92eu, 0x92722c85u,
    0xa2bfe8a1u, 0xa81a664bu, 0xc24b8b70u, 0xc76c51a3u, 0xd192e819u, 0xd6990624u, 0xf40e3585u, 0x106aa070u,
    0x19a4c116u, 0x1e376c08u, 0x2748774cu, 0x34b0bcb5u, 0x391c0cb3u, 0x4ed8aa4au, 0x5b9cca4fu, 0x682e6ff3u,
    0x748f82eeu, 0x78a5636fu, 0x84c87814u, 0x8cc70208u, 0x90befffau, 0xa4506cebu, 0xbef9a3f7u, 0xc67178f2u,
)

private fun UInt.rotr(bits: Int): UInt = (this shr bits) or (this shl (32 - bits))

/** Lowercase hex SHA-256 of the UTF-8 bytes of [text]. */
fun sha256Hex(text: String): String = sha256Bytes(text.encodeToByteArray()).joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') }

fun sha256Bytes(bytes: ByteArray): ByteArray {
    val bitLength = bytes.size.toLong() * 8
    val paddedLength = ((bytes.size + 8) / 64 + 1) * 64
    val data = ByteArray(paddedLength)
    bytes.copyInto(data)
    data[bytes.size] = 0x80.toByte()
    for (i in 0 until 8) data[paddedLength - 1 - i] = (bitLength ushr (8 * i)).toByte()

    val hash = uintArrayOf(
        0x6a09e667u, 0xbb67ae85u, 0x3c6ef372u, 0xa54ff53au, 0x510e527fu, 0x9b05688cu, 0x1f83d9abu, 0x5be0cd19u,
    )
    val w = UIntArray(64)
    for (chunk in 0 until paddedLength step 64) {
        for (i in 0 until 16) {
            val o = chunk + i * 4
            w[i] = ((data[o].toUInt() and 0xFFu) shl 24) or ((data[o + 1].toUInt() and 0xFFu) shl 16) or
                ((data[o + 2].toUInt() and 0xFFu) shl 8) or (data[o + 3].toUInt() and 0xFFu)
        }
        for (i in 16 until 64) {
            val s0 = w[i - 15].rotr(7) xor w[i - 15].rotr(18) xor (w[i - 15] shr 3)
            val s1 = w[i - 2].rotr(17) xor w[i - 2].rotr(19) xor (w[i - 2] shr 10)
            w[i] = w[i - 16] + s0 + w[i - 7] + s1
        }
        var a = hash[0]; var b = hash[1]; var c = hash[2]; var d = hash[3]
        var e = hash[4]; var f = hash[5]; var g = hash[6]; var h = hash[7]
        for (i in 0 until 64) {
            val s1 = e.rotr(6) xor e.rotr(11) xor e.rotr(25)
            val ch = (e and f) xor (e.inv() and g)
            val t1 = h + s1 + ch + K[i] + w[i]
            val s0 = a.rotr(2) xor a.rotr(13) xor a.rotr(22)
            val maj = (a and b) xor (a and c) xor (b and c)
            val t2 = s0 + maj
            h = g; g = f; f = e; e = d + t1; d = c; c = b; b = a; a = t1 + t2
        }
        hash[0] += a; hash[1] += b; hash[2] += c; hash[3] += d
        hash[4] += e; hash[5] += f; hash[6] += g; hash[7] += h
    }
    val result = ByteArray(32)
    for (i in 0 until 8) {
        val valU = hash[i]
        result[i * 4] = (valU shr 24).toByte()
        result[i * 4 + 1] = (valU shr 16).toByte()
        result[i * 4 + 2] = (valU shr 8).toByte()
        result[i * 4 + 3] = valU.toByte()
    }
    return result
}

fun hmacSha256Hex(key: String, message: String): String {
    var keyBytes = key.encodeToByteArray()
    if (keyBytes.size > 64) {
        keyBytes = sha256Bytes(keyBytes)
    }
    val kPad = ByteArray(64)
    keyBytes.copyInto(kPad)

    val oKeyPad = ByteArray(64) { i -> (kPad[i].toInt() xor 0x5c).toByte() }
    val iKeyPad = ByteArray(64) { i -> (kPad[i].toInt() xor 0x36).toByte() }

    val innerHash = sha256Bytes(iKeyPad + message.encodeToByteArray())
    val outerHash = sha256Bytes(oKeyPad + innerHash)

    return outerHash.joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') }
}
