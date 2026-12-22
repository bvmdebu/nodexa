package com.bvmdebu.nodexa.core

import com.bvmdebu.nodexa.core.model.HubPost
import com.bvmdebu.nodexa.core.model.PostComment
import com.bvmdebu.nodexa.core.model.Story
import com.bvmdebu.nodexa.core.model.buildPostActivity
import com.bvmdebu.nodexa.core.model.decodeHiddenAuthors
import com.bvmdebu.nodexa.core.model.encodeHiddenAuthors
import com.bvmdebu.nodexa.core.model.hubMediaHash
import com.bvmdebu.nodexa.core.store.InMemoryNodexaStorage
import com.bvmdebu.nodexa.core.store.NodexaSnapshot
import com.bvmdebu.nodexa.core.store.SnapshotCodec
import com.bvmdebu.nodexa.core.tox.StubToxClient
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SocialFeaturesTest {

    @Test
    fun `media hash is deterministic and sensitive to edits`() {
        val a = hubMediaHash("Video", "clip.mp4", 12_000L, "hi")
        assertEquals(a, hubMediaHash("Video", "clip.mp4", 12_000L, "hi"))
        assertNotEquals(a, hubMediaHash("Video", "clip.mp4", 20_000L, "hi"))
        assertNotEquals(a, hubMediaHash("Photo", "clip.mp4", 12_000L, "hi"))
        assertEquals(64, a.length)
        assertEquals("", hubMediaHash(null, null, null, null))
    }

    @Test
    fun `hidden authors codec trims dedupes`() {
        val encoded = encodeHiddenAuthors(listOf(" Alice ", "Bob", "Alice", ""))
        assertEquals(setOf("Alice", "Bob"), decodeHiddenAuthors(encoded))
        assertTrue(decodeHiddenAuthors("").isEmpty())
    }

    @Test
    fun `post activity summarises likes comments and views on own posts`() {
        val posts = listOf(
            HubPost(
                id = "p1", author = "Me", text = "Sunset at the ridge", timestamp = 100L,
                likes = 3, views = 5,
                comments = listOf(PostComment("c1", "p1", "Alice", "Gorgeous!", 200L)),
            ),
            HubPost(id = "p2", author = "Alice", text = "Other post", timestamp = 300L, likes = 9),
        )
        val activity = buildPostActivity(posts, "Me")
        assertEquals(3, activity.size)
        assertTrue(activity.any { it.text.contains("3 likes") })
        assertTrue(activity.any { it.text.contains("Alice commented: Gorgeous!") })
        assertTrue(activity.any { it.text.contains("Seen by 5 friends") })
        assertEquals("cmt-c1", activity.first().id)
        assertTrue(buildPostActivity(posts, "Nobody").isEmpty())
    }

    @Test
    fun `hub post attachments caps and repost`() = runBlocking {
        val client = SeededStubClient(InMemoryNodexaStorage())
        client.start()
        assertTrue(client.addHubPost("x".repeat(1001)).isFailure)
        assertTrue(
            client.addHubPost("hi", audience = listOf("c1", "c2", "c3", "c4", "c5", "c6", "c7", "c8", "c9", "c10", "c11", "c12", "c13")).isFailure,
        )
        assertTrue(client.addHubPost("hi", audience = listOf("ghost")).isFailure)
        assertTrue(client.addHubPost("hi", mediaLabel = "Audio").isFailure)

        client.addHubPost(
            text = "Check this clip",
            mediaLabel = "Video",
            attachmentName = "clip.mp4",
            trimMs = 12_500L,
            markup = "Look here",
        ).getOrThrow()
        val mine = client.hubPosts.value.first()
        assertEquals("Video", mine.mediaLabel)
        assertEquals("clip.mp4", mine.attachmentName)
        assertEquals(12_500L, mine.trimMs)
        assertEquals("Look here", mine.markup)
        assertEquals(64, mine.mediaSha256.length)

        assertTrue(client.repostHubPost(mine.id).isFailure)
        val friendPost = client.hubPosts.value.first { it.author != client.myName.value }
        val before = client.hubPosts.value.size
        client.repostHubPost(friendPost.id).getOrThrow()
        assertEquals(before + 1, client.hubPosts.value.size)
        val repost = client.hubPosts.value.first()
        assertEquals(client.myName.value, repost.author)
        assertEquals(friendPost.author, repost.repostOfAuthor)
        assertEquals(friendPost.text, repost.text)
    }

    @Test
    fun `comments and stories enforce length caps and keep media metadata`() = runBlocking {
        val client = SeededStubClient(InMemoryNodexaStorage())
        client.start()
        val postId = client.hubPosts.value.first().id
        assertTrue(client.addComment(postId, "c".repeat(301)).isFailure)
        assertTrue(client.addStory("s".repeat(301)).isFailure)

        client.addStory(
            text = "Ridge run",
            mediaLabel = "Video",
            attachmentName = "trail.mp4",
            trimMs = 9_000L,
            markup = "7am",
        ).getOrThrow()
        val story = client.stories.value.first { it.author == client.myName.value }
        assertEquals("trail.mp4", story.attachmentName)
        assertEquals(9_000L, story.trimMs)
        assertEquals("7am", story.markup)
        assertTrue(story.mediaSha256.isNotEmpty())
    }

    @Test
    fun `snapshot codec round trips hub attachments and stories`() {
        val snapshot = NodexaSnapshot(
            contacts = emptyList(),
            messages = emptyMap(),
            friendRequests = emptyList(),
            hubPosts = listOf(
                HubPost(
                    id = "p1", author = "Me", text = "hi", timestamp = 10L, likes = 2,
                    mediaLabel = "Voice", attachmentName = "voice-1.m4a", trimMs = 4_000L,
                    markup = "note", mediaSha256 = "abc", repostOfAuthor = "Alice",
                    comments = listOf(PostComment("c1", "p1", "Bob", "nice", 11L)),
                ),
            ),
            stories = listOf(
                Story("s1", "Me", "story", 20L, "File", "doc.pdf", 3_000L, "m", "def"),
            ),
            callLog = emptyList(),
            unread = emptyMap(),
            myName = "Me",
            myAbout = "",
            settings = com.bvmdebu.nodexa.core.model.NodexaSettings(hiddenHubAuthors = "Alice\nBob"),
        )
        val decoded = SnapshotCodec.decode(SnapshotCodec.encode(snapshot))
        val post = decoded.hubPosts.single()
        assertEquals("Voice", post.mediaLabel)
        assertEquals("voice-1.m4a", post.attachmentName)
        assertEquals(4_000L, post.trimMs)
        assertEquals("note", post.markup)
        assertEquals("abc", post.mediaSha256)
        assertEquals("Alice", post.repostOfAuthor)
        assertEquals("nice", post.comments.single().text)
        val story = decoded.stories.single()
        assertEquals("doc.pdf", story.attachmentName)
        assertEquals(3_000L, story.trimMs)
        assertEquals("m", story.markup)
        assertEquals("def", story.mediaSha256)
        assertNotNull(decodeHiddenAuthors(decoded.settings.hiddenHubAuthors).firstOrNull())
        assertEquals(setOf("Alice", "Bob"), decodeHiddenAuthors(decoded.settings.hiddenHubAuthors))
    }
}
