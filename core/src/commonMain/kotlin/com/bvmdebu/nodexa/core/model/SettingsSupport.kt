package com.bvmdebu.nodexa.core.model

/** Endpoint used for the built-in community node directory. */
const val NODES_JSON_URL = "https://nodes.tox.chat/json"

/** Portable encrypted backup file header (hex salt + hex AES-GCM blob). */
const val BACKUP_ARCHIVE_PREFIX = "NDXBKP1:"

/** Custom backup file extension used for encrypted Nodexa backup archives. */
const val BACKUP_FILE_EXTENSION = "ndxbkp"

/** Suggested file name for a new encrypted backup file. */
fun backupFileName(epochMs: Long): String {
    val stamp = epochMs.toString().take(13)
    return "nodexa-backup-$stamp.$BACKUP_FILE_EXTENSION"
}

/**
 * Backup password policy (D3): at least 8 characters and never only digits,
 * so a short PIN can't double as the archive passphrase.
 */
fun validateBackupPassword(password: String): Result<Unit> = when {
    password.length < 8 ->
        Result.failure(IllegalArgumentException("Backup password must be at least 8 characters"))
    password.all { it.isDigit() } ->
        Result.failure(IllegalArgumentException("Backup password can't be only digits — use a strong passphrase, not your PIN"))
    else -> Result.success(Unit)
}

object ProxyTypes {
    const val NONE = "None"
    const val SOCKS5 = "SOCKS5"
    const val HTTP = "HTTP"
    val options: List<String> = listOf(NONE, SOCKS5, HTTP)

    fun normalize(raw: String): String =
        options.firstOrNull { it.equals(raw.trim(), ignoreCase = true) } ?: NONE
}

data class ProxyConfig(val type: String, val host: String, val port: Int)

/** Validates proxy fields; `None` is valid and yields null. */
fun validateProxyConfig(typeRaw: String, hostRaw: String, portText: String): Result<ProxyConfig?> {
    val type = ProxyTypes.normalize(typeRaw)
    if (type == ProxyTypes.NONE) return Result.success(null)
    val host = hostRaw.trim()
    if (host.isEmpty() || host.any { it.isWhitespace() } || host.contains("://")) {
        return Result.failure(IllegalArgumentException("Enter a valid proxy host name or IP address"))
    }
    val port = portText.trim().toIntOrNull()
    if (port == null || port !in 1..65535) {
        return Result.failure(IllegalArgumentException("Proxy port must be between 1 and 65535"))
    }
    return Result.success(ProxyConfig(type, host, port))
}

fun proxyConfigOf(settings: NodexaSettings): ProxyConfig? {
    if (ProxyTypes.normalize(settings.proxyType) == ProxyTypes.NONE) return null
    return validateProxyConfig(settings.proxyType, settings.proxyHost, settings.proxyPort.toString()).getOrNull()
}

fun proxyActive(settings: NodexaSettings): Boolean = proxyConfigOf(settings) != null

/** UDP is switched off automatically while a proxy is configured. */
fun effectiveUdpEnabled(settings: NodexaSettings): Boolean = settings.udpEnabled && !proxyActive(settings)

object ReconnectTimeouts {
    val options: List<String> = listOf("15s", "30s", "60s")
    fun normalize(raw: String): String = options.firstOrNull { it.equals(raw.trim(), ignoreCase = true) } ?: "30s"
}

object BatteryTimeouts {
    val options: List<String> = listOf("1 min", "2 min", "5 min", "Never")
    fun normalize(raw: String): String = options.firstOrNull { it.equals(raw.trim(), ignoreCase = true) } ?: "2 min"
}

object FontSizes {
    val options: List<String> = listOf("Small", "Default", "Large", "Extra large")
    fun normalize(raw: String): String = options.firstOrNull { it.equals(raw.trim(), ignoreCase = true) } ?: "Default"
    fun scale(raw: String): Float = when (normalize(raw)) {
        "Small" -> 0.92f
        "Large" -> 1.1f
        "Extra large" -> 1.22f
        else -> 1f
    }
}

object AccentColorOptions {
    val options: List<String> = listOf("Teal", "Violet", "Sky", "Pink", "Amber", "Green")
    fun normalize(raw: String): String = options.firstOrNull { it.equals(raw.trim(), ignoreCase = true) } ?: "Teal"
}

object AppLanguages {
    val options: List<String> = listOf("System", "English", "Español", "Deutsch", "Français", "हिन्दी")
    fun normalize(raw: String): String = options.firstOrNull { it.equals(raw.trim(), ignoreCase = true) } ?: "System"
}

/** Local database counters shown in the maintenance tools dialog. */
data class DatabaseStats(
    val contacts: Int,
    val messages: Int,
    val posts: Int,
    val stories: Int,
    val callRecords: Int,
    val cacheBytes: Long,
) {
    val totalRows: Int get() = contacts + messages + posts + stories + callRecords
}
