package com.bvmdebu.nodexa.core

import com.bvmdebu.nodexa.core.model.HubPost
import com.bvmdebu.nodexa.core.model.NodexaSettings
import com.bvmdebu.nodexa.core.model.STATUS_TTL_MS
import com.bvmdebu.nodexa.core.model.Story
import com.bvmdebu.nodexa.core.model.isStatusExpired
import com.bvmdebu.nodexa.core.model.visibleStatuses
import com.bvmdebu.nodexa.core.store.InMemoryNodexaStorage
import com.bvmdebu.nodexa.core.store.NodexaSnapshot
import com.bvmdebu.nodexa.core.tox.StubToxClient
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.Clock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StatusSocialRulesTest {

    @Test
    fun `statuses expire after 24 hours unless saved or downloaded`() {
        val now = Clock.System.now().toEpochMilliseconds()
        val fresh = Story("s1", "Alice", "fresh", now - 60_000, saved = false)
        val expired = Story("s2", "Alice", "old", now - STATUS_TTL_MS - 1, saved = false)
        val savedOld = Story("s3", "Bob", "kept", now - 3 * STATUS_TTL_MS, saved = true)
        assertFalse(isStatusExpired(fresh, now))
        assertTrue(isStatusExpired(expired, now))
        assertFalse(isStatusExpired(savedOld, now))
        assertEquals(listOf("s1", "s3"), visibleStatuses(listOf(fresh, expired, savedOld), now).map { it.id })
    }

    @Test
    fun `status media is limited to photo video voice text with a 3 minute cap`() = runBlocking {
        val client = StubToxClient(InMemoryNodexaStorage())
        client.start()
        assertTrue(client.addStory("x", mediaLabel = "File").isFailure)
        assertTrue(client.addStory("clip", mediaLabel = "Video", attachmentName = "clip.mp4", trimMs = 180_001L).isFailure)
        client.addStory("clip", mediaLabel = "Video", attachmentName = "clip.mp4", trimMs = 180_000L).getOrThrow()
        client.addStory("voice", mediaLabel = "Voice", attachmentName = "voice.m4a", trimMs = 30_000L).getOrThrow()
        client.addStory("text only").getOrThrow()
        val own = client.stories.value.filter { it.author == client.myName.value }
        assertEquals(3, own.size)
        assertTrue(own.none { it.saved })
    }

    @Test
    fun `stories and posts allow any file type and unlimited trim or size`() = runBlocking {
        val client = StubToxClient(InMemoryNodexaStorage())
        client.start()
        client.addHubPost(
            text = "Big archive",
            mediaLabel = "File",
            attachmentName = "backup-4k.mkv",
            trimMs = 1_200_000L,
            markup = null,
        ).getOrThrow()
        val post = client.hubPosts.value.first()
        assertEquals("File", post.mediaLabel)
        assertEquals("backup-4k.mkv", post.attachmentName)
        assertEquals(1_200_000L, post.trimMs)
        assertTrue(post.mediaSha256.isNotEmpty())
    }

    @Test
    fun `saved status survives expiry purge on restart`() = runBlocking {
        val now = Clock.System.now().toEpochMilliseconds()
        val storage = InMemoryNodexaStorage()
        storage.save(
            NodexaSnapshot(
                contacts = emptyList(),
                messages = emptyMap(),
                friendRequests = emptyList(),
                hubPosts = emptyList(),
                stories = listOf(
                    Story("old-unsaved", "Alice", "gone", now - STATUS_TTL_MS - 10_000L, saved = false),
                    Story("old-saved", "Alice", "kept", now - STATUS_TTL_MS - 10_000L, saved = true),
                ),
                callLog = emptyList(),
                unread = emptyMap(),
                myName = "Me",
                myAbout = "",
                settings = NodexaSettings(),
            ),
        )
        val client = StubToxClient(storage)
        client.start()
        val ids = client.stories.value.map { it.id }
        assertEquals(listOf("old-saved"), ids)
        client.setStorySaved("old-saved", false).getOrThrow()
        assertFalse(client.stories.value.first().saved)
    }

    @Test
    fun `social hub backup is opt-in and only includes own posts reposts and statuses`() = runBlocking {
        val original = SeededStubClient(InMemoryNodexaStorage())
        original.start()
        original.addHubPost("My permanent story").getOrThrow()
        original.addStory("My status", mediaLabel = "Photo").getOrThrow()
        val friendPost = original.hubPosts.value.first { it.author == "Alice" && it.repostOfAuthor == null }
        original.repostHubPost(friendPost.id).getOrThrow()

        // Default: nothing from Social Hub is backed up.
        val defaultArchive = original.exportBackup("strong passphrase 1").getOrThrow()
        val freshDefault = StubToxClient(InMemoryNodexaStorage())
        freshDefault.start()
        freshDefault.restoreBackup("strong passphrase 1", defaultArchive).getOrThrow()
        assertTrue(freshDefault.hubPosts.value.isEmpty())
        assertTrue(freshDefault.stories.value.isEmpty())

        // Opt-in: only own posts + own repost + own statuses, never friends' content.
        original.saveSettings(original.settings.value.copy(backupSocialHubSelf = true))
        val ownArchive = original.exportBackup("strong passphrase 1").getOrThrow()
        val freshOwn = StubToxClient(InMemoryNodexaStorage())
        freshOwn.start()
        freshOwn.restoreBackup("strong passphrase 1", ownArchive).getOrThrow()
        val posts = freshOwn.hubPosts.value
        assertTrue(posts.any { it.text == "My permanent story" })
        assertTrue(posts.any { it.repostOfAuthor == "Alice" })
        assertTrue(posts.all { it.author == original.myName.value })
        assertFalse(posts.any { it.author == "Alice" || it.author == "Bob" || it.author == "Carol" })
        val statuses = freshOwn.stories.value
        assertTrue(statuses.any { it.text == "My status" })
        assertTrue(statuses.all { it.author == original.myName.value })
        assertFalse(statuses.any { it.author == "Alice" || it.author == "Bob" })
    }
}
