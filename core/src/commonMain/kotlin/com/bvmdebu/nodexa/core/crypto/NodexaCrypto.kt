package com.bvmdebu.nodexa.core.crypto

/**
 * Public crypto facade: PBKDF2-HMAC-SHA256 key derivation, AES-256-GCM
 * authenticated encryption, and a salted PIN verifier.
 *
 * The same code runs on every target (Android, Desktop, wasm preview), so a
 * database encrypted on one target can be read on another. The pure-Kotlin
 * implementation is cross-checked against the platform providers in the unit
 * tests.
 */
object NodexaCrypto {

    const val ITERATIONS: Int = 210_000
    const val KEY_LENGTH: Int = 32 // AES-256
    const val SALT_LENGTH: Int = 16
    const val IV_LENGTH: Int = 12 // 96-bit nonce, the GCM-recommended size
    private const val TAG_LENGTH: Int = 16

    /** Derives a 256-bit key from a secret with a fresh random salt. */
    fun newKey(secret: String): Pair<ByteArray, ByteArray> {
        val salt = randomBytes(SALT_LENGTH)
        val key = Pbkdf2.deriveKey(secret, salt, ITERATIONS, KEY_LENGTH)
        return key to salt
    }

    /** Deterministic derivation for verification (same secret + salt = same key). */
    fun deriveKey(secret: String, salt: ByteArray): ByteArray =
        Pbkdf2.deriveKey(secret, salt, ITERATIONS, KEY_LENGTH)

    /**
     * AES-256-GCM encrypt. Output layout: `iv || ciphertext || tag`.
     * The IV is random per call, so the same plaintext never maps to the same
     * blob twice.
     */
    fun encrypt(key: ByteArray, plaintext: ByteArray, aad: ByteArray = ByteArray(0)): ByteArray {
        val iv = randomBytes(IV_LENGTH)
        return Aes256Gcm.encrypt(key, iv, aad, plaintext)
    }

    /** Inverse of [encrypt]; throws IllegalArgumentException on a bad tag/wrong key. */
    fun decrypt(key: ByteArray, blob: ByteArray, aad: ByteArray = ByteArray(0)): ByteArray =
        Aes256Gcm.decrypt(key, blob, aad)

    fun randomBytes(size: Int): ByteArray {
        val out = ByteArray(size)
        val source = kotlin.random.Random.Default
        for (i in out.indices) out[i] = source.nextInt().toByte()
        return out
    }
}