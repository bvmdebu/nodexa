package com.bvmdebu.nodexa.core

import com.bvmdebu.nodexa.core.model.ToxOptions
import com.bvmdebu.nodexa.core.model.validateBackupPassword
import com.bvmdebu.nodexa.core.store.InMemoryNodexaStorage
import com.bvmdebu.nodexa.core.tox.NativeToxClient
import com.bvmdebu.nodexa.core.tox.StubToxClient
import com.bvmdebu.nodexa.core.tox.ToxNativeLoader
import kotlinx.coroutines.runBlocking
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BackupFeaturesTest {

    @Test
    fun `backup password policy rejects short and pin-like passwords`() {
        assertTrue(validateBackupPassword("short").isFailure)
        assertTrue(validateBackupPassword("12345678").isFailure)
        assertTrue(validateBackupPassword("1234").isFailure)
        assertTrue(validateBackupPassword("trail mix 42").isSuccess)
    }

    @Test
    fun `encrypted backup export and restore round trips transactionally`() = runBlocking {
        val original = SeededStubClient(InMemoryNodexaStorage())
        original.start()
        original.setContactAlias("c1", "Ali")
        original.saveSettings(original.settings.value.copy(backupSocialHubSelf = true))
        original.addHubPost("Backup test post").getOrThrow()
        val archive = original.exportBackup("correct horse 42").getOrThrow()
        assertTrue(archive.startsWith("NDXBKP1:"))

        val fresh = SeededStubClient(InMemoryNodexaStorage())
        fresh.start()
        assertTrue(fresh.restoreBackup("wrong password 1", archive).isFailure)
        assertTrue(fresh.contacts.value.none { it.alias == "Ali" })

        fresh.restoreBackup("correct horse 42", archive).getOrThrow()
        assertEquals("Ali", fresh.contacts.value.first { it.id == "c1" }.alias)
        assertTrue(fresh.hubPosts.value.any { it.text == "Backup test post" })
        assertTrue(fresh.restoreBackup("correct horse 42", archive.dropLast(4)).isFailure)
        assertTrue(fresh.restoreBackup("correct horse 42", "garbage").isFailure)
    }

    @Test
    fun `native backend backup archives include the toxcore identity`() = runBlocking {
        if (ToxNativeLoader.library == null) return@runBlocking
        val dirA = Files.createTempDirectory("nodexa-backup-a").toFile()
        val dirB = Files.createTempDirectory("nodexa-backup-b").toFile()
        val a = NativeToxClient(InMemoryNodexaStorage(), dirA, bootstrapNetwork = false)
        val b = NativeToxClient(InMemoryNodexaStorage(), dirB, bootstrapNetwork = false)
        try {
            a.start(ToxOptions(localDiscovery = true))
            val originalId = a.toxId.value!!.value
            val archive = a.exportBackup("strong passphrase 9").getOrThrow()
            b.start(ToxOptions(localDiscovery = true))
            b.restoreBackup("strong passphrase 9", archive).getOrThrow()
            assertEquals(originalId, b.toxId.value!!.value)
        } finally {
            runCatching { a.stop() }
            runCatching { b.stop() }
            dirA.deleteRecursively()
            dirB.deleteRecursively()
        }
    }
}
