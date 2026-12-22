package com.bvmdebu.nodexa.core.store

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RecoveryPassphraseTest {

    private fun open(file: File): SqlNodexaStorage = SqlNodexaStorage(
        NodexaDb(JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}", schema = NodexaDb.Schema)),
    )

    @Test
    fun `12 digit recovery passphrase resets pin and keeps working after rotation`() = runBlocking {
        val file = File.createTempFile("nodexa-recovery", ".db").also { it.delete() }
        try {
            val first = open(file)
            assertTrue(first.setPin("1234"))
            assertTrue(first.encryptWithPin("1234"))
            val code = first.generateRecoveryPassphrase()
            assertNotNull(code)
            assertEquals(12, code.length)
            assertTrue(code.all { it.isDigit() })
            assertTrue(first.hasRecoveryPassphrase())

            val locked = open(file)
            assertFalse(locked.isUnlocked())
            assertNull(locked.generateRecoveryPassphrase())
            assertFalse(locked.resetPinWithRecovery("000000000000", "5678"))
            assertFalse(locked.isUnlocked())

            assertTrue(locked.resetPinWithRecovery(code, "5678"))
            assertTrue(locked.isUnlocked())
            assertTrue(locked.verifyPin("5678"))
            assertFalse(locked.verifyPin("1234"))

            // Recovery wrap survives a PIN rotation and can reset again.
            val again = open(file)
            assertTrue(again.resetPinWithRecovery(code, "4321"))
            assertTrue(again.verifyPin("4321"))
        } finally {
            file.delete()
        }
    }
}
