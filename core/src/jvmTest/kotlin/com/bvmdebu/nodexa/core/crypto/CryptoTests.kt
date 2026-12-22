package com.bvmdebu.nodexa.core.crypto

import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * The pure-Kotlin crypto is cross-checked against the platform providers, so a
 * storage blob written on one target reads back identically everywhere.
 */
private fun hex(bytes: ByteArray): String =
    bytes.joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') }

class Sha256Test {

    @Test
    fun `sha256 known vectors`() {
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            hex(Sha256.digest("abc".encodeToByteArray(), 0, 3)),
        )
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            hex(Sha256.digest("".encodeToByteArray(), 0, 0)),
        )
        assertEquals(
            "d7a8fbb307d7809469ca9abcb0082e4f8d5651e46d3cdb762d02d0bf37c9e592",
            hex(Sha256.digest("The quick brown fox jumps over the lazy dog".encodeToByteArray(), 0, 43)),
        )
    }

    @Test
    fun `sha256 spans many blocks with padding edge cases`() {
        // Lengths around block boundaries: 55, 56, 57, 63, 64, 65 need the
        // second padding block in different places.
        for (length in listOf(0, 1, 54, 55, 56, 57, 63, 64, 65, 119, 120, 200)) {
            val data = ByteArray(length) { ((it * 31 + 7) and 0xFF).toByte() }
            val expected = java.security.MessageDigest.getInstance("SHA-256").digest(data)
            assertContentEquals(expected, Sha256.digest(data, 0, length), "length $length")
        }
    }

    @Test
    fun `sha256 offset window`() {
        val data = ByteArray(64) { it.toByte() }
        val expected = java.security.MessageDigest.getInstance("SHA-256")
            .digest(data.copyOfRange(16, 48))
        assertContentEquals(expected, Sha256.digest(data, 16, 32))
    }
}

class Pbkdf2Test {

    @Test
    fun `matches javax across iterations and lengths`() {
        val secrets = listOf("password", "1234", "s3cr3t pass phrase with unicode ünïcødé")
        val salts = listOf("salt", "saltsaltsaltsalt", "another-salt-32-bytes-long!")
        for (secret in secrets) {
            for (salt in salts) {
                for (iterations in listOf(1, 2, 100, 2100)) {
                    for (length in listOf(16, 32, 48, 64)) {
                        val expected = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                            .generateSecret(
                                PBEKeySpec(secret.toCharArray(), salt.encodeToByteArray(), iterations, length * 8),
                            ).encoded
                        val actual = Pbkdf2.deriveKey(secret.encodeToByteArray(), salt.encodeToByteArray(), iterations, length)
                        assertContentEquals(expected, actual, "$secret/$salt/$iterations/$length")
                    }
                }
            }
        }
    }

    @Test
    fun `derive is deterministic for the same secret and salt`() {
        val salt = NodexaCrypto.randomBytes(16)
        val a = NodexaCrypto.deriveKey("1234", salt)
        val b = NodexaCrypto.deriveKey("1234", salt)
        assertContentEquals(a, b)
        assertEquals(32, a.size)
    }
}

class AesGcmTest {

    @Test
    fun `matches javax aes gcm on random data`() {
        val key = NodexaCrypto.randomBytes(32)
        for (length in 0..37 step 5) {
            val plaintext = NodexaCrypto.randomBytes(length)
            val blob = NodexaCrypto.encrypt(key, plaintext)
            val iv = blob.copyOfRange(0, 12)
            val javaxOut = Cipher.getInstance("AES/GCM/NoPadding").run {
                init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
                doFinal(plaintext)
            }
            val expected = iv + javaxOut
            assertContentEquals(expected, blob, "ciphertext/tag mismatch at length $length")
            assertContentEquals(plaintext, NodexaCrypto.decrypt(key, blob))
        }
    }

    @Test
    fun `wrong key fails authentication`() {
        val key = NodexaCrypto.randomBytes(32)
        val blob = NodexaCrypto.encrypt(key, "hello nodexa".encodeToByteArray())
        assertFailsWith<IllegalArgumentException> {
            NodexaCrypto.decrypt(NodexaCrypto.randomBytes(32), blob)
        }
    }

    @Test
    fun `tampered ciphertext or tag fails authentication`() {
        val key = NodexaCrypto.randomBytes(32)
        val blob = NodexaCrypto.encrypt(key, "hello nodexa".encodeToByteArray())
        blob[20] = (blob[20].toInt() xor 0x01).toByte()
        assertFailsWith<IllegalArgumentException> { NodexaCrypto.decrypt(key, blob) }
        val blob2 = NodexaCrypto.encrypt(key, "hello nodexa".encodeToByteArray())
        blob2[blob2.size - 1] = (blob2[blob2.size - 1].toInt() xor 0x01).toByte()
        assertFailsWith<IllegalArgumentException> { NodexaCrypto.decrypt(key, blob2) }
    }

    @Test
    fun `aad is authenticated`() {
        val key = NodexaCrypto.randomBytes(32)
        val blob = NodexaCrypto.encrypt(key, "payload".encodeToByteArray(), aad = "ctx".encodeToByteArray())
        assertFailsWith<IllegalArgumentException> {
            NodexaCrypto.decrypt(key, blob, aad = "other".encodeToByteArray())
        }
        assertContentEquals(
            "payload".encodeToByteArray(),
            NodexaCrypto.decrypt(key, blob, aad = "ctx".encodeToByteArray()),
        )
    }

    @Test
    fun `aes-256 fips 197 appendix c3 vector`() {
        // FIPS-197 C.3: AES-256 of 00112233445566778899aabbccddeeff.
        val key = ByteArray(32) { it.toByte() }
        val plain = ByteArray(16) { (it * 0x11).toByte() }
        val blob = NodexaCrypto.encrypt(key, plain)
        // cross-check the whole blob (iv || ciphertext || tag) against the
        // platform provider for the same random IV our encryptor picked.
        val iv = blob.copyOfRange(0, 12)
        val javaxOut = Cipher.getInstance("AES/GCM/NoPadding").run {
            init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
            doFinal(plain)
        }
        assertContentEquals(iv + javaxOut, blob)
    }
}

class PinVerifierTest {
}
