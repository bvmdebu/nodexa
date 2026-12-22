package com.bvmdebu.nodexa.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BootstrapNodesTest {

    @Test
    fun `community nodes are enabled unless disabled`() {
        assertEquals(CommunityBootstrapNodes.nodes.size, activeBootstrapNodes(false, "").size)
        assertTrue(activeBootstrapNodes(true, "").isEmpty())
    }

    @Test
    fun `custom nodes are always active and round-trip through settings`() {
        val node = BootstrapNode(host = "tox.example.org", port = 33445, publicKey = "AB".repeat(32))
        val encoded = encodeCustomBootstrapNodes(listOf(node))
        assertEquals(listOf(node), decodeCustomBootstrapNodes(encoded))
        // custom nodes remain when community nodes are disabled
        assertEquals(listOf(node), activeBootstrapNodes(true, encoded))
        // and are appended after community nodes otherwise
        val active = activeBootstrapNodes(false, encoded)
        assertEquals(CommunityBootstrapNodes.nodes.size + 1, active.size)
        assertEquals(node, active.last())
    }

    @Test
    fun `decode skips malformed lines`() {
        val text = "bad-line\nhost|notaport|key\nhost|33445|" + "CD".repeat(32) + "\n"
        val decoded = decodeCustomBootstrapNodes(text)
        assertEquals(1, decoded.size)
        assertEquals(33445, decoded.first().port)
    }

    @Test
    fun `input validation catches host port and key mistakes`() {
        val goodKey = "ab".repeat(32)
        assertTrue(parseBootstrapNodeInput("", "33445", goodKey).isFailure)
        assertTrue(parseBootstrapNodeInput("bad host", "33445", goodKey).isFailure)
        assertTrue(parseBootstrapNodeInput("tox.example.org", "0", goodKey).isFailure)
        assertTrue(parseBootstrapNodeInput("tox.example.org", "70000", goodKey).isFailure)
        assertTrue(parseBootstrapNodeInput("tox.example.org", "33445", "xyz").isFailure)
        assertTrue(parseBootstrapNodeInput("tox.example.org", "33445", "G".repeat(64)).isFailure)

        val ok = parseBootstrapNodeInput(" tox.example.org ", "33445", goodKey)
        assertTrue(ok.isSuccess)
        val node = ok.getOrThrow()
        assertEquals("tox.example.org", node.host)
        assertEquals(33445, node.port)
        assertEquals(goodKey.uppercase(), node.publicKey)
    }
}