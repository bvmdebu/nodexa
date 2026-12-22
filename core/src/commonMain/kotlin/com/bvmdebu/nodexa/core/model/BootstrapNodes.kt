package com.bvmdebu.nodexa.core.model

import kotlin.random.Random
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Built-in community Tox DHT bootstrap nodes (can be disabled as a group). */
object CommunityBootstrapNodes {
    val nodes: List<BootstrapNode> = listOf(
        BootstrapNode(
            host = "tox.abilinski.com",
            port = 33445,
            publicKey = "10C00EB250C3233E343E2AEBA07115A5C28920E9C8D29492F6D00B29049EDC7E",
        ),
        BootstrapNode(
            host = "tox.kurnevsky.net",
            port = 33445,
            publicKey = "82EF82BA33445A1F91A7DB27189ECFC0C013E06E3DA71F588ED692BED625EC23",
        ),
        BootstrapNode(
            host = "144.217.167.73",
            port = 33445,
            publicKey = "7E5668E0EE09E19F320AD47902419331FFEE147BB3606769CFBE921A2A2FD34C",
        ),
        BootstrapNode(
            host = "tox2.abilinski.com",
            port = 33445,
            publicKey = "7A6098B590BDC73F9723FC59F82B3F9085A64D1B213AAF8E610FD351930D052D",
        ),
        BootstrapNode(
            host = "198.199.98.108",
            port = 33445,
            publicKey = "BEF0CFB37AF874BD17B9A8F9FE64C75521DB95A37D33C5BDB00E9CF58659C04F",
        ),
        BootstrapNode(
            host = "46.101.197.175",
            port = 33445,
            publicKey = "CD133B521159541FB1D326DE9850F5E56A6C724B5B8E5EB5CD8D950408E95707",
        ),
        BootstrapNode(
            host = "195.201.7.101",
            port = 33445,
            publicKey = "B84E865125B4EC4C368CD047C72BCE447644A2DC31EF75BD2CDA345BFD310107",
        ),
        BootstrapNode(
            host = "tox.plastiras.org",
            port = 33445,
            publicKey = "8E8B63299B3D520FB377FE5100E65E3322F7AE5B20A0ACED2981769FC5B43725",
        ),
    )
}

/** Serialises custom nodes into the flat settings string. */
fun encodeCustomBootstrapNodes(nodes: List<BootstrapNode>): String =
    nodes.joinToString("\n") { "${it.host}|${it.port}|${it.publicKey}" }

/** Parses the custom-node settings string, skipping malformed entries. */
fun decodeCustomBootstrapNodes(text: String): List<BootstrapNode> =
    text.lineSequence().mapNotNull { line ->
        val parts = line.split('|')
        if (parts.size != 3) return@mapNotNull null
        parts[1].toIntOrNull()?.let { port ->
            BootstrapNode(host = parts[0], port = port, publicKey = parts[2])
        }
    }.filter { it.host.isNotBlank() && it.port in 1..65535 }.toList()

/** Validates user input for a custom bootstrap node. */
fun parseBootstrapNodeInput(host: String, portText: String, publicKey: String): Result<BootstrapNode> {
    val cleanHost = host.trim()
    val cleanKey = publicKey.trim()
    val port = portText.trim().toIntOrNull()
    return when {
        cleanHost.isEmpty() || cleanHost.any { it.isWhitespace() } ->
            Result.failure(IllegalArgumentException("Enter a valid host name or IP address"))
        port == null || port !in 1..65535 ->
            Result.failure(IllegalArgumentException("Port must be between 1 and 65535"))
        cleanKey.length != 64 || cleanKey.any { it !in "0123456789abcdefABCDEF" } ->
            Result.failure(IllegalArgumentException("Public key must be 64 hex characters"))
        else -> Result.success(BootstrapNode(host = cleanHost, port = port, publicKey = cleanKey.uppercase()))
    }
}

private val nodeJson = Json { ignoreUnknownKeys = true; isLenient = true }

/**
 * Extracts bootstrap nodes from a nodes.tox.chat style JSON document.
 * Entries with a missing/invalid IPv4 endpoint or public key are skipped.
 */
fun parseNodesJson(text: String): List<BootstrapNode> = runCatching {
    val root = nodeJson.parseToJsonElement(text).jsonObject
    val nodes = root["nodes"]?.jsonArray ?: return@runCatching emptyList()
    val seen = mutableSetOf<String>()
    val result = mutableListOf<BootstrapNode>()
    for (element in nodes) {
        val obj = element.jsonObject
        val host = obj["ipv4"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val port = obj["port"]?.jsonPrimitive?.intOrNull ?: continue
        val key = obj["public_key"]?.jsonPrimitive?.contentOrNull ?: continue
        if (host.isBlank()) continue
        val node = parseBootstrapNodeInput(host, port.toString(), key).getOrNull() ?: continue
        if (seen.add("${node.host}:${node.port}")) result += node
        if (result.size >= 64) break
    }
    result
}.getOrDefault(emptyList())

/** The nodes a client should try (community unless disabled, then custom ones). */
fun activeBootstrapNodes(
    communityDisabled: Boolean,
    customNodesText: String,
): List<BootstrapNode> =
    (if (communityDisabled) emptyList() else CommunityBootstrapNodes.nodes) +
        decodeCustomBootstrapNodes(customNodesText)

/** Community nodes after the fresh directory fetch, or the bundled list as fallback. */
fun communityNodesFor(settings: NodexaSettings): List<BootstrapNode> {
    if (settings.communityNodesDisabled) return emptyList()
    val fresh = decodeCustomBootstrapNodes(settings.fetchedCommunityNodes)
    return if (fresh.isNotEmpty()) fresh + CommunityBootstrapNodes.nodes.filter { bundled ->
        fresh.none { it.host == bundled.host && it.port == bundled.port && it.publicKey == bundled.publicKey }
    } else {
        CommunityBootstrapNodes.nodes
    }
}

/**
 * Active bootstrap order: custom nodes first, then the fresh community list,
 * then bundled static nodes (deduplicated).
 */
fun activeBootstrapNodes(settings: NodexaSettings): List<BootstrapNode> {
    val ordered = mutableListOf<BootstrapNode>()
    val seen = mutableSetOf<String>()
    (decodeCustomBootstrapNodes(settings.customBootstrapNodes) + communityNodesFor(settings)).forEach { node ->
        if (seen.add("${node.host}:${node.port}")) ordered += node
    }
    return ordered
}

/**
 * Deterministic shuffled batch of ~[batchSize] nodes for one connection
 * attempt; subsequent attempts rotate through a new shuffle.
 */
fun bootstrapAttemptBatch(
    nodes: List<BootstrapNode>,
    attempt: Int,
    batchSize: Int = 5,
): List<BootstrapNode> {
    if (nodes.isEmpty()) return emptyList()
    return nodes.shuffled(Random((attempt + 1) * 7919 + 17)).take(batchSize.coerceAtLeast(1))
}
