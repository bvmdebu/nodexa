package com.bvmdebu.nodexa.core.platform

import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

actual fun httpGetText(url: String, timeoutMs: Int): String? = runCatching {
    if (!url.startsWith("https://")) return@runCatching null
    val timeout = Duration.ofMillis(timeoutMs.toLong())
    val client = HttpClient.newBuilder()
        .connectTimeout(timeout)
        .followRedirects(HttpClient.Redirect.NORMAL)
        .build()
    val request = HttpRequest.newBuilder(URI.create(url))
        .timeout(timeout)
        .header("User-Agent", "Nodexa/0.2")
        .header("Accept", "application/json")
        .GET()
        .build()
    val response = client.send(request, HttpResponse.BodyHandlers.ofString())
    if (response.statusCode() in 200..299) response.body().takeIf { it.length <= 512 * 1024 } else null
}.getOrNull()
