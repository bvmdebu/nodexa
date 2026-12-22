package com.bvmdebu.nodexa.core

import com.bvmdebu.nodexa.core.model.AccentColorOptions
import com.bvmdebu.nodexa.core.model.AppLanguages
import com.bvmdebu.nodexa.core.model.BootstrapNode
import com.bvmdebu.nodexa.core.model.CommunityBootstrapNodes
import com.bvmdebu.nodexa.core.model.ConnectionStatus
import com.bvmdebu.nodexa.core.model.FontSizes
import com.bvmdebu.nodexa.core.model.NodexaSettings
import com.bvmdebu.nodexa.core.model.ProxyTypes
import com.bvmdebu.nodexa.core.model.activeBootstrapNodes
import com.bvmdebu.nodexa.core.model.bootstrapAttemptBatch
import com.bvmdebu.nodexa.core.model.communityNodesFor
import com.bvmdebu.nodexa.core.model.effectiveUdpEnabled
import com.bvmdebu.nodexa.core.model.encodeCustomBootstrapNodes
import com.bvmdebu.nodexa.core.model.parseNodesJson
import com.bvmdebu.nodexa.core.model.validateProxyConfig
import com.bvmdebu.nodexa.core.store.InMemoryNodexaStorage
import com.bvmdebu.nodexa.core.tox.StubToxClient
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class NetworkFeaturesTest {

    @Test
    fun `bundled community list has eight nodes and parsers validate json`() {
        assertEquals(8, CommunityBootstrapNodes.nodes.size)
        val json = """
            {"nodes": [
              {"ipv4": "10.0.0.1", "port": 33445, "public_key": "10C00EB250C3233E343E2AEBA07115A5C28920E9C8D29492F6D00B29049EDC7E"},
              {"ipv4": "10.0.0.1", "port": 33445, "public_key": "10C00EB250C3233E343E2AEBA07115A5C28920E9C8D29492F6D00B29049EDC7E"},
              {"ipv4": "bad host", "port": 33445, "public_key": "10C00EB250C3233E343E2AEBA07115A5C28920E9C8D29492F6D00B29049EDC7E"},
              {"ipv4": "10.0.0.2", "port": 99999, "public_key": "10C00EB250C3233E343E2AEBA07115A5C28920E9C8D29492F6D00B29049EDC7E"},
              {"ipv4": "10.0.0.3", "port": 33445, "public_key": "BEF0CFB37AF874BD17B9A8F9FE64C75521DB95A37D33C5BDB00E9CF58659C04F"}
            ]}
        """.trimIndent()
        val parsed = parseNodesJson(json)
        assertEquals(2, parsed.size)
        assertEquals("10.0.0.1", parsed[0].host)
        assertEquals("10.0.0.3", parsed[1].host)
        assertTrue(parseNodesJson("not json").isEmpty())
    }

    @Test
    fun `bootstrap order is custom then fresh community then bundled fallback`() {
        val custom = BootstrapNode("custom.example", 33445, "AA".repeat(32))
        val fresh = BootstrapNode("fresh.example", 33445, "BB".repeat(32))
        val withFresh = NodexaSettings(
            customBootstrapNodes = encodeCustomBootstrapNodes(listOf(custom)),
            fetchedCommunityNodes = encodeCustomBootstrapNodes(listOf(fresh)),
        )
        val ordered = activeBootstrapNodes(withFresh)
        assertEquals("custom.example", ordered.first().host)
        assertEquals("fresh.example", ordered[1].host)
        assertEquals(9, communityNodesFor(withFresh).size) // fresh list + the 8 bundled static fallbacks
        assertTrue(ordered.size == 10)
        assertTrue(communityNodesFor(withFresh).any { it.host == "tox.abilinski.com" })

        val disabled = withFresh.copy(communityNodesDisabled = true)
        assertEquals(listOf(custom), activeBootstrapNodes(disabled))
        val plain = activeBootstrapNodes(NodexaSettings())
        assertEquals(8, plain.size)
    }

    @Test
    fun `bootstrap attempt batches are bounded and deterministic`() {
        val nodes = CommunityBootstrapNodes.nodes
        val first = bootstrapAttemptBatch(nodes, attempt = 0)
        assertEquals(5, first.size)
        assertEquals(first, bootstrapAttemptBatch(nodes, attempt = 0))
        assertTrue(bootstrapAttemptBatch(emptyList(), attempt = 0).isEmpty())
        assertEquals(3, bootstrapAttemptBatch(nodes.take(3), attempt = 2, batchSize = 5).size)
    }

    @Test
    fun `proxy validation turns UDP off automatically`() {
        assertTrue(validateProxyConfig("None", "", "").getOrNull() == null)
        val socks = validateProxyConfig("socks5", "127.0.0.1", "9050").getOrThrow()
        assertNotNull(socks)
        assertEquals(ProxyTypes.SOCKS5, socks.type)
        assertEquals(9050, socks.port)
        assertTrue(validateProxyConfig("HTTP", "proxy.example", "8080").isSuccess)
        assertTrue(validateProxyConfig("HTTP", "http://proxy.example", "8080").isFailure)
        assertTrue(validateProxyConfig("SOCKS5", "host", "70000").isFailure)
        assertTrue(validateProxyConfig("SOCKS5", "bad host", "9050").isFailure)

        val base = NodexaSettings(udpEnabled = true)
        assertTrue(effectiveUdpEnabled(base))
        val proxied = base.copy(proxyType = "SOCKS5", proxyHost = "127.0.0.1", proxyPort = 9050)
        assertFalse(effectiveUdpEnabled(proxied))
        assertTrue(effectiveUdpEnabled(proxied.copy(proxyType = "None")))
    }

    @Test
    fun `display preferences normalize`() {
        assertEquals(1f, FontSizes.scale("bogus"))
        assertTrue(FontSizes.scale("Extra large") > FontSizes.scale("Large"))
        assertEquals("Amber", AccentColorOptions.normalize("amber"))
        assertEquals("Teal", AccentColorOptions.normalize("nope"))
        assertEquals("Deutsch", AppLanguages.normalize("deutsch"))
        assertEquals("System", AppLanguages.normalize(""))
    }

    @Test
    fun `network state exposes health relays and maintenance actions`() = runBlocking {
        val client = SeededStubClient(InMemoryNodexaStorage())
        client.start()
        assertTrue(client.peerHealth.value.isNotEmpty())
        assertTrue(client.peerHealth.value.getValue("c1").udp)
        assertFalse(client.peerHealth.value.getValue("c2").udp)
        assertTrue(client.peerHealth.value.getValue("c2").tcp)
        assertTrue(client.relays.value.isNotEmpty())
        assertTrue(client.relays.value.any { it.connected })

        val before = client.databaseStats()
        assertTrue(before.messages > 0)
        assertTrue(before.totalRows > 0)

        client.removeContact("c1", keepHistory = true)
        val vacuumed = client.vacuumDatabase().getOrThrow()
        assertFalse(client.messages.value.containsKey("c1"))
        assertEquals(before.contacts - 1, vacuumed.contacts)

        client.addHubPost("cache me").getOrThrow()
        assertTrue(client.hubDataBytes.value > 0)
        client.clearAppCache().getOrThrow()
        assertEquals(0L, client.hubDataBytes.value)

        client.reconnect().getOrThrow()
        assertEquals(ConnectionStatus.CONNECTING, client.connectionStatus.value)
        delay(1150)
        assertEquals(ConnectionStatus.CONNECTED, client.connectionStatus.value)
    }

    @Test
    fun `refresh community nodes failing silently keeps settings untouched`() = runBlocking {
        // On JVM the fetch would need the network; isolate by disabling community nodes instead.
        val client = SeededStubClient(InMemoryNodexaStorage())
        client.start()
        client.saveSettings(client.settings.value.copy(communityNodesDisabled = true))
        assertTrue(client.refreshCommunityNodes().isFailure)
        assertEquals("", client.settings.value.fetchedCommunityNodes)
        assertEquals(0L, client.settings.value.communityNodesRefreshedAt)
    }
}
