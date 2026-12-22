package com.bvmdebu.nodexa.core

import com.bvmdebu.nodexa.core.model.AutoAcceptPolicy
import com.bvmdebu.nodexa.core.model.ChatMessage
import com.bvmdebu.nodexa.core.model.ConnectionStatus
import com.bvmdebu.nodexa.core.model.Contact
import com.bvmdebu.nodexa.core.model.FileTransferState
import com.bvmdebu.nodexa.core.model.MessageKind
import com.bvmdebu.nodexa.core.model.MessageState
import com.bvmdebu.nodexa.core.model.NodexaSettings
import com.bvmdebu.nodexa.core.model.actionMessageBody
import com.bvmdebu.nodexa.core.model.exportChatAsJson
import com.bvmdebu.nodexa.core.model.exportChatAsText
import com.bvmdebu.nodexa.core.model.isActionMessage
import com.bvmdebu.nodexa.core.model.transferStats
import com.bvmdebu.nodexa.core.model.uniqueFileName
import com.bvmdebu.nodexa.core.store.InMemoryNodexaStorage
import com.bvmdebu.nodexa.core.store.NodexaSnapshot
import com.bvmdebu.nodexa.core.store.SnapshotCodec
import com.bvmdebu.nodexa.core.store.settingsFromFieldMap
import com.bvmdebu.nodexa.core.tox.StubToxClient
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ChatFeaturesTest {

    @Test
    fun `action messages are detected and unmasked`() {
        assertTrue(isActionMessage("/me waves hello"))
        assertFalse(isActionMessage("/me "))
        assertFalse(isActionMessage("hello /me"))
        assertEquals("waves hello", actionMessageBody("/me waves hello"))
        assertEquals("plain text", actionMessageBody("plain text"))
    }

    @Test
    fun `unique file names get numbered suffixes`() {
        val existing = listOf("photo.jpg", "Photo (1).jpg", "notes.txt", null)
        assertEquals("other.jpg", uniqueFileName("other.jpg", existing))
        assertEquals("photo (2).jpg", uniqueFileName("photo.jpg", existing))
        assertEquals("notes (1).txt", uniqueFileName("notes.txt", existing))
        assertEquals("archive (1)", uniqueFileName("archive", listOf("archive")))
        assertEquals("file", uniqueFileName("   ", existing))
    }

    @Test
    fun `transfer stats computes eta rounded up`() {
        val stats = transferStats(progressBytes = 250, sizeBytes = 1000, bytesPerSecond = 100)
        assertEquals(100L, stats.bytesPerSecond)
        assertEquals(8L, stats.etaSeconds)
        assertNull(transferStats(1000, 1000, 100).etaSeconds)
        assertNull(transferStats(0, 1000, 0).etaSeconds)
        assertEquals(0L, transferStats(0, 0, -5).bytesPerSecond)
    }

    @Test
    fun `auto accept policy normalizes and matches kinds`() {
        assertEquals(AutoAcceptPolicy.NONE, AutoAcceptPolicy.normalize("nonsense"))
        assertEquals(AutoAcceptPolicy.IMAGES, AutoAcceptPolicy.normalize("images"))
        assertEquals(AutoAcceptPolicy.ALL, AutoAcceptPolicy.normalize("ALL"))
        assertFalse(AutoAcceptPolicy.shouldAutoAccept("None", MessageKind.IMAGE))
        assertTrue(AutoAcceptPolicy.shouldAutoAccept("Images", MessageKind.IMAGE))
        assertFalse(AutoAcceptPolicy.shouldAutoAccept("Images", MessageKind.VIDEO))
        assertTrue(AutoAcceptPolicy.shouldAutoAccept("All", MessageKind.FILE))
        assertTrue(AutoAcceptPolicy.shouldAutoAccept("All", MessageKind.VOICE))
    }

    @Test
    fun `legacy auto download setting maps onto the new policy`() {
        assertEquals(AutoAcceptPolicy.ALL, settingsFromFieldMap(mapOf("autoDownloadMedia" to "true")).autoAcceptPolicy)
        assertEquals(AutoAcceptPolicy.NONE, settingsFromFieldMap(mapOf("autoDownloadMedia" to "false")).autoAcceptPolicy)
        assertEquals(
            AutoAcceptPolicy.IMAGES,
            settingsFromFieldMap(mapOf("autoAcceptPolicy" to "Images", "autoDownloadMedia" to "true")).autoAcceptPolicy,
        )
    }

    @Test
    fun `exports produce text and json transcripts`() {
        val messages = listOf(
            ChatMessage(
                "m1", "g1", "Hello \"world\"\nline2", false, 1_700_000_000_000, MessageState.READ,
                senderId = "c1", senderName = "Alice",
            ),
            ChatMessage("m2", "g1", "/me waves", true, 1_700_000_060_000, MessageState.SENT),
        )
        val text = exportChatAsText("Weekend Trip", messages, exportedAt = 1_700_000_100_000)
        assertTrue(text.startsWith("Chat with Weekend Trip (2 messages)"))
        assertTrue(text.contains("Alice (read): Hello \"world\""))
        assertTrue(text.contains("You (sent): waves"))

        val json = exportChatAsJson("Weekend Trip", messages, exportedAt = 1_700_000_100_000)
        assertTrue(json.contains("\"contact\": \"Weekend Trip\""))
        assertTrue(json.contains("\"text\": \"Hello \\\"world\\\"\\nline2\""))
        assertTrue(json.contains("\"senderName\": \"Alice\""))
        assertTrue(json.contains("\"from\": \"You\""))
        assertEquals(json.count { it == '{' }, json.count { it == '}' })
        assertEquals(json.count { it == '[' }, json.count { it == ']' })
    }

    @Test
    fun `group seed messages and replies carry sender identity`() = runBlocking {
        val client = SeededStubClient(InMemoryNodexaStorage())
        client.start()
        val g1 = client.messages.value.getValue("g1")
        assertTrue(g1.filter { !it.sentByMe }.all { it.senderId != null && it.senderName != null })

        client.sendMessage("g1", "hello group")
        delay(5000)
        val reply = client.messages.value.getValue("g1").last()
        assertFalse(reply.sentByMe)
        assertTrue(reply.senderId != null)
        assertTrue(reply.senderName != null)
    }

    @Test
    fun `offline messages queue and flush when the peer reconnects`() = runBlocking {
        val storage = InMemoryNodexaStorage()
        val client = SeededStubClient(storage)
        client.start()
        client.blockContact("c1")
        client.sendMessage("c1", "queued while offline")
        val queued = client.messages.value.getValue("c1").last()
        assertEquals(MessageState.SENDING, queued.state)

        client.unblockContact("c1")
        delay(900)
        val flushed = client.messages.value.getValue("c1").first { it.id == queued.id }
        assertTrue(flushed.state != MessageState.SENDING)
    }

    @Test
    fun `offline file transfers wait for reconnect`() = runBlocking {
        val client = SeededStubClient(InMemoryNodexaStorage())
        client.start()
        client.blockContact("c1")
        client.sendFile("c1", "report.pdf", 8_000L)
        val transfer = client.transfers.value.values.last()
        assertEquals(FileTransferState.PENDING, transfer.state)
        assertEquals(MessageState.SENDING, client.messages.value.getValue("c1").last().state)

        client.unblockContact("c1")
        delay(900)
        val started = client.transfers.value.getValue(transfer.id)
        assertTrue(started.state == FileTransferState.ACTIVE || started.state == FileTransferState.DONE)
    }

    @Test
    fun `duplicate attachment names are numbered`() = runBlocking {
        val client = SeededStubClient(InMemoryNodexaStorage())
        client.start()
        client.sendFile("c1", "photo.jpg", 1_000L)
        client.sendFile("c1", "photo.jpg", 1_000L)
        val names = client.messages.value.getValue("c1")
            .filter { it.kind == MessageKind.FILE }
            .mapNotNull { it.attachmentName }
        assertTrue("photo.jpg" in names)
        assertTrue("photo (1).jpg" in names)
    }

    @Test
    fun `sender fields and auto accept policy survive snapshot round trip`() = runBlocking {
        val storage = InMemoryNodexaStorage()
        val original = SeededStubClient(storage)
        original.start()
        original.saveSettings(original.settings.value.copy(autoAcceptPolicy = "Images"))

        val restored = SeededStubClient(storage)
        restored.start()
        assertEquals("Images", restored.settings.value.autoAcceptPolicy)
        val m11 = restored.messages.value.getValue("g1").first { it.id == "m11" }
        assertEquals("Alice", m11.senderName)
        assertEquals("c1", m11.senderId)
    }

    @Test
    fun `snapshot codec round trips sender fields and auto accept policy`() {
        val snapshot = NodexaSnapshot(
            contacts = listOf(
                Contact("g1", "Weekend Trip", null, ConnectionStatus.CONNECTED, isGroup = true, memberCount = 5),
            ),
            messages = mapOf(
                "g1" to listOf(
                    ChatMessage(
                        "m1", "g1", "hi", false, 42L, MessageState.READ,
                        senderId = "c1", senderName = "Alice",
                    ),
                ),
            ),
            friendRequests = emptyList(),
            hubPosts = emptyList(),
            stories = emptyList(),
            callLog = emptyList(),
            unread = emptyMap(),
            myName = "Me",
            myAbout = "About",
            settings = NodexaSettings(autoAcceptPolicy = "Images"),
        )
        val decoded = SnapshotCodec.decode(SnapshotCodec.encode(snapshot))
        val message = decoded.messages.getValue("g1").single()
        assertEquals("c1", message.senderId)
        assertEquals("Alice", message.senderName)
        assertEquals("Images", decoded.settings.autoAcceptPolicy)
    }
}
