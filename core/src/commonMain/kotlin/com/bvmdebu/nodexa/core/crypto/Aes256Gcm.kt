package com.bvmdebu.nodexa.core.crypto

/**
 * Pure-Kotlin AES-256-GCM (NIST SP 800-38D). Only the AES encryption half is
 * implemented, which is all GCM needs; the 128-bit tag authenticates the
 * ciphertext. Shared by every target so the encrypted-storage format is
 * identical on Android, Desktop and the wasm preview.
 */
internal object Aes256Gcm {

    private val sbox = IntArray(256)
    private val rcon = intArrayOf(0x01, 0x02, 0x04, 0x08, 0x10, 0x20, 0x40)

    init {
        // exp/log tables in GF(2^8) built with generator 3 (0x02 has order 51,
        // not 255, so it cannot span the multiplicative group).
        val exp = IntArray(512)
        exp[0] = 1
        for (i in 1 until 512) {
            val prev = exp[i - 1]
            // multiply by 3: xtime(prev) xor prev
            val doubled = (((prev shl 1) and 0xFF) xor (if (prev and 0x80 != 0) 0x1b else 0)) and 0xFF
            exp[i] = doubled xor prev
        }
        val log = IntArray(256)
        for (i in 0 until 255) log[exp[i]] = i
        for (i in 0 until 256) {
            val inv = if (i == 0) 0 else exp[255 - log[i]]
            var b = inv
            var v = b
            repeat(4) {
                b = (((b shl 1) or (b ushr 7)) and 0xFF)
                v = v xor b
            }
            sbox[i] = v xor 0x63
        }
    }

    private fun xtime(a: Int): Int = (((a shl 1) and 0xFF) xor (if (a and 0x80 != 0) 0x1b else 0))

    /** Builds the 60-word round key schedule for a 256-bit key. */
    private fun expandKey(key: ByteArray): IntArray {
        val words = IntArray(60)
        val nk = 8
        fun word(bytes: ByteArray, i: Int): Int =
            ((bytes[i].toInt() and 0xFF) shl 24) or
                ((bytes[i + 1].toInt() and 0xFF) shl 16) or
                ((bytes[i + 2].toInt() and 0xFF) shl 8) or
                (bytes[i + 3].toInt() and 0xFF)

        fun subWord(w: Int): Int =
            (sbox[(w ushr 24) and 0xFF] shl 24) or
                (sbox[(w ushr 16) and 0xFF] shl 16) or
                (sbox[(w ushr 8) and 0xFF] shl 8) or
                sbox[w and 0xFF]

        for (i in 0 until nk) words[i] = word(key, 4 * i)
        for (i in nk until 60) {
            var t = words[i - 1]
            if (i % nk == 0) {
                t = (t shl 8) or (t ushr 24) // RotWord
                t = subWord(t) xor (rcon[i / nk - 1] shl 24)
            } else if (i % nk == 4) {
                t = subWord(t)
            }
            words[i] = words[i - nk] xor t
        }
        return words
    }

    private fun addRoundKey(words: IntArray, state: IntArray, round: Int) {
        for (c in 0 until 4) {
            for (r in 0 until 4) {
                state[4 * c + r] =
                    state[4 * c + r] xor ((words[round * 4 + c] ushr (24 - 8 * r)) and 0xFF)
            }
        }
    }

    private fun subBytes(state: IntArray) {
        for (i in 0 until 16) state[i] = sbox[state[i]]
    }

    private fun shiftRows(state: IntArray) {
        val row = IntArray(4)
        for (r in 1 until 4) {
            for (c in 0 until 4) row[c] = state[4 * c + r]
            for (c in 0 until 4) state[4 * c + r] = row[(c + r) % 4]
        }
    }

    private fun mixColumns(state: IntArray) {
        for (c in 0 until 4) {
            val a0 = state[4 * c]
            val a1 = state[4 * c + 1]
            val a2 = state[4 * c + 2]
            val a3 = state[4 * c + 3]
            state[4 * c] = xtime(a0) xor (xtime(a1) xor a1) xor a2 xor a3
            state[4 * c + 1] = a0 xor xtime(a1) xor (xtime(a2) xor a2) xor a3
            state[4 * c + 2] = a0 xor a1 xor xtime(a2) xor (xtime(a3) xor a3)
            state[4 * c + 3] = (xtime(a0) xor a0) xor a1 xor a2 xor xtime(a3)
        }
    }

    private fun encryptBlock(words: IntArray, input: ByteArray, inOff: Int, out: ByteArray, outOff: Int) {
        val state = IntArray(16)
        for (i in 0 until 16) state[i] = input[inOff + i].toInt() and 0xFF
        addRoundKey(words, state, 0)
        for (round in 1 until 14) {
            subBytes(state)
            shiftRows(state)
            mixColumns(state)
            addRoundKey(words, state, round)
        }
        subBytes(state)
        shiftRows(state)
        addRoundKey(words, state, 14)
        for (i in 0 until 16) out[outOff + i] = state[i].toByte()
    }

    // ---- GCM helpers ----

    private fun readLong(b: ByteArray, off: Int): Long {
        var v = 0L
        for (i in 0 until 8) v = (v shl 8) or (b[off + i].toLong() and 0xFF)
        return v
    }

    private fun writeLong(b: ByteArray, off: Int, v: Long) {
        for (i in 0 until 8) b[off + i] = ((v ushr (56 - 8 * i)) and 0xFF).toByte()
    }

