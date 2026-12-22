package com.bvmdebu.nodexa.core.store

/**
 * PIN-backed device security for persistent storage: a PBKDF2-derived key
 * wraps a random data-encryption key (DEK), and the DEK encrypts the whole app
 * snapshot with AES-256-GCM. Changing the PIN re-wraps the DEK only — the
 * snapshot is never re-encrypted, and the PIN itself is never stored (only a
 * salted verifier for fast rejection).
 */
interface SecureStorage {

    /** True when this storage persists data across launches. */
    val persistent: Boolean

    /** True when the on-disk database holds an encrypted snapshot. */
    fun isEncrypted(): Boolean

    /** True when this run already holds the unwrapped DEK in memory. */
    fun isUnlocked(): Boolean

    /** Stores a salted PIN verifier (fast reject for app lock). */
    fun setPin(pin: String): Boolean

    /** Constant-time verifier check. */
    fun verifyPin(pin: String): Boolean

    fun hasPin(): Boolean

    /** Migrates plaintext rows into the encrypted snapshot form. */
    fun encryptWithPin(pin: String): Boolean

    /** Unwraps the DEK with the PIN; needed before any data is readable. */
    fun unlockWithPin(pin: String): Boolean

    /** Writes the snapshot back in plaintext and drops the secure keys. */
    fun disableEncryption(pin: String): Boolean

    /** Re-wraps the DEK under a new PIN (data untouched). */
    fun changePin(oldPin: String, newPin: String): Boolean

    fun clearPin()

    /** Wraps the data key under a device token protected by [protect] (Keystore on Android). */
    fun enableBiometricUnlock(protect: (ByteArray) -> ByteArray? = { it }): Boolean

    fun disableBiometricUnlock()

    /** Unwraps the data key through the biometric path using [unprotect]; false when disabled. */
    fun unlockWithBiometric(unprotect: (ByteArray) -> ByteArray? = { it }): Boolean

    /** Generates and wraps the data key under a fresh 12-digit recovery passphrase; null while locked. */
    fun generateRecoveryPassphrase(): String?

    fun hasRecoveryPassphrase(): Boolean

    /** Resets the PIN with the recovery passphrase and unlocks the database. */
    fun resetPinWithRecovery(passphrase: String, newPin: String): Boolean
}

/** Keys of the secure table. */
internal object SecureKeys {
    const val KEK_SALT = "kek_salt"
    const val WRAPPED_DEK = "wrapped_dek"
    const val SNAPSHOT = "snapshot"
    const val PIN_SALT = "pin_salt"
    const val PIN_VERIFIER = "pin_verifier"
    const val BIO_WRAP_KEY = "bio_wrap_key"
    const val BIO_WRAPPED_DEK = "bio_wrapped_dek"
    const val RECOVERY_SALT = "recovery_salt"
    const val RECOVERY_WRAPPED_DEK = "recovery_wrapped_dek"
}

/** Length-independent byte comparison so verifier checks leak no timing. */
internal fun constantTimeEquals(a: ByteArray, b: ByteArray): Boolean {
    if (a.size != b.size) return false
    var diff = 0
    for (i in a.indices) diff = diff or (a[i].toInt() xor b[i].toInt())
    return diff == 0
}

/** In-memory storage: nothing is written to disk, so encryption has no target. */
class InMemorySecureStorage : SecureStorage {
    override val persistent: Boolean = false
    override fun isEncrypted(): Boolean = false
    override fun isUnlocked(): Boolean = false
    override fun setPin(pin: String): Boolean = true
    override fun verifyPin(pin: String): Boolean = true
    override fun hasPin(): Boolean = true
    override fun encryptWithPin(pin: String): Boolean = true
    override fun unlockWithPin(pin: String): Boolean = true
    override fun disableEncryption(pin: String): Boolean = true
    override fun changePin(oldPin: String, newPin: String): Boolean = true
    override fun clearPin() = Unit
    override fun enableBiometricUnlock(protect: (ByteArray) -> ByteArray?): Boolean = true
    override fun disableBiometricUnlock() = Unit
    override fun unlockWithBiometric(unprotect: (ByteArray) -> ByteArray?): Boolean = true
    override fun generateRecoveryPassphrase(): String? = null
    override fun hasRecoveryPassphrase(): Boolean = false
    override fun resetPinWithRecovery(passphrase: String, newPin: String): Boolean = false
}