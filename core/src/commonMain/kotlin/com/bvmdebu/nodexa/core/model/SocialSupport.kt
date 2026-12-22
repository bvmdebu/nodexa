package com.bvmdebu.nodexa.core.model

const val MAX_POST_LENGTH = 1000
const val MAX_COMMENT_LENGTH = 300
const val MAX_STORY_LENGTH = 300
const val MAX_POST_AUDIENCE = 12
const val MIN_MEDIA_TRIM_MS = 1_000L
const val MAX_MEDIA_TRIM_MS = 120_000L

/** 24-hour lifetime for status items (photo, video, text, voice). */
const val STATUS_TTL_MS = 24 * 60 * 60 * 1000L

/** Status media (video/voice) is limited to 3 minutes; stories/posts have no limit. */
const val MAX_STATUS_MEDIA_MS = 180_000L

/** Posts/stories accept any file type and size; trim is only a composer helper. */
const val MAX_POST_TRIM_MS = 3_600_000L

/** Media labels allowed in Status mode (text statuses use a null label). */
val StatusMediaLabels: List<String> = listOf("Photo", "Video", "Voice")

val HubMediaLabels: List<String> = listOf("Photo", "Video", "Voice", "File")

/** True when an unsaved status has passed its 24-hour lifetime. */
fun isStatusExpired(story: Story, now: Long): Boolean =
    !story.saved && now - story.timestamp >= STATUS_TTL_MS

/** Statuses visible in the status area: unexpired ones plus anything saved/downloaded. */
fun visibleStatuses(stories: List<Story>, now: Long): List<Story> =
    stories.filter { !isStatusExpired(it, now) }

/**
 * Backup filter for Social Hub content: nothing is backed up unless
 * [includeSelf] is on, in which case only the user's own posts (reposts are
 * authored by the user) and their own statuses are included.
 */
fun socialBackupContent(
    posts: List<HubPost>,
    stories: List<Story>,
    myName: String,
    includeSelf: Boolean,
): Pair<List<HubPost>, List<Story>> =
    if (!includeSelf) {
        emptyList<HubPost>() to emptyList<Story>()
    } else {
        posts.filter { it.author == myName } to stories.filter { it.author == myName }
    }

/** Deterministic SHA-256 fingerprint for a hub/story attachment in the stub. */
fun hubMediaHash(mediaLabel: String?, attachmentName: String?, trimMs: Long?, markup: String?): String {
    if (mediaLabel == null) return ""
    val composite = "$mediaLabel:${attachmentName.orEmpty()}:${trimMs ?: 0L}:${markup.orEmpty()}"
    return fileTransferHash(composite, 0L)
}

/** One line of activity on the user's own posts (likes, comments, views). */
data class PostActivity(
    val id: String,
    val postId: String,
    val text: String,
    val timestamp: Long,
)

/** Summarises likes, comments and views on [myName]'s posts, newest first. */
fun buildPostActivity(posts: List<HubPost>, myName: String): List<PostActivity> {
    val items = mutableListOf<PostActivity>()
    posts.filter { it.author == myName }.forEach { post ->
        val snippet = post.text.trim().take(42).ifEmpty { post.mediaLabel ?: "your post" }
        if (post.likes > 0) {
            val noun = if (post.likes == 1) "like" else "likes"
            items += PostActivity("like-${post.id}", post.id, "${post.likes} $noun on \"$snippet\"", post.timestamp)
        }
        post.comments.forEach { comment ->
            items += PostActivity(
                "cmt-${comment.id}",
                post.id,
                "${comment.author} commented: ${comment.text.take(48)}",
                comment.timestamp,
            )
        }
        if (post.views > 0) {
            val noun = if (post.views == 1) "friend" else "friends"
            items += PostActivity("view-${post.id}", post.id, "Seen by ${post.views} $noun · \"$snippet\"", post.timestamp)
        }
    }
    return items.sortedByDescending { it.timestamp }
}

fun decodeHiddenAuthors(raw: String): Set<String> =
    raw.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toSet()

fun encodeHiddenAuthors(authors: Collection<String>): String =
    authors.map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString("\n")
