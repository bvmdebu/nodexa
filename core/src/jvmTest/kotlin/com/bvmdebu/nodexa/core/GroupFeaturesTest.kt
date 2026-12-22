package com.bvmdebu.nodexa.core

import com.bvmdebu.nodexa.core.model.FileTransferState
import com.bvmdebu.nodexa.core.model.GroupRoles
import com.bvmdebu.nodexa.core.model.MessageKind
import com.bvmdebu.nodexa.core.store.InMemoryNodexaStorage
import com.bvmdebu.nodexa.core.tox.StubToxClient
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class GroupFeaturesTest {

    @Test
    fun `role management permissions`() {
        assertTrue(GroupRoles.canManage("owner", "moderator"))
        assertTrue(GroupRoles.canManage("owner", "member"))
        assertTrue(GroupRoles.canManage("moderator", "member"))
        assertTrue(GroupRoles.canManage("moderator", "observer"))
        assertFalse(GroupRoles.canManage("moderator", "moderator"))
        assertFalse(GroupRoles.canManage("moderator", "owner"))
        assertFalse(GroupRoles.canManage("member", "observer"))
        assertFalse(GroupRoles.canManage("observer", "member"))
        assertFalse(GroupRoles.canManage("owner", "owner"))
        assertEquals("Moderator", GroupRoles.label("moderator"))
        assertEquals("Observer", GroupRoles.label("observer"))
        assertEquals("Member", GroupRoles.label("bogus"))
    }

    @Test
    fun `owner edits group profile and non-owners are rejected`() = runBlocking {
        val client = SeededStubClient(InMemoryNodexaStorage())
        client.start()
        client.updateGroupProfile(
            groupId = "g1",
            name = "Weekend Trip 2",
            topic = "New topic",
            description = "New description",
            greeting = "Hello hikers",
            avatarKey = "forest",
        ).getOrThrow()
        val g1 = client.contacts.value.first { it.id == "g1" }
        assertEquals("Weekend Trip 2", g1.name)
        assertEquals("New topic", g1.topic)
        assertEquals("New description", g1.about)
        assertEquals("Hello hikers", g1.greeting)
        assertEquals("forest", g1.avatarKey)

        // Accept the invite to g3 where we are only a member.
        client.acceptGroupInvite(client.groupInvites.value.first().id).getOrThrow()
        assertTrue(
            client.updateGroupProfile("g3", "Hacked", "", "", "", null).isFailure,
        )
    }

    @Test
    fun `owner changes roles and kicks members with system notes`() = runBlocking {
        val client = SeededStubClient(InMemoryNodexaStorage())
        client.start()
        client.setGroupMemberRole("g1", "c2", GroupRoles.OBSERVER).getOrThrow()
        assertEquals("observer", client.groupMembers.value.getValue("g1").first { it.contactId == "c2" }.role)
        assertTrue(client.messages.value.getValue("g1").any { it.kind == MessageKind.SYSTEM && it.text.contains("observer") })
        assertTrue(client.setGroupMemberRole("g1", "me", GroupRoles.MEMBER).isFailure)
        assertTrue(client.setGroupMemberRole("g1", "c2", GroupRoles.OWNER).isFailure)

        client.removeGroupMember("g1", "c2").getOrThrow()
        assertTrue(client.groupMembers.value.getValue("g1").none { it.contactId == "c2" })
        assertTrue(client.messages.value.getValue("g1").any { it.kind == MessageKind.SYSTEM && it.text.contains("removed Bob") })
        assertTrue(client.removeGroupMember("g1", "c1").isSuccess)
    }

    @Test
    fun `inviting a friend posts a system note and the group greeting`() = runBlocking {
        val client = SeededStubClient(InMemoryNodexaStorage())
        client.start()
        client.createGroup("Trail Crew").getOrThrow()
        val groupId = client.contacts.value.first { it.isGroup && it.name == "Trail Crew" }.id
        client.updateGroupProfile(groupId, "Trail Crew", "Trails", "Weekend hikes", "Welcome aboard!", null).getOrThrow()
        client.inviteToGroup(groupId, "c1").getOrThrow()
        val msgs = client.messages.value.getValue(groupId)
        assertTrue(msgs.any { it.kind == MessageKind.SYSTEM && it.text.contains("You added Alice") })
        assertTrue(msgs.any { it.kind == MessageKind.TEXT && it.text == "Welcome aboard!" && it.sentByMe })
    }

    @Test
    fun `private message from group creates a direct chat peer`() = runBlocking {
        val client = SeededStubClient(InMemoryNodexaStorage())
        client.start()
        assertEquals("c1", client.openPrivateChat("g1", "c1").getOrThrow())
        assertEquals("u1", client.openPrivateChat("g2", "u1").getOrThrow())
        val peer = client.contacts.value.firstOrNull { it.id == "u1" }
        assertNotNull(peer)
        assertFalse(peer.isGroup)
        assertEquals("Priya", peer.name)
        assertTrue(client.openPrivateChat("g1", "me").isFailure)
        assertTrue(client.openPrivateChat("g1", "u1").isFailure)
    }

    @Test
    fun `group file transfer is resumable and hash verified`() = runBlocking {
        val client = SeededStubClient(InMemoryNodexaStorage())
        client.start()
        client.sendFile("g1", "group-plan.pdf", 8_000L)
        val transfer = client.transfers.value.values.last()
        assertEquals(64, transfer.sha256.length)
        delay(600)
        val active = client.transfers.value.getValue(transfer.id)
        assertTrue(active.progressBytes > 0)
        client.pauseTransfer(transfer.id)
        val paused = client.transfers.value.getValue(transfer.id)
        assertEquals(FileTransferState.PAUSED, paused.state)
        delay(600)
        assertEquals(paused.progressBytes, client.transfers.value.getValue(transfer.id).progressBytes)

        client.resumeTransfer(transfer.id)
        var done = client.transfers.value.getValue(transfer.id)
        var waited = 0
        while (done.state != FileTransferState.DONE && waited < 4_000) {
            delay(200)
            waited += 200
            done = client.transfers.value.getValue(transfer.id)
        }
        assertEquals(FileTransferState.DONE, done.state)
        assertTrue(done.verified)
        assertEquals(8_000L, done.progressBytes)
    }

    @Test
    fun `persist group peerlist option controls snapshot caching`() = runBlocking {
        val storage = InMemoryNodexaStorage()
        val first = SeededStubClient(storage)
        first.start()
        assertTrue(first.groupMembers.value.isNotEmpty())

        val restored = SeededStubClient(storage)
        restored.start()
        assertTrue(restored.groupMembers.value.isNotEmpty())

        restored.saveSettings(restored.settings.value.copy(persistGroupPeerlist = false))
        val wiped = SeededStubClient(storage)
        wiped.start()
        assertTrue(wiped.groupMembers.value.isEmpty())
    }
}
