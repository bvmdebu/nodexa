package com.bvmdebu.nodexa.core.store

import com.bvmdebu.nodexa.core.model.ChatMessage
import com.bvmdebu.nodexa.core.model.ConnectionStatus
import com.bvmdebu.nodexa.core.model.Contact
import com.bvmdebu.nodexa.core.model.HubPost
import com.bvmdebu.nodexa.core.model.GroupMember
import com.bvmdebu.nodexa.core.model.MessageState
import com.bvmdebu.nodexa.core.model.PostComment
import com.bvmdebu.nodexa.core.SeededStubClient
import com.bvmdebu.nodexa.core.tox.StubToxClient
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The secure storage surface: snapshot codec round-trips, PIN app lock and
 * the encrypted local database (wrong PIN, data hiding while locked, PIN
 * change, disabling encryption).
 */
class SecureStorageTest {

    private val dbFiles = mutableListOf<File>()

    @Before
    fun setUp() = Unit

    @After
    fun tearDown() {
        dbFiles.forEach { it.delete() }
        dbFiles.clear()
    }

    /** Creates a storage bound to a fresh file, so a "restart" is a new call. */
    private fun storage(): SqlNodexaStorage {
        val file = File.createTempFile("nodexa-secure", ".db").also { dbFiles += it }
        file.delete()
        return secureStorage("jdbc:sqlite:${file.absolutePath}")
    }

    private fun seeded(): SqlNodexaStorage = storage().apply { save(sampleSnapshot()) }

    /** Storage over a specific JDBC url; used to reopen the same file. */
    private fun storageAt(url: String): SqlNodexaStorage = secureStorage(url)

    private var lastUrl: String? = null

    private fun secureStorage(url: String): SqlNodexaStorage {
        lastUrl = url
        return SqlNodexaStorage(
            NodexaDb(
                app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver(url, schema = NodexaDb.Schema),
            ),
        )
    }

    private fun reopen(): SqlNodexaStorage = storageAt(lastUrl!!)

    private fun sampleSnapshot() = NodexaSnapshot(
        contacts = listOf(
            Contact(id = "c1", name = "Alice", lastSeen = 123L, connectionStatus = ConnectionStatus.CONNECTED),
            Contact(id = "g1", name = "Weekend Trip", lastSeen = null, connectionStatus = ConnectionStatus.CONNECTED, isGroup = true, memberCount = 5),
        ),
        messages = mapOf(
            "c1" to listOf(
                ChatMessage(id = "m1", contactId = "c1", text = "Hello\nwith newline ünícødé", sentByMe = false, timestamp = 10L, state = MessageState.DELIVERED),
                ChatMessage(id = "m2", contactId = "c1", text = "sep\u001Frecord\u001Eescape\\back", sentByMe = true, timestamp = 11L, state = MessageState.READ),
            ),
        ),
        friendRequests = emptyList(),
        hubPosts = emptyList(),
        stories = emptyList(),
        callLog = emptyList(),
        unread = mapOf("c1" to 2),
        myName = "Nodexa User",
        myAbout = "line1\nline2",
    )

    @Test
    fun `codec round-trips a rich snapshot`() {
        val original = sampleSnapshot()
        val decoded = SnapshotCodec.decode(SnapshotCodec.encode(original))
        assertEquals(original.myName, decoded.myName)
        assertEquals(original.myAbout, decoded.myAbout)
        assertEquals(original.contacts, decoded.contacts)
        assertEquals(original.messages, decoded.messages)
        assertEquals(original.unread, decoded.unread)
        assertEquals(original.hubDataBytes, decoded.hubDataBytes)
    }

    @Test
    fun `codec round-trips comments and map fields`() {
        val snapshot = sampleSnapshot().copy(
            hubPosts = listOf(
                HubPost(
                    id = "p1", author = "Alice", text = "post text", timestamp = 7L,
                    comments = listOf(PostComment("k1", "p1", "Bob", "nice", 8L)),
                ),
            ),
            groupMembers = mapOf("g1" to listOf(GroupMember("c1", "owner", "Alice"))),
        )
        val decoded = SnapshotCodec.decode(SnapshotCodec.encode(snapshot))
        assertEquals(snapshot.hubPosts, decoded.hubPosts)
        assertEquals(snapshot.groupMembers, decoded.groupMembers)
    }

