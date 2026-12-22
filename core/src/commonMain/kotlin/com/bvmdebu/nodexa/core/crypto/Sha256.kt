package com.bvmdebu.nodexa.core.crypto

/**
 * Pure-Kotlin SHA-256 (FIPS 180-4). Used as the primitive under PBKDF2.
 * Writes nothing platform-specific, so it runs on every target including wasm.
 */
internal object Sha256 {

    private val K = intArrayOf(
        0x428a2f98.toInt(), 0x71374491, 0xb5c0fbcf.toInt(), 0xe9b5dba5.toInt(),
        0x3956c25b, 0x59f111f1, 0x923f82a4.toInt(), 0xab1c5ed5.toInt(),
        0xd807aa98.toInt(), 0x12835b01, 0x243185be, 0x550c7dc3,
        0x72be5d74, 0x80deb1fe.toInt(), 0x9bdc06a7.toInt(), 0xc19bf174.toInt(),
        0xe49b69c1.toInt(), 0xefbe4786.toInt(), 0x0fc19dc6, 0x240ca1cc,
        0x2de92c6f, 0x4a7484aa, 0x5cb0a9dc, 0x76f988da,
        0x983e5152.toInt(), 0xa831c66d.toInt(), 0xb00327c8.toInt(), 0xbf597fc7.toInt(),
        0xc6e00bf3.toInt(), 0xd5a79147.toInt(), 0x06ca6351, 0x14292967,
        0x27b70a85, 0x2e1b2138, 0x4d2c6dfc, 0x53380d13,
        0x650a7354, 0x766a0abb, 0x81c2c92e.toInt(), 0x92722c85.toInt(),
        0xa2bfe8a1.toInt(), 0xa81a664b.toInt(), 0xc24b8b70.toInt(), 0xc76c51a3.toInt(),
        0xd192e819.toInt(), 0xd6990624.toInt(), 0xf40e3585.toInt(), 0x106aa070,
        0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5,
        0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f, 0x682e6ff3,
        0x748f82ee, 0x78a5636f, 0x84c87814.toInt(), 0x8cc70208.toInt(),
        0x90befffa.toInt(), 0xa4506ceb.toInt(), 0xbef9a3f7.toInt(), 0xc67178f2.toInt(),
    )

    private val H0 = intArrayOf(
        0x6a09e667, 0xbb67ae85.toInt(), 0x3c6ef372, 0xa54ff53a.toInt(),
        0x510e527f, 0x9b05688c.toInt(), 0x1f83d9ab.toInt(), 0x5be0cd19,
    )

    private val W = IntArray(64)

    /** Digest of [data]; padding state is local, so instances stay reusable. */
    fun digest(data: ByteArray, offset: Int, length: Int): ByteArray {
        var h0 = H0[0]; var h1 = H0[1]; var h2 = H0[2]; var h3 = H0[3]
        var h4 = H0[4]; var h5 = H0[5]; var h6 = H0[6]; var h7 = H0[7]

        val w = W
        val paddedLength = ((length + 9 + 63) / 64) * 64
        var i = 0
        while (i < paddedLength) {
            val block = ByteArray(64)
            val take = minOf(64, length - i)
            val copyFrom = offset + i
            if (take > 0) data.copyInto(block, 0, copyFrom, copyFrom + take)
            // Append the 0x80 byte then 64-bit big-endian bit length in the tail.
            val dataEnd = length - i
            if (dataEnd in 0..63) block[dataEnd] = 0x80.toByte()
            if (i + 64 == paddedLength) {
                val bits = length.toLong() * 8
                for (b in 0 until 8) {
                    block[56 + b] = ((bits ushr (56 - 8 * b)) and 0xFF).toByte()
                }
            }
            for (t in 0 until 16) {
                w[t] = ((block[4 * t].toInt() and 0xFF) shl 24) or
                    ((block[4 * t + 1].toInt() and 0xFF) shl 16) or
                    ((block[4 * t + 2].toInt() and 0xFF) shl 8) or
                    (block[4 * t + 3].toInt() and 0xFF)
            }
            for (t in 16 until 64) {
                val s0 = rotr(w[t - 15], 7) xor rotr(w[t - 15], 18) xor (w[t - 15] ushr 3)
                val s1 = rotr(w[t - 2], 17) xor rotr(w[t - 2], 19) xor (w[t - 2] ushr 10)
                w[t] = w[t - 16] + s0 + w[t - 7] + s1
            }
            var a = h0; var b = h1; var c = h2; var d = h3
            var e = h4; var f = h5; var g = h6; var hh = h7
            for (t in 0 until 64) {
                val S1 = rotr(e, 6) xor rotr(e, 11) xor rotr(e, 25)
                val ch = (e and f) xor (e.inv() and g)
                val t1 = hh + S1 + ch + K[t] + w[t]
                val S0 = rotr(a, 2) xor rotr(a, 13) xor rotr(a, 22)
                val maj = (a and b) xor (a and c) xor (b and c)
                val t2 = S0 + maj
                hh = g; g = f; f = e; e = d + t1
                d = c; c = b; b = a; a = t1 + t2
            }
            h0 += a; h1 += b; h2 += c; h3 += d
            h4 += e; h5 += f; h6 += g; h7 += hh
            i += 64
        }

        val out = ByteArray(32)
        val hs = intArrayOf(h0, h1, h2, h3, h4, h5, h6, h7)
        for (i2 in 0 until 8) {
            val v = hs[i2]
            for (b in 0 until 4) out[i2 * 4 + b] = ((v ushr (24 - 8 * b)) and 0xFF).toByte()
        }
        return out
    }

    private fun rotr(x: Int, n: Int): Int = (x ushr n) or (x shl (32 - n))
}