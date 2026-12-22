package com.bvmdebu.nodexa.core.model

import com.bvmdebu.nodexa.core.crypto.Sha256

/** Group member roles; the owner is fixed but can assign the other three. */
object GroupRoles {
    const val OWNER = "owner"
    const val MODERATOR = "moderator"
    const val MEMBER = "member"
    const val OBSERVER = "observer"

    /** Roles the owner can assign to other members. */
    val assignable: List<String> = listOf(MODERATOR, MEMBER, OBSERVER)

    fun normalize(raw: String): String =
        (listOf(OWNER) + assignable).firstOrNull { it.equals(raw.trim(), ignoreCase = true) } ?: MEMBER

    fun label(role: String): String = when (normalize(role)) {
        OWNER -> "Owner"
        MODERATOR -> "Moderator"
        OBSERVER -> "Observer"
        else -> "Member"
    }

    /** Owners manage everyone else; moderators manage plain members and observers. */
    fun canManage(actorRole: String?, targetRole: String): Boolean = when (normalize(actorRole ?: MEMBER)) {
        OWNER -> targetRole != OWNER
        MODERATOR -> targetRole == MEMBER || targetRole == OBSERVER
        else -> false
    }
}

/** Deterministic SHA-256 fingerprint for a stub file transfer (`name` + size). */
fun fileTransferHash(fileName: String, sizeBytes: Long): String {
    val bytes = "$fileName:$sizeBytes".encodeToByteArray()
    return hexEncode(Sha256.digest(bytes, 0, bytes.size))
}