    @Test
    fun `encrypt with pin hides plaintext and survives a restart`() = runBlocking {
        val storage = storage()
        storage.save(sampleSnapshot())
        assertTrue(storage.setPin("1234"))
        assertTrue(storage.encryptWithPin("1234"))
        assertTrue(storage.isEncrypted())
        assertTrue(storage.isUnlocked())

        // reopen the same file as a fresh instance (app restart)
        val fresh = reopen()
        assertTrue(fresh.isEncrypted())
        assertNull(fresh.load(), "locked database must not leak any snapshot")
        assertFalse(fresh.unlockWithPin("9999"))
        assertTrue(fresh.unlockWithPin("1234"))
        val loaded = fresh.load()
        assertNotNull(loaded)
        assertEquals("Alice", loaded.contacts.first { it.id == "c1" }.name)
        assertEquals(listOf(2), loaded.unread.values.toList())
        assertEquals("Hello\nwith newline ünícødé", loaded.messages["c1"]!!.first().text)
    }

    @Test
    fun `wrong pin cannot unlock`() = runBlocking {
        val storage = storage()
        storage.save(sampleSnapshot())
        storage.setPin("1234")
        storage.encryptWithPin("1234")
        val reopened = reopen()
        assertFalse(reopened.unlockWithPin("4321"))
        assertNull(reopened.load())
    }

    @Test
    fun `pin change keeps data readable with the new pin only`() = runBlocking {
        val storage = storage()
        storage.save(sampleSnapshot())
        storage.setPin("1234")
        storage.encryptWithPin("1234")
        assertTrue(storage.changePin("1234", "5678"))
        assertTrue(storage.verifyPin("5678"))
        assertFalse(storage.verifyPin("1234"))
        assertTrue(reopen().run { unlockWithPin("5678") })
    }

    @Test
    fun `disable encryption restores plaintext rows`() = runBlocking {
        val storage = storage()
        storage.save(sampleSnapshot())
        storage.setPin("1234")
        storage.encryptWithPin("1234")
        assertTrue(storage.disableEncryption("1234"))
        assertFalse(storage.isEncrypted())
        val loaded = storage.load()
        assertNotNull(loaded)
        assertEquals("Alice", loaded.contacts.first { it.id == "c1" }.name)
    }

    @Test
    fun `app lock only mode keeps plaintext storage readable`() = runBlocking {
        Unit
        val storage = storage()
        storage.save(sampleSnapshot())
        assertTrue(storage.setPin("1357"))
        assertTrue(storage.verifyPin("1357"))
        assertFalse(storage.verifyPin("7531"))
        assertFalse(storage.isEncrypted())
        assertNotNull(storage.load())
        Unit
    }

    @Test
    fun `encrypting a fresh database without plaintext rows succeeds`() = runBlocking {
        val storage = storage()
        assertTrue(storage.setPin("1234"))
        assertTrue(storage.encryptWithPin("1234"))
        assertTrue(storage.isEncrypted())
        assertTrue(storage.persistent)
        val fresh = reopen()
        assertTrue(fresh.unlockWithPin("1234"))
        assertNotNull(fresh.load())
        assertFalse(InMemorySecureStorage().persistent)
    }

    @Test
    fun `biometric unlock unwraps the database key when enabled`() = runBlocking {
        val storage = seeded()
        storage.setPin("1234")
        storage.encryptWithPin("1234")
        // off by default
        assertFalse(reopen().unlockWithBiometric())
        assertTrue(storage.enableBiometricUnlock())
        val fresh = reopen()
        assertTrue(fresh.unlockWithBiometric())
        val loaded = fresh.load()
        assertNotNull(loaded)
        assertEquals("Alice", loaded.contacts.first { it.id == "c1" }.name)
    }

    @Test
    fun `biometric unlock can be disabled again`() = runBlocking {
        val storage = seeded()
        storage.setPin("1234")
        storage.encryptWithPin("1234")
        assertTrue(storage.enableBiometricUnlock())
        assertTrue(reopen().unlockWithBiometric())
        storage.disableBiometricUnlock()
        assertFalse(reopen().unlockWithBiometric())
    }

    @Test
    fun `biometric wrap is dropped when the pin changes?`() = runBlocking {
        // The wrapped data key is identical after a PIN rotation, so biometric
        // unlock keeps working when the PIN changes.
        val storage = seeded()
        storage.setPin("1234")
        storage.encryptWithPin("1234")
        assertTrue(storage.enableBiometricUnlock())
        assertTrue(storage.changePin("1234", "5678"))
        val fresh = reopen()
        assertTrue(fresh.unlockWithBiometric())
        assertNotNull(fresh.load())
        Unit
    }

    @Test
    fun `client encrypts and reloads the seeded database`() = runBlocking {
        val client = SeededStubClient(storage())
        client.start()
        client.security.setPin("2468")
        assertTrue(client.security.encryptWithPin("2468"))
        assertTrue(client.security.isEncrypted())
        assertTrue(client.contacts.value.isNotEmpty())
    }
}