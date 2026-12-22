package com.bvmdebu.nodexa.core

import com.bvmdebu.nodexa.core.model.ConnectionStatus
import com.bvmdebu.nodexa.core.model.FileTransferState
import com.bvmdebu.nodexa.core.model.ToxOptions
import com.bvmdebu.nodexa.core.model.mediaStorageFileName
import com.bvmdebu.nodexa.core.store.InMemoryNodexaStorage
import com.bvmdebu.nodexa.core.tox.NativeToxClient
import com.bvmdebu.nodexa.core.tox.ToxNativeLoader
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** First real P2P test: two c-toxcore instances talk directly, no stub protocol. */
class NativeP2PTest {

    private suspend fun waitUntil(timeoutMs: Long, condition: () -> Boolean): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (condition()) return true
            delay(50)
        }
        return condition()
    }

    @Test
    fun `two native toxcore clients exchange request message and file over lan`() = runBlocking {
        assertNotNull(ToxNativeLoader.library, "native libnodexa_tox.so bridge must load")
        val dirA = Files.createTempDirectory("nodexa-a").toFile()
        val dirB = Files.createTempDirectory("nodexa-b").toFile()
        val a = NativeToxClient(InMemoryNodexaStorage(), dirA, bootstrapNetwork = true)
        val b = NativeToxClient(InMemoryNodexaStorage(), dirB, bootstrapNetwork = true)
        try {
            a.start(ToxOptions(localDiscovery = true))
            b.start(ToxOptions(localDiscovery = true))
            val idA = a.toxId.value!!.value
            val idB = b.toxId.value!!.value
            assertEquals(76, idA.length)
            assertEquals(76, idB.length)
            assertTrue(a.contacts.value.isEmpty(), "fresh native identity has no demo contacts")

            a.addContact(idB, "Hello from A").getOrThrow()
            assertTrue(waitUntil(20_000) { b.friendRequests.value.isNotEmpty() }, "B should receive the friend request")
            val request = b.friendRequests.value.first()
            assertEquals("Hello from A", request.message)
            b.acceptRequest(request.id).getOrThrow()

            val pubA = a.toxId.value!!.publicKey
            val pubB = b.toxId.value!!.publicKey
            assertEquals(pubB, a.contacts.value.first().id)
            assertEquals(pubA, b.contacts.value.first().id)
            assertTrue(
                waitUntil(20_000) {
                    a.contacts.value.firstOrNull { it.id == pubB }?.connectionStatus == ConnectionStatus.CONNECTED &&
                        b.contacts.value.firstOrNull { it.id == pubA }?.connectionStatus == ConnectionStatus.CONNECTED
                },
                "friends should become CONNECTED via local discovery",
            )

            a.addHubPost("Permanent story over tox", mediaLabel = "File", attachmentName = "notes.txt").getOrThrow()
            assertTrue(
                waitUntil(10_000) { b.hubPosts.value.any { it.author == a.myName.value && it.text == "Permanent story over tox" } },
                "story/post should sync over the real transport",
            )
            a.addStory("Status over tox", mediaLabel = "Photo", attachmentName = "p.jpg").getOrThrow()
            assertTrue(
                waitUntil(10_000) { b.stories.value.any { it.author == a.myName.value && it.text == "Status over tox" } },
                "status should sync over the real transport",
            )

            a.sendMessage(pubB, "Ping over real toxcore")
            assertTrue(waitUntil(10_000) { b.messages.value[pubA].orEmpty().any { it.text == "Ping over real toxcore" } })
            b.sendMessage(pubA, "Pong")
            assertTrue(waitUntil(10_000) { a.messages.value[pubB].orEmpty().any { it.text == "Pong" } })
            assertTrue(
                waitUntil(10_000) {
                    a.messages.value[pubB].orEmpty().any { it.text == "Ping over real toxcore" && it.state == com.bvmdebu.nodexa.core.model.MessageState.READ }
                },
                "read receipt should promote the sent message to READ",
            )

            val payload = ByteArray(9000) { (it * 37 % 251).toByte() }
            val mediaDir = File(System.getProperty("user.home") ?: ".", ".nodexa/media").apply { mkdirs() }
            val receivedFile = File(mediaDir, mediaStorageFileName("sync-test.bin"))
            receivedFile.delete()
            a.sendFileWithData(pubB, "sync-test.bin", payload)
            assertTrue(
                waitUntil(20_000) { b.transfers.value.values.any { it.state == FileTransferState.DONE && it.verified } },
                "B should finish receiving the file",
            )
            assertTrue(
                waitUntil(20_000) { a.transfers.value.values.any { it.state == FileTransferState.DONE && it.verified } },
                "A should finish sending the file",
            )
            assertTrue(waitUntil(5_000) { receivedFile.isFile && receivedFile.length() == payload.size.toLong() }, "received file bytes should be stored")
            assertTrue(receivedFile.readBytes().contentEquals(payload), "received bytes should match the sent payload")
            receivedFile.delete()

            a.createGroup("Native NGC room").getOrThrow()
            val groupId = a.contacts.value.last { it.isGroup }.id
            a.inviteToGroup(groupId, pubB).getOrThrow()
            assertTrue(waitUntil(15_000) { b.groupInvites.value.isNotEmpty() }, "B should receive native invite")
            val invite = b.groupInvites.value.first()
            b.acceptGroupInvite(invite.id).getOrThrow()
            delay(5_000)
            var gotGroupMsg = false
            val deadline = System.currentTimeMillis() + 20_000
            while (System.currentTimeMillis() < deadline && !gotGroupMsg) {
                a.sendMessage(groupId, "Hello native NGC group")
                if (waitUntil(1_500) { b.messages.value[invite.groupId].orEmpty().any { it.text == "Hello native NGC group" } }) gotGroupMsg = true
            }
            assertTrue(gotGroupMsg, "B should receive real NGC group message")
            val groupFile = File(mediaDir, mediaStorageFileName("group-notes.bin"))
            groupFile.delete()
            val groupPayload = ByteArray(2500) { (it * 13 % 251).toByte() }
            a.sendFileWithData(groupId, "group-notes.bin", groupPayload)
            assertTrue(
                waitUntil(15_000) { groupFile.isFile && groupFile.readBytes().contentEquals(groupPayload) },
                "B should receive NGC group file chunks and save bytes",
            )
            groupFile.delete()
            Unit
        } finally {
            runCatching { a.stop() }
            runCatching { b.stop() }
            dirA.deleteRecursively()
            dirB.deleteRecursively()
        }
    }
}
