package com.bvmdebu.nodexa.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Comment
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.bvmdebu.nodexa.app.theme.NodexaPalette
import com.bvmdebu.nodexa.app.ui.components.Avatar
import com.bvmdebu.nodexa.app.ui.components.EmptyState
import com.bvmdebu.nodexa.app.ui.components.GlassButton
import com.bvmdebu.nodexa.app.ui.components.GlassCard
import com.bvmdebu.nodexa.app.ui.components.GlassChip
import com.bvmdebu.nodexa.app.ui.components.GlassIconButton
import com.bvmdebu.nodexa.app.ui.components.GradientButton
import com.bvmdebu.nodexa.app.ui.components.GradientCircleButton
import com.bvmdebu.nodexa.app.ui.components.Hairline
import com.bvmdebu.nodexa.app.ui.components.IconTile
import com.bvmdebu.nodexa.app.ui.components.LocalMediaImage
import com.bvmdebu.nodexa.app.ui.components.NodexaSwitch
import com.bvmdebu.nodexa.app.ui.components.NodexaTextField
import com.bvmdebu.nodexa.app.ui.components.NodexaTopBar
import com.bvmdebu.nodexa.app.ui.components.formatBytes
import com.bvmdebu.nodexa.app.ui.components.formatRelativeTime
import com.bvmdebu.nodexa.core.model.AutoAcceptPolicy
import com.bvmdebu.nodexa.core.model.HubMediaLabels
import com.bvmdebu.nodexa.core.model.HubPost
import com.bvmdebu.nodexa.core.model.MAX_COMMENT_LENGTH
import com.bvmdebu.nodexa.core.model.MAX_POST_AUDIENCE
import com.bvmdebu.nodexa.core.model.NodexaSettings
import com.bvmdebu.nodexa.core.model.PostActivity
import com.bvmdebu.nodexa.core.model.PostComment
import com.bvmdebu.nodexa.core.model.Story
import com.bvmdebu.nodexa.core.model.buildPostActivity
import com.bvmdebu.nodexa.core.model.decodeHiddenAuthors
import com.bvmdebu.nodexa.core.model.displayName
import com.bvmdebu.nodexa.core.model.visibleStatuses
import com.bvmdebu.nodexa.core.model.uniqueFileName
import com.bvmdebu.nodexa.core.model.encodeHiddenAuthors
import com.bvmdebu.nodexa.core.store.decodeChatDrafts
import com.bvmdebu.nodexa.core.store.encodeChatDrafts
import com.bvmdebu.nodexa.core.tox.ToxClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlin.math.roundToInt

private const val HOUR_MS = 3_600_000L
private const val DAY_MS = 86_400_000L

@Composable
private fun storyRingBrush(): Brush = Brush.linearGradient(
    listOf(NodexaPalette.Teal, NodexaPalette.Violet, NodexaPalette.Pink, NodexaPalette.Teal),
)

private val HubMediaGradients = listOf(
    listOf(Color(0xFF0F766E), Color(0xFF0C4A6E), Color(0xFF312E81)),
    listOf(Color(0xFF7C2D12), Color(0xFF9D174D), Color(0xFF4C1D95)),
    listOf(Color(0xFF1E3A8A), Color(0xFF0E7490), Color(0xFF064E3B)),
)

private data class StoryBackdrop(val name: String, val colors: List<Color>)

private val StoryBackdrops = listOf(
    StoryBackdrop("Aurora", listOf(Color(0xFF0F766E), Color(0xFF1D4ED8), Color(0xFF6D28D9))),
    StoryBackdrop("Sunset", listOf(Color(0xFFB45309), Color(0xFFBE185D), Color(0xFF4C1D95))),
    StoryBackdrop("Ocean", listOf(Color(0xFF075985), Color(0xFF1E40AF), Color(0xFF0F766E))),
    StoryBackdrop("Forest", listOf(Color(0xFF14532D), Color(0xFF0F766E), Color(0xFF1E293B))),
)