    /** x * h in GF(2^128); all three arrays are 16 bytes. */
    private fun gcmMul(x: ByteArray, h: ByteArray, out: ByteArray) {
        var v0 = readLong(h, 0)
        var v1 = readLong(h, 8)
        var r0 = 0L
        var r1 = 0L
        for (i in 0 until 16) {
            val byte = x[i].toInt() and 0xFF
            for (b in 7 downTo 0) {
                if ((byte ushr b) and 1 != 0) {
                    r0 = r0 xor v0
                    r1 = r1 xor v1
                }
                val lsb = v1 and 1L
                v1 = (v1 ushr 1) or ((v0 and 1L) shl 63)
                v0 = v0 ushr 1
                if (lsb != 0L) v0 = v0 xor 0xE100000000000000UL.toLong()
            }
        }
        writeLong(out, 0, r0)
        writeLong(out, 8, r1)
    }

    private fun ghash(aad: ByteArray, ciphertext: ByteArray, h: ByteArray, out: ByteArray) {
        val y = ByteArray(16)
        val block = ByteArray(16)
        fun absorb(data: ByteArray) {
            var i = 0
            while (i < data.size) {
                for (k in block.indices) block[k] = 0
                val take = minOf(16, data.size - i)
                data.copyInto(block, 0, i, i + take)
                for (k in 0 until 16) y[k] = ((y[k].toInt() xor block[k].toInt())).toByte()
                gcmMul(y, h, y)
                i += take
            }
        }
        absorb(aad)
        absorb(ciphertext)
        for (k in block.indices) block[k] = 0
        writeLong(block, 0, aad.size.toLong() * 8)
        writeLong(block, 8, ciphertext.size.toLong() * 8)
        for (k in 0 until 16) y[k] = ((y[k].toInt() xor block[k].toInt())).toByte()
        gcmMul(y, h, y)
        y.copyInto(out, 0, 0, 16)
    }

    private fun inc32(block: ByteArray) {
        var i = 15
        while (i >= 12) {
            val next = (((block[i].toInt() and 0xFF) + 1) and 0xFF)
            block[i] = next.toByte()
            if (next != 0) break
            i--
        }
    }

    private fun gctr(words: IntArray, icb: ByteArray, data: ByteArray, out: ByteArray) {
        val ctr = icb.copyOf()
        val stream = ByteArray(16)
        var i = 0
        while (i < data.size) {
            inc32(ctr)
            encryptBlock(words, ctr, 0, stream, 0)
            val take = minOf(16, data.size - i)
            for (k in 0 until take) {
                out[i + k] = ((data[i + k].toInt() and 0xFF) xor (stream[k].toInt() and 0xFF)).toByte()
            }
            i += take
        }
    }

    /**
     * AES-256-GCM. [iv] must be 12 bytes; the returned blob is
     * `iv || ciphertext || 16-byte tag` so decrypt needs no extra state.
     */
    fun encrypt(key: ByteArray, iv: ByteArray, aad: ByteArray, plaintext: ByteArray): ByteArray {
        val words = expandKey(key)
        val h = ByteArray(16)
        encryptBlock(words, ByteArray(16), 0, h, 0)

        val j0 = iv.copyOf(16).also { it[15] = 1 } // 96-bit IV || 0^31 || 1
        val ciphertext = ByteArray(plaintext.size)
        if (plaintext.isNotEmpty()) gctr(words, j0, plaintext, ciphertext)

        val g = ByteArray(16)
        ghash(aad, ciphertext, h, g)
        val ej0 = ByteArray(16)
        encryptBlock(words, j0, 0, ej0, 0)
        val tag = ByteArray(16)
        for (k in 0 until 16) tag[k] = ((g[k].toInt() and 0xFF) xor (ej0[k].toInt() and 0xFF)).toByte()

        val out = ByteArray(12 + ciphertext.size + 16)
        iv.copyInto(out, 0, 0, 12)
        ciphertext.copyInto(out, 12, 0, ciphertext.size)
        tag.copyInto(out, 12 + ciphertext.size, 0, 16)
        return out
    }

    /** Inverse of [encrypt]; throws IllegalArgumentException on a bad tag. */
    fun decrypt(key: ByteArray, blob: ByteArray, aad: ByteArray): ByteArray {
        require(blob.size >= 28) { "ciphertext too short" }
        val words = expandKey(key)
        val iv = blob.copyOfRange(0, 12)
        val cipher = blob.copyOfRange(12, blob.size - 16)
        val tag = blob.copyOfRange(blob.size - 16, blob.size)

        val h = ByteArray(16)
        encryptBlock(words, ByteArray(16), 0, h, 0)
        val plaintext = ByteArray(cipher.size)
        if (cipher.isNotEmpty()) gctr(words, iv.copyOf(16).also { it[15] = 1 }, cipher, plaintext)
        val g = ByteArray(16)
        ghash(aad, cipher, h, g)
        val ej0 = ByteArray(16)
        encryptBlock(words, iv.copyOf(16).also { it[15] = 1 }, 0, ej0, 0)
        val expected = ByteArray(16)
        for (k in 0 until 16) expected[k] = ((g[k].toInt() and 0xFF) xor (ej0[k].toInt() and 0xFF)).toByte()
        if (!tag.contentEquals(expected)) throw IllegalArgumentException("AES-GCM authentication failed")
        return plaintext
    }
}