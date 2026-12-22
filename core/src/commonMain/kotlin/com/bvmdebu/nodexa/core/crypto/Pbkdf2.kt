package com.bvmdebu.nodexa.core.crypto

/**
 * PBKDF2 (RFC 2898) with HMAC-SHA256, pure Kotlin so every target shares one
 * implementation. Derives storage keys from user PINs/passwords.
 */
internal object Pbkdf2 {

    private const val BLOCK_SIZE = 64 // HMAC-SHA256 inner block size (bytes)

    fun deriveKey(
        password: ByteArray,
        salt: ByteArray,
        iterations: Int,
        keyLengthBytes: Int,
    ): ByteArray {
        require(iterations >= 1) { "iterations must be positive" }
        require(keyLengthBytes > 0) { "keyLengthBytes must be positive" }

        var keyPad = ByteArray(BLOCK_SIZE)
        if (password.size > BLOCK_SIZE) {
            keyPad = ByteArray(BLOCK_SIZE)
            Sha256.digest(password, 0, password.size).copyInto(keyPad, 0, 0, 32)
        } else {
            password.copyInto(keyPad, 0, 0, password.size)
        }

        val innerPad = ByteArray(BLOCK_SIZE) { ((keyPad[it].toInt() xor 0x36)).toByte() }
        val outerPad = ByteArray(BLOCK_SIZE) { ((keyPad[it].toInt() xor 0x5c)).toByte() }

        fun hmac(message: ByteArray): ByteArray {
            val inner = ByteArray(BLOCK_SIZE + message.size)
            innerPad.copyInto(inner, 0, 0, BLOCK_SIZE)
            message.copyInto(inner, BLOCK_SIZE, 0, message.size)
            val innerHash = Sha256.digest(inner, 0, inner.size)
            val outer = ByteArray(BLOCK_SIZE + 32)
            outerPad.copyInto(outer, 0, 0, BLOCK_SIZE)
            innerHash.copyInto(outer, BLOCK_SIZE, 0, 32)
            return Sha256.digest(outer, 0, outer.size)
        }

        val out = ByteArray(keyLengthBytes)
        var offset = 0
        var blockIndex = 1
        while (offset < keyLengthBytes) {
            val saltWithIndex = ByteArray(salt.size + 4)
            salt.copyInto(saltWithIndex, 0, 0, salt.size)
            saltWithIndex[salt.size] = ((blockIndex ushr 24) and 0xFF).toByte()
            saltWithIndex[salt.size + 1] = ((blockIndex ushr 16) and 0xFF).toByte()
            saltWithIndex[salt.size + 2] = ((blockIndex ushr 8) and 0xFF).toByte()
            saltWithIndex[salt.size + 3] = (blockIndex and 0xFF).toByte()

            var u = hmac(saltWithIndex)
            val t = u.copyOf()
            for (round in 2..iterations) {
                u = hmac(u)
                for (b in t.indices) t[b] = ((t[b].toInt() xor u[b].toInt())).toByte()
            }
            val take = minOf(32, keyLengthBytes - offset)
            t.copyInto(out, offset, 0, take)
            offset += take
            blockIndex++
        }
        return out
    }

    fun deriveKey(
        password: String,
        salt: ByteArray,
        iterations: Int,
        keyLengthBytes: Int,
    ): ByteArray = deriveKey(password.encodeToByteArray(), salt, iterations, keyLengthBytes)
}