@Composable
fun SocialHubScreen(
    client: ToxClient,
    onBack: () -> Unit,
    onOpenStory: (Int) -> Unit,
    onComposeStory: () -> Unit,
    onOpenChat: ((String) -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
) {
    val posts by client.hubPosts.collectAsState()
    val stories by client.stories.collectAsState()
    val myName by client.myName.collectAsState()
    val contacts by client.contacts.collectAsState()
    val settings by client.settings.collectAsState()
    val hubDataBytes by client.hubDataBytes.collectAsState()
    val scope = rememberCoroutineScope()

    var messages by remember { mutableStateOf(mapOf<String, String>()) }
    var feedOnlyMine by remember { mutableStateOf(false) }
    var showHidden by remember { mutableStateOf(false) }
    var activityOpen by remember { mutableStateOf(false) }
    var hubNotice by remember { mutableStateOf<String?>(null) }
    var showComposer by remember { mutableStateOf(false) }

    val friends = contacts.filter { !it.isGroup && !it.blocked }
    val autoDownload = AutoAcceptPolicy.normalize(settings.autoAcceptPolicy) != AutoAcceptPolicy.NONE
    val now = Clock.System.now().toEpochMilliseconds()
    val activeStories = visibleStatuses(stories, now)
    val hiddenAuthors = decodeHiddenAuthors(settings.hiddenHubAuthors)
    val myPosts = posts.filter { it.author == myName }
    val activity = remember(posts, myName) { buildPostActivity(posts, myName) }
    val visiblePosts = posts.filter { post ->
        (!feedOnlyMine || post.author == myName) && (showHidden || post.author !in hiddenAuthors)
    }

    fun patchSettings(transform: (NodexaSettings) -> NodexaSettings) {
        scope.launch { client.saveSettings(transform(client.settings.value)) }
    }

    fun setHiddenAuthors(next: Set<String>) {
        patchSettings { it.copy(hiddenHubAuthors = encodeHiddenAuthors(next)) }
    }

    fun savePrivateReply(post: HubPost) {
        val target = contacts.firstOrNull { c -> !c.isGroup && (c.displayName == post.author || c.name == post.author) }
        if (target == null) {
            hubNotice = "No friend named ${post.author} to message"
            return
        }
        val drafts = decodeChatDrafts(client.settings.value.chatDrafts).toMutableMap()
        if (drafts[target.id].isNullOrBlank()) {
            val snippet = post.text.trim().take(60).ifEmpty { "your post" }
            drafts[target.id] = "Re: \"$snippet\" — "
        }
        scope.launch {
            client.saveSettings(client.settings.value.copy(chatDrafts = encodeChatDrafts(drafts)))
            hubNotice = "Private reply saved as a draft for ${target.displayName}"
            onOpenChat?.invoke(target.id)
        }
    }

    LaunchedEffect(hubNotice) {
        if (hubNotice != null) {
            delay(2600)
            hubNotice = null
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = { bottomBar?.invoke() },
        topBar = {
            NodexaTopBar(
                title = "Social Hub",
                subtitle = "Friends-only feed over Tox",
                onBack = onBack,
                actions = {
                    GlassIconButton(
                        icon = Icons.Rounded.Notifications,
                        contentDescription = if (activity.isEmpty()) "Story activity" else "Post activity (${activity.size})",
                        onClick = { activityOpen = true },
                        tint = if (activity.isNotEmpty()) NodexaPalette.Amber else NodexaPalette.TextSoft,
                    )
                    Spacer(Modifier.width(6.dp))
                    GlassIconButton(Icons.Rounded.AddCircle, "New story", { showComposer = true }, tint = NodexaPalette.Teal)
                },
            )
        },
    ) { padding ->
        if (settings.disableSocialHub) {
            Box(
                Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    EmptyState(
                        title = "Social Hub is turned off",
                        subtitle = "Posts, comments, stories and the data meter stay hidden until you turn it back on.",
                        icon = Icons.Rounded.Explore,
                    )
                    GradientButton(
                        text = "Enable Social Hub",
                        icon = Icons.Rounded.Check,
                        onClick = { patchSettings { it.copy(disableSocialHub = false) } },
                    )
                }
            }
            return@Scaffold
        }

        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            hubNotice?.let { message ->
                item(key = "hub-notice") {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .background(NodexaPalette.Teal.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = NodexaPalette.Teal, modifier = Modifier.size(16.dp))
                        Text(message, style = MaterialTheme.typography.bodySmall, color = NodexaPalette.Teal, modifier = Modifier.weight(1f))
                    }
                }
            }

            item(key = "stories") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item(key = "your-story") {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(66.dp),
                        ) {
                            Box(
                                Modifier.size(64.dp).clickable(onClick = onComposeStory),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    Modifier
                                        .size(62.dp)
                                        .border(2.dp, storyRingBrush(), CircleShape)
                                        .padding(4.dp),
                                ) {
                                    Avatar(myName, null, Modifier, sizeDp = 54.dp)
                                }
                                Box(
                                    Modifier
                                        .size(21.dp)
                                        .align(Alignment.BottomEnd)
                                        .background(NodexaPalette.Teal, CircleShape)
                                        .border(2.dp, NodexaPalette.Bg, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Rounded.Add,
                                        contentDescription = "Add to your status",
                                        tint = NodexaPalette.TealDeep,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Your status",
                                style = MaterialTheme.typography.labelSmall,
                                color = NodexaPalette.TextSoft,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    itemsIndexed(activeStories, key = { _, story -> story.id }) { index, story ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(66.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(64.dp)
                                    .clickable { onOpenStory(index) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    Modifier
                                        .size(62.dp)
                                        .border(2.dp, storyRingBrush(), CircleShape)
                                        .padding(4.dp),
                                ) {
                                    Avatar(story.author, null, Modifier, sizeDp = 54.dp)
                                }
                                if (story.mediaLabel != null) {
                                    Box(
                                        Modifier
                                            .size(20.dp)
                                            .align(Alignment.BottomEnd)
                                            .background(NodexaPalette.Surface, CircleShape)
                                            .border(1.dp, NodexaPalette.CardBorder, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            if (story.mediaLabel == "Video") Icons.Rounded.Videocam else Icons.Rounded.PhotoCamera,
                                            contentDescription = story.mediaLabel,
                                            tint = NodexaPalette.Teal,
                                            modifier = Modifier.size(11.dp),
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                story.author.split(" ").first(),
                                style = MaterialTheme.typography.labelSmall,
                                color = NodexaPalette.TextSoft,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (story.saved) {
                                Spacer(Modifier.height(2.dp))
                                Icon(
                                    Icons.Rounded.Bookmark,
                                    contentDescription = "Saved status",
                                    tint = NodexaPalette.Teal,
                                    modifier = Modifier.size(11.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (myPosts.isNotEmpty()) {
                item(key = "my-posts-strip") {
                    Column(Modifier.fillMaxWidth().padding(top = 2.dp)) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "MY STORIES",
                                style = MaterialTheme.typography.labelMedium,
                                color = NodexaPalette.TextDim,
                                letterSpacing = 0.7.sp,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                "${myPosts.size} ${if (myPosts.size == 1) "story" else "stories"} · tap to filter",
                                style = MaterialTheme.typography.labelSmall,
                                color = NodexaPalette.TextDim,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(myPosts.take(10), key = { "mine-${it.id}" }) { post ->
                                GlassCard(
                                    Modifier.width(168.dp).clickable { feedOnlyMine = true },
                                    shape = RoundedCornerShape(16.dp),
                                ) {
                                    Column(Modifier.padding(10.dp)) {
                                        Text(
                                            post.text.trim().ifEmpty { post.mediaLabel ?: "Media post" }.take(48),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = NodexaPalette.Text,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.height(5.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        ) {
                                            Icon(Icons.Rounded.ThumbUp, null, tint = NodexaPalette.Pink, modifier = Modifier.size(11.dp))
                                            Text("${post.likes}", style = MaterialTheme.typography.labelSmall, color = NodexaPalette.TextDim)
                                            Icon(Icons.Rounded.Comment, null, tint = NodexaPalette.Teal, modifier = Modifier.size(11.dp))
                                            Text("${post.comments.size}", style = MaterialTheme.typography.labelSmall, color = NodexaPalette.TextDim)
                                            if (post.mediaSha256.isNotEmpty()) {
                                                Icon(Icons.Rounded.Check, null, tint = NodexaPalette.Green, modifier = Modifier.size(11.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "feed-header") {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 2.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "STORIES",
                            style = MaterialTheme.typography.labelMedium,
                            color = NodexaPalette.TextDim,
                            letterSpacing = 0.7.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "${visiblePosts.size} ${if (visiblePosts.size == 1) "story" else "stories"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = NodexaPalette.TextDim,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        GlassChip(
                            text = "All",
                            selected = !feedOnlyMine,
                            icon = Icons.Rounded.Public,
                            onClick = { feedOnlyMine = false },
                        )
                        GlassChip(
                            text = "My stories",
                            selected = feedOnlyMine,
                            icon = Icons.Rounded.ChatBubble,
                            tint = NodexaPalette.Teal,
                            onClick = { feedOnlyMine = true },
                        )
                    }
                    if (hiddenAuthors.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .background(NodexaPalette.Tint, RoundedCornerShape(12.dp))
                                .padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.VisibilityOff, null, tint = NodexaPalette.TextDim, modifier = Modifier.size(14.dp))
                            Text(
                                "Hidden: ${hiddenAuthors.joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = NodexaPalette.TextSoft,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            GlassButton(
                                text = if (showHidden) "Hide" else "Show",
                                height = 28.dp,
                                onClick = { showHidden = !showHidden },
                            )
                            GlassButton(
                                text = "Unhide",
                                height = 28.dp,
                                container = Color.Transparent,
                                onClick = {
                                    setHiddenAuthors(emptySet())
                                    showHidden = false
                                },
                            )
                        }
                    }
                }
            }

            if (posts.isEmpty()) {
                item(key = "empty-feed") {
                    Box(Modifier.fillMaxWidth().padding(top = 24.dp), contentAlignment = Alignment.Center) {
                        EmptyState(
                            title = "No stories yet",
                            subtitle = "Share a story that stays on your profile — any file type or size, delivered directly to friends.",
                            icon = Icons.Rounded.Explore,
                        )
                    }
                }
            } else if (visiblePosts.isEmpty()) {
                item(key = "empty-feed-filtered") {
                    Box(Modifier.fillMaxWidth().padding(top = 24.dp), contentAlignment = Alignment.Center) {
                        EmptyState(
                            title = "Nothing to show",
                            subtitle = "Your feed filter or hidden authors are concealing every post.",
                            icon = Icons.Rounded.VisibilityOff,
                        )
                    }
                }
            } else {
                items(visiblePosts, key = { it.id }) { post ->
                    PostCard(
                        post = post,
                        myName = myName,
                        comment = messages[post.id].orEmpty(),
                        onCommentChange = { value -> messages = messages + (post.id to value.take(MAX_COMMENT_LENGTH)) },
                        onLike = { scope.launch { client.likeHubPost(post.id) } },
                        onView = { scope.launch { client.viewHubPost(post.id) } },
                        onDelete = { scope.launch { client.deleteHubPost(post.id) } },
                        onRepost = {
                            scope.launch {
                                client.repostHubPost(post.id).fold(
                                    onSuccess = {
                                        hubNotice = "Reposted to your feed"
                                        feedOnlyMine = false
                                    },
                                    onFailure = { hubNotice = it.message ?: "Could not repost" },
                                )
                            }
                        },
                        onHideAuthor = {
                            setHiddenAuthors(hiddenAuthors + post.author)
                            hubNotice = "Hidden posts from ${post.author}"
                        },
                        onPrivateReply = { savePrivateReply(post) },
                        onAddComment = { text ->
                            scope.launch {
                                client.addComment(post.id, text).onSuccess {
                                    messages = messages - post.id
                                }
                            }
                        },
                        onDeleteComment = { commentId ->
                            scope.launch { client.deleteComment(post.id, commentId) }
                        },
                    )
                }
            }
        }
    }

    if (showComposer) {
        PostComposerDialog(
            client = client,
            onDismiss = { showComposer = false },
            onPublished = { message ->
                hubNotice = message
                showComposer = false
            },
        )
    }

    if (activityOpen) {
        PostActivityDialog(activity) { activityOpen = false }
    }
}

@Composable
private fun PostCard(
    post: HubPost,
    myName: String,
    comment: String,
    onCommentChange: (String) -> Unit,
    onLike: () -> Unit,
    onView: () -> Unit,
    onDelete: () -> Unit,
    onRepost: () -> Unit = {},
    onHideAuthor: () -> Unit = {},
    onPrivateReply: () -> Unit = {},
    onAddComment: suspend (String) -> Unit,
    onDeleteComment: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val own = post.author == myName
    var commentsOpen by remember(post.id) { mutableStateOf(post.comments.isNotEmpty()) }
    val gradient = HubMediaGradients[(post.id.hashCode() and 0x7FFFFFFF) % HubMediaGradients.size]

    GlassCard(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(post.author, null, sizeDp = 40.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        post.author,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            formatRelativeTime(post.timestamp),
                            style = MaterialTheme.typography.labelSmall,
                            color = NodexaPalette.TextDim,
                        )
                        Text("·", style = MaterialTheme.typography.labelSmall, color = NodexaPalette.TextDim)
                        Icon(
                            if (post.audience.isEmpty()) Icons.Rounded.Public else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = NodexaPalette.TextDim,
                            modifier = Modifier.size(11.dp),
                        )
                        Text(
                            when {
                                post.audience.isEmpty() -> "All friends"
                                post.audience.size == 1 -> "1 friend"
                                else -> "${post.audience.size} friends"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = NodexaPalette.TextDim,
                        )
                    }
                }
                if (own) {
                    GlassIconButton(
                        icon = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete story",
                        onClick = onDelete,
                        size = 32.dp,
                        iconSize = 15.dp,
                        tint = NodexaPalette.TextSoft,
                        container = Color.Transparent,
                        border = Color.Transparent,
                    )
                } else {
                    GlassIconButton(
                        icon = Icons.Rounded.VisibilityOff,
                        contentDescription = "Hide ${post.author}'s posts",
                        onClick = onHideAuthor,
                        size = 32.dp,
                        iconSize = 15.dp,
                        tint = NodexaPalette.TextSoft,
                        container = Color.Transparent,
                        border = Color.Transparent,
                    )
                }
            }

            post.repostOfAuthor?.let { original ->
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(Icons.Rounded.Repeat, contentDescription = null, tint = NodexaPalette.Amber, modifier = Modifier.size(13.dp))
                    Text(
                        "Reposted from $original",
                        style = MaterialTheme.typography.labelSmall,
                        color = NodexaPalette.Amber,
                    )
                }
            }

            if (post.text.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    post.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = NodexaPalette.Text,
                )
            }

            post.mediaLabel?.let { label ->
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(168.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.linearGradient(gradient))
                        .clickable(onClick = onView),
                ) {
                    Box(
                        Modifier
                            .size(150.dp)
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .background(
                                Brush.radialGradient(listOf(Color.White.copy(alpha = 0.16f), Color.Transparent)),
                                CircleShape,
                            ),
                    )
                    if (label == "Video" || label == "Voice") {
                        Box(
                            Modifier.size(58.dp).align(Alignment.Center).background(Color.Black.copy(alpha = 0.30f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                if (label == "Video") Icons.Rounded.PlayArrow else Icons.Rounded.Mic,
                                contentDescription = if (label == "Video") "Play video" else "Play voice clip",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                    } else if (label == "Photo") {
                        LocalMediaImage(
                            key = post.attachmentName,
                            modifier = Modifier.matchParentSize(),
                            contentDescription = "Photo preview",
                        ) {
                            Icon(
                                mediaIcon(label),
                                contentDescription = "$label preview",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(44.dp),
                            )
                        }
                    } else {
                        Icon(
                            mediaIcon(label),
                            contentDescription = "$label preview",
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(44.dp).align(Alignment.Center),
                        )
                    }
                    post.markup?.let { overlay ->
                        Text(
                            overlay,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(start = 12.dp, end = 12.dp, bottom = 44.dp)
                                .background(Color.Black.copy(alpha = 0.38f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Row(
                        Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                            .background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(50))
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            mediaIcon(label),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            buildString {
                                append(label)
                                post.attachmentName?.let { append(" · ").append(it) }
                                post.trimMs?.let { append(" · ").append(it / 1000).append('s') }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (post.mediaSha256.isNotEmpty()) {
                        Row(
                            Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                                .background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = "Hash verified", tint = Color(0xFF86EFAC), modifier = Modifier.size(11.dp))
                            Text(
                                "SHA ${post.mediaSha256.take(6)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                            )
                        }
                    }
                    if (!post.viewedByMe) {
                        Row(
                            Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                                .background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(50))
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                Icons.Rounded.Visibility,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                "Tap to view",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PostAction(
                    icon = Icons.Rounded.ThumbUp,
                    label = "${post.likes}",
                    active = post.likedByMe,
                    tint = NodexaPalette.Pink,
                    contentDescription = if (post.likedByMe) "Unlike post" else "Like post",
                    onClick = onLike,
                )
                PostAction(
                    icon = Icons.Rounded.Comment,
                    label = "${post.comments.size}",
                    active = commentsOpen,
                    tint = NodexaPalette.Teal,
                    contentDescription = "Comments",
                    onClick = { commentsOpen = !commentsOpen },
                )
                PostAction(
                    icon = Icons.Rounded.Visibility,
                    label = "${post.views} views",
                    active = post.viewedByMe,
                    tint = NodexaPalette.Teal,
                    contentDescription = "Mark as viewed",
                    onClick = onView,
                )
                if (!own) {
                    PostAction(
                        icon = Icons.Rounded.Repeat,
                        label = "",
                        active = false,
                        tint = NodexaPalette.Amber,
                        contentDescription = "Repost",
                        onClick = onRepost,
                    )
                    PostAction(
                        icon = Icons.Rounded.Lock,
                        label = "",
                        active = false,
                        tint = NodexaPalette.Teal,
                        contentDescription = "Reply privately",
                        onClick = onPrivateReply,
                    )
                }
            }

            if (commentsOpen) {
                Spacer(Modifier.height(8.dp))
                Hairline()
                Spacer(Modifier.height(8.dp))
                post.comments.forEach { item ->
                    CommentRow(
                        comment = item,
                        canDelete = item.author == myName,
                        onDelete = { onDeleteComment(item.id) },
                    )
                }
                if (post.comments.isEmpty()) {
                    Text(
                        "No comments yet. Start the conversation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NodexaPalette.TextDim,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    NodexaTextField(
                        value = comment,
                        onValueChange = onCommentChange,
                        modifier = Modifier.weight(1f),
                        placeholder = "Write a comment",
                        shape = RoundedCornerShape(50),
                        textStyle = MaterialTheme.typography.bodySmall,
                    )
                    GradientCircleButton(
                        icon = Icons.Rounded.Send,
                        contentDescription = "Send comment",
                        onClick = {
                            val text = comment.trim()
                            if (text.isNotEmpty()) {
                                scope.launch { onAddComment(text) }
                            }
                        },
                        size = 40.dp,
                        enabled = comment.isNotBlank(),
                    )
                }
            }
        }
    }
}

@Composable
private fun PostAction(
    icon: ImageVector,
    label: String,
    active: Boolean,
    tint: Color,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = if (active) tint else NodexaPalette.TextSoft,
            modifier = Modifier.size(17.dp),
        )
        if (label.isNotEmpty()) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) tint else NodexaPalette.TextSoft,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun CommentRow(
    comment: PostComment,
    canDelete: Boolean,
    onDelete: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Avatar(comment.author, null, sizeDp = 28.dp)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    comment.author,
                    style = MaterialTheme.typography.labelLarge,
                    color = NodexaPalette.Teal,
                    modifier = Modifier.weight(1f, fill = false),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    formatRelativeTime(comment.timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = NodexaPalette.TextDim,
                )
            }
            Text(comment.text, style = MaterialTheme.typography.bodySmall, color = NodexaPalette.Text)
        }
        if (canDelete) {
            GlassIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Delete comment",
                onClick = onDelete,
                size = 24.dp,
                iconSize = 12.dp,
                tint = NodexaPalette.TextDim,
                container = Color.Transparent,
                border = Color.Transparent,
            )
        }
    }
}

@Composable
fun StoryEditorScreen(
    client: ToxClient,
    onBack: () -> Unit,
    onSaved: () -> Unit,
) {
    val myName by client.myName.collectAsState()
    val settings by client.settings.collectAsState()
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var mediaLabel by remember { mutableStateOf<String?>(null) }
    var mediaName by remember { mutableStateOf<String?>(null) }
    var mediaTrimMs by remember { mutableStateOf<Long?>(null) }
    var mediaMarkup by remember { mutableStateOf<String?>(null) }
    var mediaEditorType by remember { mutableStateOf<String?>(null) }
    var backdrop by remember { mutableStateOf(StoryBackdrops.first()) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            NodexaTopBar(
                title = "New status",
                subtitle = "Disappears after 24 hours",
                onBack = onBack,
                actions = {
                    GlassIconButton(Icons.Rounded.Close, "Discard status", onBack)
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .background(Brush.linearGradient(backdrop.colors)),
                ) {
                    Box(
                        Modifier
                            .size(190.dp)
                            .align(Alignment.TopEnd)
                            .background(
                                Brush.radialGradient(listOf(Color.White.copy(alpha = 0.16f), Color.Transparent)),
                                CircleShape,
                            ),
                    )
                    Box(
                        Modifier
                            .size(160.dp)
                            .align(Alignment.BottomStart)
                            .background(
                                Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.20f), Color.Transparent)),
                                CircleShape,
                            ),
                    )
                    Column(Modifier.fillMaxSize().padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(42.dp)
                                    .background(Color.White.copy(alpha = 0.16f), CircleShape)
                                    .padding(2.dp),
                            ) {
                                Avatar(myName, null, sizeDp = 38.dp)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Your status",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                )
                                Text(
                                    "now",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.75f),
                                )
                            }
                            mediaLabel?.let { label ->
                                Row(
                                    Modifier
                                        .background(Color.Black.copy(alpha = 0.28f), RoundedCornerShape(50))
                                        .padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        if (label == "Video") Icons.Rounded.Videocam else Icons.Rounded.PhotoCamera,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        if (mediaLabel != null) {
                            Box(
                                Modifier.fillMaxWidth().height(104.dp).clip(RoundedCornerShape(18.dp))
                                    .background(Color.Black.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                val preview: @Composable () -> Unit = {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            if (mediaLabel == "Video") Icons.Rounded.Videocam else Icons.Rounded.PhotoCamera,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.9f),
                                            modifier = Modifier.size(34.dp),
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            if (mediaLabel == "Video") "Video preview" else "Photo preview",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.85f),
                                        )
                                        val extras = listOfNotNull(
                                            mediaName,
                                            mediaTrimMs?.let { "${it / 1000}s" },
                                            mediaMarkup?.let { "markup: $it" },
                                        )
                                        if (extras.isNotEmpty()) {
                                            Spacer(Modifier.height(3.dp))
                                            Text(
                                                extras.joinToString(" · "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.78f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                                if (mediaLabel == "Photo") {
                                    LocalMediaImage(
                                        key = mediaName,
                                        modifier = Modifier.fillMaxSize(),
                                        contentDescription = "Photo preview",
                                        fallback = preview,
                                    )
                                } else {
                                    preview()
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                        }
                        Text(
                            text.ifBlank { if (mediaLabel == null) "Share a moment..." else "Add a caption" },
                            style = MaterialTheme.typography.headlineSmall,
                            color = if (text.isBlank()) Color.White.copy(alpha = 0.62f) else Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "24h · friends only",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f),
                        )
                    }
                }
            }

            GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    NodexaTextField(
                        value = text,
                        onValueChange = {
                            text = it
                            error = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = "Write something for your friends...",
                        singleLine = false,
                        minLines = 3,
                    )
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        StoryBackdrops.forEach { option ->
                            GlassChip(
                                text = option.name,
                                selected = backdrop == option,
                                icon = Icons.Rounded.CameraAlt,
                                tint = option.colors.first(),
                                onClick = { backdrop = option },
                            )
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        GlassChip(
                            text = "Text",
                            selected = mediaLabel == null,
                            icon = Icons.Rounded.Title,
                            onClick = {
                                mediaLabel = null
                                mediaName = null
                                mediaTrimMs = null
                                mediaMarkup = null
                            },
                        )
                        GlassChip(
                            text = "Photo",
                            selected = mediaLabel == "Photo",
                            icon = Icons.Rounded.PhotoCamera,
                            onClick = { mediaEditorType = "Photo" },
                        )
                        GlassChip(
                            text = "Video",
                            selected = mediaLabel == "Video",
                            icon = Icons.Rounded.Videocam,
                            tint = NodexaPalette.Violet,
                            onClick = { mediaEditorType = "Video" },
                        )
                        GlassChip(
                            text = "Voice",
                            selected = mediaLabel == "Voice",
                            icon = Icons.Rounded.Mic,
                            tint = NodexaPalette.Amber,
                            onClick = { mediaEditorType = "Voice" },
                        )
                    }
                }
            }

            error?.let { message ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(NodexaPalette.Red.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = NodexaPalette.Red,
                        modifier = Modifier.size(17.dp),
                    )
                    Text(
                        message,
                        style = MaterialTheme.typography.bodySmall,
                        color = NodexaPalette.Red,
                    )
                }
            }

            GradientButton(
                text = "Publish status",
                icon = Icons.Rounded.Send,
                enabled = !busy && (text.isNotBlank() || mediaLabel != null),
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    busy = true
                    scope.launch {
                        client.addStory(text, mediaLabel, mediaName, mediaTrimMs, mediaMarkup).fold(
                            onSuccess = {
                                busy = false
                                onSaved()
                            },
                            onFailure = {
                                busy = false
                                error = it.message ?: "Could not publish status"
                            },
                        )
                    }
                },
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = NodexaPalette.TextDim,
                    modifier = Modifier.size(12.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    "Shared directly with friends over Tox, never uploaded to a server.",
                    style = MaterialTheme.typography.labelSmall,
                    color = NodexaPalette.TextDim,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    mediaEditorType?.let { type ->
        MediaEditorDialog(
            type = type,
            initialName = if (mediaLabel == type) mediaName else null,
            initialTrimMs = if (mediaLabel == type) mediaTrimMs else null,
            initialMarkup = if (mediaLabel == type) mediaMarkup else null,
            maxTrimSeconds = 180,
            stripExif = settings.stripExif,
            onDismiss = { mediaEditorType = null },
            onRemove = {
                mediaLabel = null
                mediaName = null
                mediaTrimMs = null
                mediaMarkup = null
                mediaEditorType = null
            },
            onApply = { name, trim, markup ->
                mediaLabel = type
                mediaName = name
                mediaTrimMs = trim
                mediaMarkup = markup
                mediaEditorType = null
            },
        )
    }
}

@Composable
fun StoryViewerScreen(
    client: ToxClient,
    startIndex: Int,
    onClose: () -> Unit,
) {
    val stories by client.stories.collectAsState()
    val myName by client.myName.collectAsState()
    val scope = rememberCoroutineScope()
    val now = Clock.System.now().toEpochMilliseconds()
    val active = visibleStatuses(stories, now)
    val backdrop = StoryBackdrops.firstOrNull {
        it.name == "Aurora"
    } ?: StoryBackdrops.first()

    if (active.isEmpty()) {
        Box(
            Modifier.fillMaxSize().padding(16.dp),
        ) {
            GlassIconButton(
                Icons.Rounded.Close,
                "Close statuses",
                onClose,
                Modifier.align(Alignment.TopEnd),
            )
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = "No active statuses",
                    subtitle = "New statuses from friends appear here and disappear after 24 hours unless saved.",
                    icon = Icons.Rounded.Schedule,
                )
            }
        }
        return
    }

    var index by remember(startIndex) { mutableIntStateOf(startIndex.coerceIn(0, active.lastIndex)) }
    val story = active.getOrNull(index) ?: active.last()
    var notice by remember { mutableStateOf<String?>(null) }
    var animateProgress by remember(index) { mutableStateOf(false) }

    fun advance() {
        if (index < active.lastIndex) index++ else onClose()
    }

    LaunchedEffect(index) {
        animateProgress = false
        delay(30)
        animateProgress = true
        delay(5200)
        advance()
    }
    LaunchedEffect(notice) {
        if (notice != null) {
            delay(1800)
            notice = null
        }
    }
    val progress by animateFloatAsState(
        targetValue = if (animateProgress) 1f else 0f,
        animationSpec = tween(durationMillis = 5000, easing = LinearEasing),
        label = "storyProgress",
    )
    val colors = remember(story.id) {
        StoryBackdrops[(story.author.hashCode() and 0x7FFFFFFF) % StoryBackdrops.size].colors
    }

    Box(Modifier.fillMaxSize().background(Brush.linearGradient(colors))) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.30f), Color.Transparent, Color.Black.copy(alpha = 0.55f)),
                    ),
                ),
        )
        Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 12.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                active.forEachIndexed { i, _ ->
                    Box(
                        Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.28f)),
                    ) {
                        val fraction = when {
                            i < index -> 1f
                            i > index -> 0f
                            else -> progress
                        }
                        if (fraction > 0f) {
                            Box(
                                Modifier
                                    .fillMaxWidth(fraction)
                                    .fillMaxHeight()
                                    .background(Color.White, RoundedCornerShape(50)),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(42.dp)
                        .background(Color.White.copy(alpha = 0.16f), CircleShape)
                        .padding(2.dp),
                ) {
                    Avatar(story.author, null, sizeDp = 38.dp)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        story.author,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "${formatRelativeTime(story.timestamp)} · expires in 24h",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                    )
                }
                if (story.author == myName) {
                    GlassIconButton(
                        Icons.Rounded.DeleteOutline,
                        "Delete status",
                        onClick = {
                            scope.launch {
                                client.deleteStory(story.id).onSuccess {
                                    if (active.size <= 1) onClose() else index = index.coerceAtMost(active.lastIndex - 1)
                                }
                            }
                        },
                        modifier = Modifier.padding(end = 6.dp),
                        size = 36.dp,
                        iconSize = 17.dp,
                        tint = Color.White,
                        container = Color.White.copy(alpha = 0.12f),
                        border = Color.White.copy(alpha = 0.18f),
                    )
                }
                GlassIconButton(
                    Icons.Rounded.Close,
                    "Close status",
                    onClose,
                    size = 36.dp,
                    iconSize = 17.dp,
                    tint = Color.White,
                    container = Color.White.copy(alpha = 0.12f),
                    border = Color.White.copy(alpha = 0.18f),
                )
            }

            Box(
                Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 26.dp),
                ) {
                    if (story.mediaLabel != null) {
                        Box(
                            Modifier
                                .widthIn(max = 300.dp)
                                .fillMaxWidth()
                                .height(260.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Brush.linearGradient(backdrop.colors.reversed()))
                                .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(20.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            val viewerPreview: @Composable () -> Unit = {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    if (story.mediaLabel == "Video") {
                                        Box(
                                            Modifier.size(62.dp).background(Color.Black.copy(alpha = 0.32f), CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                Icons.Rounded.PlayArrow,
                                                contentDescription = "Play status video",
                                                tint = Color.White,
                                                modifier = Modifier.size(34.dp),
                                            )
                                        }
                                    } else {
                                        Icon(
                                            mediaIcon(story.mediaLabel.orEmpty()),
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.9f),
                                            modifier = Modifier.size(52.dp),
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        "${story.mediaLabel} status",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White.copy(alpha = 0.9f),
                                    )
                                    val extras = listOfNotNull(
                                        story.attachmentName,
                                        story.trimMs?.let { "${it / 1000}s" },
                                        story.markup?.let { "markup: $it" },
                                    )
                                    if (extras.isNotEmpty()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            extras.joinToString(" · "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.78f),
                                        )
                                    }
                                }
                            }
                            if (story.mediaLabel == "Photo") {
                                LocalMediaImage(
                                    key = story.attachmentName,
                                    modifier = Modifier.fillMaxSize(),
                                    contentDescription = "Photo status",
                                    fallback = viewerPreview,
                                )
                            } else {
                                viewerPreview()
                            }
                        }
                        if (story.text.isNotBlank()) Spacer(Modifier.height(18.dp))
                    }
                    if (story.text.isNotBlank()) {
                        Text(
                            story.text,
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                Row(Modifier.fillMaxSize()) {
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(enabled = index > 0) { if (index > 0) index-- },
                    )
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable { advance() },
                    )
                }
            }

            notice?.let { message ->
                Box(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        message,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier
                            .background(Color.Black.copy(alpha = 0.42f), RoundedCornerShape(50))
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassIconButton(
                    Icons.Rounded.ChatBubble,
                    "Reply to status",
                    { notice = "Reply sent directly over Tox" },
                    size = 44.dp,
                    iconSize = 19.dp,
                    tint = Color.White,
                    container = Color.White.copy(alpha = 0.14f),
                    border = Color.White.copy(alpha = 0.2f),
                )
                Spacer(Modifier.width(14.dp))
                GlassIconButton(
                    Icons.Rounded.Repeat,
                    "Repost to status",
                    {
                        scope.launch {
                            client.addStory(story.text, story.mediaLabel, story.attachmentName, story.trimMs, story.markup).fold(
                                onSuccess = { notice = "Reposted to your status" },
                                onFailure = { notice = it.message ?: "Could not repost" },
                            )
                        }
                    },
                    size = 44.dp,
                    iconSize = 19.dp,
                    tint = Color.White,
                    container = Color.White.copy(alpha = 0.14f),
                    border = Color.White.copy(alpha = 0.2f),
                )
                Spacer(Modifier.width(14.dp))
                GlassIconButton(
                    if (story.saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    if (story.saved) "Remove saved status" else "Save status",
                    {
                        scope.launch {
                            client.setStorySaved(story.id, !story.saved).fold(
                                onSuccess = {
                                    notice = if (!story.saved) "Status saved — kept after 24 hours" else "Removed from saved statuses"
                                },
                                onFailure = { notice = it.message ?: "Could not update status" },
                            )
                        }
                    },
                    size = 44.dp,
                    iconSize = 19.dp,
                    tint = Color.White,
                    container = Color.White.copy(alpha = 0.14f),
                    border = Color.White.copy(alpha = 0.2f),
                )
            }
        }
    }
}

private fun mediaIcon(label: String): ImageVector = when (label) {
    "Video" -> Icons.Rounded.Videocam
    "Voice" -> Icons.Rounded.Mic
    "File" -> Icons.Rounded.AttachFile
    else -> Icons.Rounded.PhotoCamera
}

@Composable
private fun MediaEditorDialog(
    type: String,
    initialName: String?,
    initialTrimMs: Long?,
    initialMarkup: String?,
    maxTrimSeconds: Int = 120,
    stripExif: Boolean = false,
    onDismiss: () -> Unit,
    onRemove: () -> Unit,
    onApply: (name: String, trimMs: Long?, markup: String?) -> Unit,
) {
    val defaultName = when (type) {
        "Photo" -> "photo-1.jpg"
        "Video" -> "clip-1.mp4"
        "Voice" -> "voice-1.m4a"
        else -> "attachment.pdf"
    }
    var name by remember(type) { mutableStateOf(initialName ?: defaultName) }
    val supportsTrim = type == "Video" || type == "Voice"
    val supportsMarkup = type == "Photo" || type == "Video"
    var trimSeconds by remember(type) {
        mutableIntStateOf(((initialTrimMs ?: 15_000L) / 1000L).coerceIn(1L, maxTrimSeconds.toLong()).toInt())
    }
    var markup by remember(type) { mutableStateOf(initialMarkup.orEmpty()) }
    var pickedBytes by remember(type) { mutableStateOf<ByteArray?>(null) }
    val scope = rememberCoroutineScope()

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(Modifier.width(350.dp).padding(8.dp), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("$type attachment", style = MaterialTheme.typography.titleLarge)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.linearGradient(HubMediaGradients[type.length % HubMediaGradients.size])),
                    contentAlignment = Alignment.Center,
                ) {
                    val editorFallback: @Composable () -> Unit = {
                        Icon(
                            mediaIcon(type),
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(42.dp),
                        )
                    }
                    if (type == "Photo") {
                        LocalMediaImage(
                            key = name,
                            modifier = Modifier.fillMaxSize(),
                            contentDescription = "Photo preview",
                            fallback = editorFallback,
                        )
                    } else {
                        editorFallback()
                    }
                    if (supportsTrim) {
                        Text(
                            "${trimSeconds}s",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    if (supportsMarkup && markup.isNotBlank()) {
                        Text(
                            markup.trim().take(40),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .background(Color.Black.copy(alpha = 0.38f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
                NodexaTextField(
                    value = name,
                    onValueChange = { name = it.take(80) },
                    modifier = Modifier.fillMaxWidth(),
                    label = "File name",
                    leadingIcon = mediaIcon(type),
                )
                GlassButton(
                    text = when (type) {
                        "Photo" -> "Choose photo from device"
                        "Video" -> "Choose video from device"
                        "Voice" -> "Choose audio from device"
                        else -> "Choose file from device"
                    },
                    icon = Icons.Rounded.AttachFile,
                    height = 38.dp,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val kind = when (type) {
                            "Photo" -> "image"
                            "Video" -> "video"
                            "Voice" -> "audio"
                            else -> "file"
                        }
                        com.bvmdebu.nodexa.app.platform.pickMedia(kind) { picked ->
                            if (picked != null) {
                                name = picked.name.take(80)
                                pickedBytes = picked.bytes
                            }
                        }
                    },
                )
                if (supportsTrim) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Trim", style = MaterialTheme.typography.labelMedium, color = NodexaPalette.TextSoft, modifier = Modifier.weight(1f))
                            Text("${trimSeconds}s", style = MaterialTheme.typography.labelMedium, color = NodexaPalette.Teal)
                        }
                        Slider(
                            value = trimSeconds.toFloat(),
                            onValueChange = { trimSeconds = it.roundToInt().coerceIn(1, maxTrimSeconds) },
                            valueRange = 1f..maxTrimSeconds.toFloat(),
                        )
                    }
                }
                if (supportsMarkup) {
                    NodexaTextField(
                        value = markup,
                        onValueChange = { markup = it.take(60) },
                        modifier = Modifier.fillMaxWidth(),
                        label = "Markup overlay",
                        placeholder = "Text drawn on top of the media",
                        leadingIcon = Icons.Rounded.Title,
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassButton(
                        text = "Remove",
                        icon = Icons.Rounded.Close,
                        height = 40.dp,
                        modifier = Modifier.weight(1f),
                        contentColor = NodexaPalette.Red,
                        container = NodexaPalette.Red.copy(alpha = 0.08f),
                        borderColor = NodexaPalette.Red.copy(alpha = 0.25f),
                        onClick = onRemove,
                    )
                    GlassButton(
                        text = "Cancel",
                        height = 40.dp,
                        modifier = Modifier.weight(1f),
                        container = Color.Transparent,
                        onClick = onDismiss,
                    )
                }
                GradientButton(
                    text = "Attach $type",
                    icon = mediaIcon(type),
                    enabled = name.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val finalName = name.trim()
                        val bytes = pickedBytes
                        scope.launch {
                            if (bytes != null) {
                                withContext(Dispatchers.Default) {
                                    val stored = if (stripExif && type == "Photo") {
                                        com.bvmdebu.nodexa.app.platform.stripImageMetadata(bytes, if (finalName.endsWith(".png", true)) "image/png" else "image/jpeg")
                                    } else {
                                        bytes
                                    }
                                    com.bvmdebu.nodexa.app.platform.saveLocalMedia(finalName, stored)
                                }
                            }
                            onApply(
                                finalName,
                                if (supportsTrim) trimSeconds * 1000L else null,
                                markup.trim().takeIf { supportsMarkup && it.isNotEmpty() },
                            )
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun PostComposerDialog(
    client: ToxClient,
    onDismiss: () -> Unit,
    onPublished: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val contacts by client.contacts.collectAsState()
    val settings by client.settings.collectAsState()
    val friends = contacts.filter { !it.isGroup && !it.blocked }
    var text by remember { mutableStateOf("") }
    var mediaLabel by remember { mutableStateOf<String?>(null) }
    var mediaName by remember { mutableStateOf<String?>(null) }
    var mediaTrimMs by remember { mutableStateOf<Long?>(null) }
    var mediaMarkup by remember { mutableStateOf<String?>(null) }
    var editorType by remember { mutableStateOf<String?>(null) }
    var audience by remember { mutableStateOf(setOf<String>()) }
    var audienceOpen by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val canPost = text.isNotBlank() || mediaLabel != null

    Dialog(onDismissRequest = { if (!busy) onDismiss() }) {
        GlassCard(Modifier.width(370.dp).padding(8.dp), shape = RoundedCornerShape(22.dp)) {
            Column(
                Modifier.heightIn(max = 700.dp).verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("New story", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Stories stay on your profile until you delete them — any file type or size, delivered directly to friends.",
                    style = MaterialTheme.typography.bodySmall,
                    color = NodexaPalette.TextSoft,
                )
                NodexaTextField(
                    value = text,
                    onValueChange = { text = it.take(1000); error = null },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = "Share something with friends",
                    singleLine = false,
                    minLines = 3,
                )
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlassChip(
                        text = "File",
                        selected = mediaLabel == "File",
                        icon = Icons.Rounded.AttachFile,
                        tint = NodexaPalette.Teal,
                        onClick = {
                            com.bvmdebu.nodexa.app.platform.pickMedia("file") { picked ->
                                if (picked != null) {
                                    val name = uniqueFileName(picked.name, emptyList())
                                    scope.launch {
                                        withContext(Dispatchers.Default) {
                                            com.bvmdebu.nodexa.app.platform.saveLocalMedia(name, picked.bytes)
                                        }
                                        mediaLabel = "File"
                                        mediaName = name
                                        mediaTrimMs = null
                                        mediaMarkup = null
                                    }
                                }
                            }
                        },
                    )
                }
                mediaLabel?.let { label ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(NodexaPalette.Tint, RoundedCornerShape(12.dp))
                            .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(mediaIcon(label), contentDescription = null, tint = NodexaPalette.Teal, modifier = Modifier.size(15.dp))
                        val summary = buildString {
                            append(label)
                            mediaName?.let { append(" · ").append(it) }
                            mediaTrimMs?.let { append(" · ").append(it / 1000).append("s") }
                            mediaMarkup?.let { append(" · \"").append(it).append('"') }
                        }
                        Text(
                            summary,
                            style = MaterialTheme.typography.labelSmall,
                            color = NodexaPalette.TextSoft,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        GlassIconButton(
                            Icons.Rounded.Close,
                            "Remove attachment",
                            {
                                mediaLabel = null
                                mediaName = null
                                mediaTrimMs = null
                                mediaMarkup = null
                            },
                            size = 26.dp,
                            iconSize = 13.dp,
                            container = Color.Transparent,
                            border = Color.Transparent,
                            tint = NodexaPalette.TextSoft,
                        )
                    }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GlassChip(
                        text = if (audience.isEmpty()) "All friends" else "${audience.size} ${if (audience.size == 1) "friend" else "friends"}",
                        selected = audienceOpen,
                        icon = Icons.Rounded.Public,
                        tint = NodexaPalette.Violet,
                        onClick = { audienceOpen = !audienceOpen },
                    )
                    if (!audienceOpen) {
                        GradientCircleButton(
                            icon = Icons.Rounded.Send,
                            contentDescription = "Publish story",
                            onClick = {
                                if (canPost && !busy) {
                                    busy = true
                                    scope.launch {
                                        client.addHubPost(text, audience.toList(), mediaLabel, mediaName, mediaTrimMs, mediaMarkup).fold(
                                            onSuccess = {
                                                busy = false
                                                onPublished("Story published")
                                            },
                                            onFailure = {
                                                busy = false
                                                error = it.message ?: "Could not publish story"
                                            },
                                        )
                                    }
                                }
                            },
                            size = 44.dp,
                            enabled = canPost && !busy,
                        )
                    }
                }
                if (audienceOpen) {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        friends.forEach { friend ->
                            GlassChip(
                                text = friend.name,
                                selected = friend.id in audience,
                                tint = NodexaPalette.Violet,
                                onClick = {
                                    if (friend.id in audience) {
                                        audience = audience - friend.id
                                    } else if (audience.size >= MAX_POST_AUDIENCE) {
                                        error = "Stories can be shared with up to $MAX_POST_AUDIENCE friends"
                                    } else {
                                        audience = audience + friend.id
                                        error = null
                                    }
                                },
                            )
                        }
                    }
                }
                error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = NodexaPalette.Red) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassButton(
                        text = "Cancel",
                        height = 42.dp,
                        modifier = Modifier.weight(1f),
                        container = Color.Transparent,
                        onClick = { if (!busy) onDismiss() },
                    )
                    if (audienceOpen) {
                        GradientButton(
                            text = "Done",
                            icon = Icons.Rounded.Check,
                            height = 42.dp,
                            modifier = Modifier.weight(1f),
                            onClick = { audienceOpen = false },
                        )
                    } else {
                        GradientButton(
                            text = if (busy) "Publishing…" else "Publish story",
                            icon = Icons.Rounded.Send,
                            height = 42.dp,
                            enabled = canPost && !busy,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                busy = true
                                scope.launch {
                                    client.addHubPost(text, audience.toList(), mediaLabel, mediaName, mediaTrimMs, mediaMarkup).fold(
                                        onSuccess = {
                                            busy = false
                                            onPublished("Story published")
                                        },
                                        onFailure = {
                                            busy = false
                                            error = it.message ?: "Could not publish story"
                                        },
                                    )
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    editorType?.let { type ->
        MediaEditorDialog(
            type = type,
            initialName = if (mediaLabel == type) mediaName else null,
            initialTrimMs = if (mediaLabel == type) mediaTrimMs else null,
            initialMarkup = if (mediaLabel == type) mediaMarkup else null,
            maxTrimSeconds = 3600,
            stripExif = settings.stripExif,
            onDismiss = { editorType = null },
            onRemove = {
                mediaLabel = null
                mediaName = null
                mediaTrimMs = null
                mediaMarkup = null
                editorType = null
            },
            onApply = { name, trim, markup ->
                mediaLabel = type
                mediaName = name
                mediaTrimMs = trim
                mediaMarkup = markup
                editorType = null
            },
        )
    }
}

@Composable
private fun PostActivityDialog(activity: List<PostActivity>, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        GlassCard(Modifier.width(340.dp).padding(8.dp), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Story activity", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    GlassIconButton(Icons.Rounded.Close, "Close", onDismiss, size = 30.dp, iconSize = 15.dp)
                }
                if (activity.isEmpty()) {
                    Text(
                        "Likes, comments and views on your posts will show up here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NodexaPalette.TextSoft,
                    )
                } else {
                    Column(
                        Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        activity.take(20).forEach { item ->
                            val icon = when {
                                item.id.startsWith("like") -> Icons.Rounded.ThumbUp
                                item.id.startsWith("cmt") -> Icons.Rounded.Comment
                                else -> Icons.Rounded.Visibility
                            }
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .background(NodexaPalette.Tint, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(icon, contentDescription = null, tint = NodexaPalette.Teal, modifier = Modifier.size(14.dp))
                                Text(
                                    item.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NodexaPalette.Text,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
                GlassButton(
                    text = "Close",
                    modifier = Modifier.fillMaxWidth(),
                    container = Color.Transparent,
                    onClick = onDismiss,
                )
            }
        }
    }
}
