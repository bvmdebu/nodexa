package com.bvmdebu.nodexa.core

import com.bvmdebu.nodexa.core.model.ConnectionStatus
import com.bvmdebu.nodexa.core.model.HubPost
import com.bvmdebu.nodexa.core.store.InMemoryNodexaStorage
import com.bvmdebu.nodexa.core.store.SqlNodexaStorage
import com.bvmdebu.nodexa.core.tox.StubToxClient
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class StubClientFeatureTest {

    private val client = SeededStubClient(InMemoryNodexaStorage())

    private val valid =
        "4E6F6465786144656D6F546F784964466F7253747562436C69656E7430313233343536373839"

    @Test
    fun addContactRejectsInvalidId() = runBlocking {
        val result = client.addContact("nothex", "hi")
        assertTrue(result.isFailure)
    }

    @Test
    fun addContactAddsFriendWithTruncatedId() = runBlocking {
        client.start()
        val before = client.contacts.value.size
        client.addContact(valid, "hi")
        val after = client.contacts.value.size
        assertEquals(before + 1, after)
        assertEquals("3839", client.contacts.value.last().name.takeLast(4))
    }

    @Test
    fun blockAndUnblock() = runBlocking {
        client.start()
        client.blockContact("c1")
        assertEquals(true, client.contacts.value.first { it.id == "c1" }.blocked)
        client.unblockContact("c1")
        assertEquals(false, client.contacts.value.first { it.id == "c1" }.blocked)
    }

    @Test
    fun archiveAndUnarchive() = runBlocking {
        client.start()
        client.archiveContact("c2")
        assertEquals(true, client.contacts.value.first { it.id == "c2" }.archived)
        client.unarchiveContact("c2")
        assertEquals(false, client.contacts.value.first { it.id == "c2" }.archived)
    }

    @Test
    fun createGroupRequiresName() = runBlocking {
        assertTrue(client.createGroup("  ").isFailure)
        client.start()
        assertTrue(client.createGroup("Gamers").isSuccess)
        val group = client.contacts.value.first { it.isGroup && it.name == "Gamers" }
        assertEquals(1, group.memberCount)
    }

    @Test
    fun acceptRequestAddsContactAndRemovesRequest() = runBlocking {
        client.start()
        val requests = client.friendRequests.value
        assertEquals(1, requests.size)
        client.acceptRequest(requests.first().id)
        assertEquals(0, client.friendRequests.value.size)
    }

    @Test
    fun hubPostsCanAddAndLike() = runBlocking {
        client.start()
        val before = client.hubPosts.value.size
        client.addHubPost("Hello hub")
        assertEquals(before + 1, client.hubPosts.value.size)
        val post = client.hubPosts.value.first()
        client.likeHubPost(post.id)
        assertTrue(client.hubPosts.value.first() is HubPost)
        assertEquals(post.likes + 1, client.hubPosts.value.first().likes)
    }

    @Test
    fun connectionGoesOnlineOnStart() = runBlocking {
        client.start()
        assertEquals(ConnectionStatus.CONNECTED, client.connectionStatus.value)
    }
}

class StubClientParityTest {

    @Test
    fun unreadClearsWhenChatOpens() = runBlocking {
        val client = SeededStubClient(InMemoryNodexaStorage())
        client.start()
        // Bob starts with a seeded unread count of 1.
        assertEquals(1, client.unreadCounts.value["c2"])
        client.clearUnread("c2")
        assertFalse(client.unreadCounts.value.containsKey("c2"))
    }

    @Test
    fun sendMessageRecordsReplyQuote() = runBlocking {
        val client = SeededStubClient(InMemoryNodexaStorage())
        client.start()
        val target = client.messages.value["c1"]!!.first()
        client.sendMessage("c1", "On it", replyToId = target.id)
        val sent = client.messages.value["c1"]!!.last()
        assertEquals(target.text, sent.replyToText)
    }

    @Test
    fun callLogRecordsEndedCall() = runBlocking {
        val client = SeededStubClient(InMemoryNodexaStorage())
        client.start()
        assertTrue(client.startCall("c1", video = false).isSuccess)
        client.answerCall()
        client.endCall()
        val record = client.callLog.value.firstOrNull()
        assertNotNull(record)
        assertEquals("c1", record.contactId)
        assertTrue(record.answered)
        assertTrue(record.outgoing)
    }

    @Test
    fun incomingCallSimulationIsRingingAndIncoming() = runBlocking {
        val client = SeededStubClient(InMemoryNodexaStorage())
        client.start()
        client.simulateIncomingCall()
        val call = client.calls.value
        assertNotNull(call)
        assertFalse(call.outgoing)
    }
}

class StorageTest {

    @Test
    fun inMemoryStorageRoundTripsSnapshot() = runBlocking {
        val storage = InMemoryNodexaStorage()
        val client = SeededStubClient(InMemoryNodexaStorage())
        client.start()
        client.sendMessage("c1", "persist me")
        storage.save(
            com.bvmdebu.nodexa.core.store.NodexaSnapshot(
                contacts = client.contacts.value,
                messages = client.messages.value,
                friendRequests = client.friendRequests.value,
                hubPosts = client.hubPosts.value,
                stories = client.stories.value,
                callLog = client.callLog.value,
                unread = client.unreadCounts.value,
                myName = client.myName.value,
                myAbout = client.myAbout.value,
            ),
        )
        val restored = storage.load()
        assertNotNull(restored)
        assertEquals(client.contacts.value, restored.contacts)
        assertTrue(restored.messages["c1"]!!.any { it.text == "persist me" })
    }

    @Test
    fun sqlStorageRoundTripsThroughJdbcDriver() = runBlocking {
        val storage = SqlNodexaStorage(
            com.bvmdebu.nodexa.core.store.NodexaDb(
                app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver(
                    "jdbc:sqlite::memory:",
                    schema = com.bvmdebu.nodexa.core.store.NodexaDb.Schema,
                ),
            ),
        )
        val client = SeededStubClient(InMemoryNodexaStorage())
        client.start()
        client.sendMessage("c1", "sql round trip")
        storage.save(
            com.bvmdebu.nodexa.core.store.NodexaSnapshot(
                contacts = client.contacts.value,
                messages = client.messages.value,
                friendRequests = client.friendRequests.value,
                hubPosts = client.hubPosts.value,
                stories = client.stories.value,
                callLog = client.callLog.value,
                unread = client.unreadCounts.value,
                myName = client.myName.value,
                myAbout = client.myAbout.value,
            ),
        )
        // Reload into a fresh client instance to simulate an app restart.
        val fresh = SeededStubClient(storage)
        fresh.start()
        assertTrue(fresh.messages.value["c1"]!!.any { it.text == "sql round trip" })
    }

    @Test
    fun appearanceSettingRoundTripsThroughSqlStorage() = runBlocking {
        val storage = SqlNodexaStorage(
            com.bvmdebu.nodexa.core.store.NodexaDb(
                app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver(
                    "jdbc:sqlite::memory:",
                    schema = com.bvmdebu.nodexa.core.store.NodexaDb.Schema,
                ),
            ),
        )
        val client = SeededStubClient(storage)
        client.start()
        assertEquals("system", client.settings.value.themeMode)
        client.saveSettings(client.settings.value.copy(themeMode = "dark"))
        val fresh = SeededStubClient(storage)
        fresh.start()
        assertEquals("dark", fresh.settings.value.themeMode)
    }
}
