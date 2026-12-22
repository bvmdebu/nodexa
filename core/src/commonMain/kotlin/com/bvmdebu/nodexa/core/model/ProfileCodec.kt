package com.bvmdebu.nodexa.core.model

/** Plaintext payload of a `.tox` save (the real backend will hand this to toxcore savedata). */
data class ToxSavePayload(
    val profile: ToxProfile,
    val contacts: List<Contact>,
)

private const val FIELD_SEPARATOR = '|'
private const val PROFILE_COLUMNS = 6
private const val CONTACT_COLUMNS = 6

/** Serialises local Tox profiles for the settings store (`id|name|about|toxId|avatar|presence` lines). */
fun encodeProfiles(profiles: List<ToxProfile>): String =
    profiles.joinToString("\n") { p ->
        listOf(p.id, p.name, p.about, p.toxId, p.avatarKey, p.presence).joinToString(FIELD_SEPARATOR.toString()) { esc(it) }
    }

fun decodeProfiles(text: String): List<ToxProfile> =
    text.lineSequence().mapNotNull { line ->
        if (line.isBlank()) return@mapNotNull null
        val f = line.split(FIELD_SEPARATOR)
        if (f.size < PROFILE_COLUMNS) return@mapNotNull null
        ToxProfile(
            id = unesc(f[0]),
            name = unesc(f[1]),
            about = unesc(f[2]),
            toxId = unesc(f[3]),
            avatarKey = unesc(f[4]),
            presence = unesc(f[5]),
        )
    }.toList()

/** Builds the plaintext of a `.tox` save: identity line followed by friend lines. */
fun encodeToxSavePayload(payload: ToxSavePayload): String = buildString {
    val p = payload.profile
    append(listOf(p.id, p.name, p.about, p.toxId, p.avatarKey, p.presence).joinToString(FIELD_SEPARATOR.toString()) { esc(it) })
    payload.contacts.forEach { c ->
        append('\n')
        append("friend:")
        append(
            listOf(c.id, c.name, c.alias ?: "", c.about, c.avatarKey ?: "", if (c.favorite) "1" else "0")
                .joinToString(FIELD_SEPARATOR.toString()) { esc(it) },
        )
    }
}

fun decodeToxSavePayload(text: String): ToxSavePayload? {
    val lines = text.lineSequence().filter { it.isNotBlank() }.toList()
    if (lines.isEmpty()) return null
    val head = lines.first().split(FIELD_SEPARATOR)
    if (head.size < PROFILE_COLUMNS) return null
    val profile = ToxProfile(
        id = unesc(head[0]),
        name = unesc(head[1]),
        about = unesc(head[2]),
        toxId = unesc(head[3]),
        avatarKey = unesc(head[4]),
        presence = unesc(head[5]),
    )
    if (profile.id.isBlank() || runCatching { ToxId.parse(profile.toxId).getOrThrow() }.isFailure) return null
    val contacts = lines.drop(1).mapNotNull { line ->
        if (!line.startsWith("friend:")) return@mapNotNull null
        val f = line.removePrefix("friend:").split(FIELD_SEPARATOR)
        if (f.size < CONTACT_COLUMNS) return@mapNotNull null
        val id = unesc(f[0])
        if (id.isBlank()) return@mapNotNull null
        Contact(
            id = id,
            name = unesc(f[1]),
            lastSeen = null,
            connectionStatus = ConnectionStatus.CONNECTED,
            about = unesc(f[3]),
            alias = unesc(f[2]).ifBlank { null },
            favorite = unesc(f[5]) == "1",
            avatarKey = unesc(f[4]).ifBlank { null },
        )
    }
    return ToxSavePayload(profile, contacts)
}

fun hexEncode(bytes: ByteArray): String {
    val digits = "0123456789abcdef"
    return buildString(bytes.size * 2) {
        for (b in bytes) {
            val v = b.toInt() and 0xFF
            append(digits[v ushr 4])
            append(digits[v and 0x0F])
        }
    }
}

fun hexDecode(text: String): ByteArray? {
    val clean = text.trim()
    if (clean.length % 2 != 0) return null
    val out = ByteArray(clean.length / 2)
    for (i in out.indices) {
        val hi = clean[i * 2].digitToIntOrNull(16) ?: return null
        val lo = clean[i * 2 + 1].digitToIntOrNull(16) ?: return null
        out[i] = ((hi shl 4) or lo).toByte()
    }
    return out
}

private fun esc(value: String): String = buildString(value.length + 8) {
    for (ch in value) {
        when (ch) {
            '\\' -> append("\\\\")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            FIELD_SEPARATOR -> append("\\p")
            else -> append(ch)
        }
    }
}

private fun unesc(value: String): String {
    val sb = StringBuilder(value.length)
    var i = 0
    while (i < value.length) {
        val ch = value[i]
        if (ch == '\\' && i + 1 < value.length) {
            when (value[i + 1]) {
                'n' -> sb.append('\n')
                'r' -> sb.append('\r')
                'p' -> sb.append(FIELD_SEPARATOR)
                '\\' -> sb.append('\\')
                else -> sb.append(value[i + 1])
            }
            i += 2
        } else {
            sb.append(ch)
            i++
        }
    }
    return sb.toString()
}
