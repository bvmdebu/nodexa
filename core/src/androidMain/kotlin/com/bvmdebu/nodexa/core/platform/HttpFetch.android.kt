package com.bvmdebu.nodexa.core.platform

import java.net.HttpURLConnection
import java.net.URL

actual fun httpGetText(url: String, timeoutMs: Int): String? = runCatching {
    if (!url.startsWith("https://")) return@runCatching null
    val connection = URL(url).openConnection() as HttpURLConnection
    connection.connectTimeout = timeoutMs
    connection.readTimeout = timeoutMs
    connection.requestMethod = "GET"
    connection.setRequestProperty("User-Agent", "Nodexa/0.2")
    connection.setRequestProperty("Accept", "application/json")
    try {
        if (connection.responseCode !in 200..299) {
            null
        } else {
            connection.inputStream.bufferedReader().use { it.readText() }.takeIf { it.length <= 512 * 1024 }
        }
    } finally {
        connection.disconnect()
    }
}.getOrNull()
