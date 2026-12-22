package com.bvmdebu.nodexa.core.model

/**
 * A Tox ID: 76 hexadecimal characters (32-byte public key + 4-byte nospam +
 * 2-byte checksum), case-insensitive, spaces, colons and a `tox:` prefix are
 * tolerated on input.
 */
data class ToxId(val value: String) {

    val publicKey: String get() = value.take(64)

    /** The 8-hex-char nospam section; regenerating it changes the address only. */
    val nospam: String get() = value.substring(64, 72)

    val checksum: String get() = value.substring(72, 76)

    companion object {
        const val LENGTH = 76
        const val NOSPAM_LENGTH = 8
        private val HEX = "0123456789ABCDEF"

        fun parse(raw: String): Result<ToxId> {
            val trimmed = raw.trim().let { if (it.startsWith("tox:", ignoreCase = true)) it.substring(4) else it }
            val cleaned = trimmed.replace(" ", "").replace(":", "").uppercase()
            return if (cleaned.length == LENGTH && cleaned.all { it in HEX }) {
                Result.success(ToxId(cleaned))
            } else {
                Result.failure(
                    IllegalArgumentException(
                        "A Tox ID is $LENGTH hexadecimal characters, got ${cleaned.length}"
                    )
                )
            }
        }

        /** Tox address checksum: XOR of even-offset bytes followed by XOR of odd-offset bytes. */
        fun checksum(identity: String): String {
            var even = 0
            var odd = 0
            var index = 0
            while (index + 1 < identity.length && index < 72) {
                val byte = identity.substring(index, index + 2).toIntOrNull(16) ?: return "0000"
                if ((index / 2) % 2 == 0) even = even xor byte else odd = odd xor byte
                index += 2
            }
            return "${HEX[even / 16]}${HEX[even % 16]}${HEX[odd / 16]}${HEX[odd % 16]}"
        }

        /** Builds a fresh Tox ID from a public key and a new 8-hex nospam value. */
        fun withNospam(publicKey: String, nospam: String): Result<ToxId> {
            val key = publicKey.uppercase().filter { it in HEX }
            if (key.length != 64) return Result.failure(IllegalArgumentException("Public key must be 64 hex characters"))
            val cleaned = nospam.uppercase().filter { it in HEX }.padStart(NOSPAM_LENGTH, '0').takeLast(NOSPAM_LENGTH)
            val identity = key + cleaned
            return Result.success(ToxId(identity + checksum(identity)))
        }

        /** Four random bytes as 8 uppercase hex characters. */
        fun randomNospam(): String = buildString {
            repeat(NOSPAM_LENGTH) { append(HEX[kotlin.random.Random.nextInt(16)]) }
        }
    }
}
