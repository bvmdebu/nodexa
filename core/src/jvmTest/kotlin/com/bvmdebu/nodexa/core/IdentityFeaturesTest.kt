package com.bvmdebu.nodexa.core

import com.bvmdebu.nodexa.core.model.Contact
import com.bvmdebu.nodexa.core.model.Presence
import com.bvmdebu.nodexa.core.model.ToxId
import com.bvmdebu.nodexa.core.model.ToxProfile
import com.bvmdebu.nodexa.core.model.ToxSavePayload
import com.bvmdebu.nodexa.core.model.decodeProfiles
import com.bvmdebu.nodexa.core.model.decodeToxSavePayload
import com.bvmdebu.nodexa.core.model.displayName
import com.bvmdebu.nodexa.core.model.encodeProfiles
import com.bvmdebu.nodexa.core.model.encodeToxSavePayload
import com.bvmdebu.nodexa.core.store.InMemoryNodexaStorage
import com.bvmdebu.nodexa.core.tox.StubToxClient
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IdentityFeaturesTest {

    @Test
    fun `nospam regeneration keeps the public key and updates the checksum`() {
        val original = ToxId.parse("4E6F6465786144656D6F546F784964466F7253747562436C69656E7430313233343536373839").getOrThrow()
        val rotated = ToxId.withNospam(original.publicKey, "A1B2C3D4").getOrThrow()
        assertEquals(original.publicKey, rotated.publicKey)
        assertEquals("A1B2C3D4", rotated.nospam)
        assertNotEquals(original.value, rotated.value)
        assertEquals(ToxId.checksum(rotated.value.take(72)), rotated.checksum)
        assertEquals(rotated, ToxId.parse(rotated.value).getOrThrow())
    }

    @Test
    fun `tox id parser accepts tox links and random nospam is eight hex chars`() {
        val id = ToxId.parse("tox:4E6F6465786144656D6F546F784964466F7253747562436C69656E7430313233343536373839").getOrThrow()
        assertEquals(76, id.value.length)
        val nospam = ToxId.randomNospam()
        assertEquals(8, nospam.length)
        assertTrue(nospam.all { it.toString().toIntOrNull(16) != null })
        assertTrue(ToxId.withNospam("nothex", "AABBCCDD").isFailure)
    }

    @Test
    fun `presence auto away triggers after the timeout`() {
        assertEquals(Presence.AWAY, Presence.normalize("away"))
        assertEquals(Presence.ONLINE, Presence.normalize("unknown"))
        assertTrue(Presence.shouldAutoAway(now = 10_000L, lastActivityAt = 5_000L, timeoutMs = 1_000L))
        assertFalse(Presence.shouldAutoAway(now = 10_000L, lastActivityAt = 9_500L, timeoutMs = 1_000L))
        assertTrue(Presence.shouldAutoAway(now = 11_000L, lastActivityAt = 10_000L, timeoutMs = 1_000L))
        assertFalse(Presence.shouldAutoAway(now = 10_000L, lastActivityAt = 0L, timeoutMs = 1_000L))
        assertFalse(Presence.shouldAutoAway(now = 10_000L, lastActivityAt = 5_000L, timeoutMs = 0L))
    }

    @Test
    fun `profile and tox save codecs escape separators and newlines`() {
        val profile = ToxProfile(
            id = "p1",
            name = "Sam | Studio",
            about = "Line one\nLine two",
            toxId = "4E6F6465786144656D6F546F784964466F7253747562436C69656E7430313233343536373839",
            avatarKey = "sunset",
            presence = "Busy",
        )
        val contacts = listOf(
            Contact(
                id = "c9",
                name = "Eve | Ops",
                lastSeen = null,
                connectionStatus = com.bvmdebu.nodexa.core.model.ConnectionStatus.CONNECTED,
                about = "Ops\nlead",
                alias = "Eve",
                favorite = true,
                avatarKey = "mint",
            ),
        )
        val decodedProfiles = decodeProfiles(encodeProfiles(listOf(profile)))
        assertEquals(listOf(profile), decodedProfiles)
        val payload = decodeToxSavePayload(encodeToxSavePayload(ToxSavePayload(profile, contacts)))
        assertNotNull(payload)
        assertEquals(profile, payload.profile)
        assertEquals(1, payload.contacts.size)
        assertEquals("Eve", payload.contacts.first().alias)
        assertTrue(payload.contacts.first().favorite)
        assertEquals("mint", payload.contacts.first().avatarKey)
        assertNull(decodeToxSavePayload("garbage"))
    }

    @Test
    fun `alias overrides display name`() {
        val contact = Contact("c1", "Alice", null, com.bvmdebu.nodexa.core.model.ConnectionStatus.CONNECTED, alias = "Ali")
        assertEquals("Ali", contact.displayName)
        assertEquals("Alice", contact.copy(alias = "  ").displayName)
        assertEquals("Alice", contact.copy(alias = null).displayName)
    }

    @Test
    fun `offline profile supports presence avatar nospam and alias`() = runBlocking {
        val client = SeededStubClient(InMemoryNodexaStorage())
        client.start()
        val before = client.toxId.value!!.value
        client.setPresence("Busy")
        assertEquals("Busy", client.settings.value.myPresence)
        assertEquals("Busy", client.profiles.value.first().presence)

        client.setMyAvatar("sunset")
        assertEquals("sunset", client.settings.value.myAvatarKey)
        assertEquals("sunset", client.profiles.value.first().avatarKey)

        val rotated = client.regenerateNospam().getOrThrow()
        assertNotEquals(before, rotated)
        assertEquals(rotated, client.toxId.value!!.value)
        assertEquals(before.take(64), rotated.take(64))

        client.setContactAlias("c1", "Ali")
        client.setFavorite("c1", true)
        val alice = client.contacts.value.first { it.id == "c1" }
        assertEquals("Ali", alice.displayName)
        assertTrue(alice.favorite)
        client.setContactAlias("c1", null)
        assertEquals("Alice", client.contacts.value.first { it.id == "c1" }.displayName)
    }

    @Test
    fun `accept request injects greeting and request message is capped`() = runBlocking {
        val client = SeededStubClient(InMemoryNodexaStorage())
        client.start()
        val tooLong = client.addContact("4E6F6465786144656D6F546F784964466F7253747562436C69656E7430313233343536373839", "x".repeat(301))
        assertTrue(tooLong.isFailure)

        val request = client.friendRequests.value.first()
        val id = request.publicKey.takeLast(12)
        client.acceptRequest(request.id)
        assertTrue(client.messages.value.getValue(id).any { it.text == request.message && !it.sentByMe })
    }

    @Test
    fun `remove contact can keep local history`() = runBlocking {
        val client = SeededStubClient(InMemoryNodexaStorage())
        client.start()
        client.removeContact("c1", keepHistory = true)
        assertTrue(client.contacts.value.none { it.id == "c1" })
        assertTrue(client.messages.value["c1"].orEmpty().isNotEmpty())

        client.removeContact("c2")
        assertTrue(client.messages.value["c2"].orEmpty().isEmpty())
    }

    @Test
    fun `create switch and delete profiles`() = runBlocking {
        val client = SeededStubClient(InMemoryNodexaStorage())
        client.start()
        val primaryId = client.profiles.value.first().id
        val primaryToxId = client.toxId.value!!.value
        val created = client.createProfile("Work").getOrThrow()
        assertEquals(2, client.profiles.value.size)
        assertEquals(created, client.settings.value.activeProfileId)
        assertEquals("Work", client.myName.value)
        assertNotEquals(primaryToxId, client.toxId.value!!.value)

        assertTrue(client.deleteProfile(created).isFailure)
        client.switchProfile(primaryId).getOrThrow()
        assertEquals(primaryToxId, client.toxId.value!!.value)
        client.deleteProfile(created).getOrThrow()
        assertEquals(1, client.profiles.value.size)
    }

    @Test
    fun `tox save export and import round trips with password`() = runBlocking {
        val client = SeededStubClient(InMemoryNodexaStorage())
        client.start()
        client.setContactAlias("c1", "Ali")
        val saved = client.exportToxSave("secret123").getOrThrow()
        assertTrue(saved.startsWith("NODEXA-TOX-SAVE-1:"))

        assertTrue(client.importToxSave(saved, "wrong-pass").isFailure)
        assertEquals("Ali", client.contacts.value.first { it.id == "c1" }.alias)

        val fresh = SeededStubClient(InMemoryNodexaStorage())
        fresh.start()
        fresh.importToxSave(saved, "secret123").getOrThrow()
        assertEquals(client.toxId.value!!.value, fresh.toxId.value!!.value)
        assertEquals("Ali", fresh.contacts.value.first { it.id == "c1" }.alias)
        assertTrue(fresh.contacts.value.none { it.isGroup })
    }
}
