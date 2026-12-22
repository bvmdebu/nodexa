package com.bvmdebu.nodexa.core.model

/** Stable filesystem-safe filename derived from a media key (attachment/avatar name). */
fun mediaStorageFileName(key: String): String {
    val safe = key.lowercase()
        .map { ch -> if (ch.isLetterOrDigit() || ch == '.' || ch == '-' || ch == '_') ch else '_' }
        .joinToString("")
        .trim('.')
        .take(72)
        .ifEmpty { "media" }
    var hash = 0
    for (ch in key) hash = hash * 31 + ch.code
    return "${safe}_${(hash.toUInt().toString(16))}.bin"
}
