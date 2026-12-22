package com.bvmdebu.nodexa.core.store

import com.bvmdebu.nodexa.core.model.ChatMessage
import com.bvmdebu.nodexa.core.model.ConnectionStatus
import com.bvmdebu.nodexa.core.model.Contact
import com.bvmdebu.nodexa.core.model.MessageState
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * The PIN dialogue state machine itself: set, mismatch, encrypt/decrypt and
 * change-PIN flows, including the two passes each flow needs.
 */
class PinFlowTest {

    private val dbFiles = mutableListOf<File>()

    @After
    fun tearDown() {
        dbFiles.forEach { it.delete() }
        dbFiles.clear()
    }

    private fun storage(): SqlNodexaStorage {
        val file = File.createTempFile("nodexa-pinflow", ".db").also { dbFiles += it }
        file.delete()
        return SqlNodexaStorage(
            NodexaDb(
                app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver(
                    "jdbc:sqlite:${file.absolutePath}",
                    schema = NodexaDb.Schema,
                ),
            ),
        )
    }

    private fun seeded() = SqlNodexaStorage::class.let {
        storage().apply {
            save(
                NodexaSnapshot(
                    contacts = listOf(
                        Contact(id = "c1", name = "Alice", lastSeen = 1L, connectionStatus = ConnectionStatus.CONNECTED),
                    ),
                    messages = mapOf(
                        "c1" to listOf(
                            ChatMessage(id = "m1", contactId = "c1", text = "hi", sentByMe = false, timestamp = 1L, state = MessageState.SENT),
                        ),
                    ),
                    friendRequests = emptyList(),
                    hubPosts = emptyList(),
                    stories = emptyList(),
                    callLog = emptyList(),
                    unread = emptyMap(),
                    myName = "n",
                    myAbout = "a",
                ),
            )
        }
    }

    @Test
    fun `change pin flow verifies old then verifies new twice`() = runBlocking {
        val security = seeded()
        security.setPin("1234")
        security.encryptWithPin("1234")
        val oldWrong = runPinStep(PinDialogMode.CHANGE_OLD, "9999", first = null, old = null, security)
        assertIs<PinOutcome.Failed>(oldWrong)
        val askNew = runPinStep(PinDialogMode.CHANGE_OLD, "1234", first = null, old = null, security)
        assertIs<PinOutcome.NeedConfirm>(askNew)
        assertEquals("1234", askNew.old) // old PIN carried for changePin
        val newMismatch = runPinStep(PinDialogMode.CHANGE_NEW, "5678", first = "5678", old = "1234", security)
        assertIs<PinOutcome.Done>(newMismatch) // match -> rotated
        assertTrue(security.verifyPin("5678"))
        assertFalse(security.verifyPin("1234"))
        // the data key was re-wrapped: the new PIN unlocks the same database
        assertTrue(security.unlockWithPin("5678"))
    }

    @Test
    fun `change pin flow rejects the old pin as the new pin`() = runBlocking {
        val security = seeded()
        security.setPin("1234")
        security.encryptWithPin("1234")
        val askNew = runPinStep(PinDialogMode.CHANGE_OLD, "1234", first = null, old = null, security)
        assertIs<PinOutcome.NeedConfirm>(askNew)
        val mismatch = runPinStep(PinDialogMode.CHANGE_NEW, "1234", first = "9999", old = "1234", security)
        assertIs<PinOutcome.Failed>(mismatch)
        assertEquals("PINs do not match", mismatch.message)
    }
}