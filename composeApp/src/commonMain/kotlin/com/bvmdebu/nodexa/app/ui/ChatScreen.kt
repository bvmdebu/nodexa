package com.bvmdebu.nodexa.app.ui

import com.bvmdebu.nodexa.app.platform.cancelChatNotification
import com.bvmdebu.nodexa.app.platform.captureCameraPhoto
import com.bvmdebu.nodexa.app.platform.pickMedia
import com.bvmdebu.nodexa.app.platform.saveLocalMedia
import com.bvmdebu.nodexa.app.platform.startVoiceRecording
import com.bvmdebu.nodexa.app.platform.stopVoiceRecording
import com.bvmdebu.nodexa.app.platform.cancelVoiceRecording
import com.bvmdebu.nodexa.app.platform.playLocalAudio
import com.bvmdebu.nodexa.app.platform.stopLocalAudio
import com.bvmdebu.nodexa.app.platform.stripImageMetadata
import com.bvmdebu.nodexa.app.ui.components.GlassButton
import com.bvmdebu.nodexa.core.store.encodeChatDrafts
import com.bvmdebu.nodexa.core.store.decodeChatDrafts
import com.bvmdebu.nodexa.core.model.Contact
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import com.bvmdebu.nodexa.core.store.encodeChatSeenMarks
import com.bvmdebu.nodexa.core.store.decodeChatSeenMarks
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import com.bvmdebu.nodexa.core.model.CallRecord
import androidx.compose.material.icons.rounded.CallMade
import androidx.compose.material.icons.rounded.CallMissed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Reply
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SentimentDissatisfied
import androidx.compose.material.icons.rounded.SentimentVerySatisfied
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.LinkInteractionListener
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bvmdebu.nodexa.app.theme.NodexaPalette
import com.bvmdebu.nodexa.app.ui.components.backdropPalette
import com.bvmdebu.nodexa.app.ui.components.Avatar
import com.bvmdebu.nodexa.app.ui.components.EmptyState
import com.bvmdebu.nodexa.app.ui.components.GlassCard
import com.bvmdebu.nodexa.app.ui.components.GlassChip
import com.bvmdebu.nodexa.app.ui.components.GlassIconButton
import com.bvmdebu.nodexa.app.ui.components.GradientButton
import com.bvmdebu.nodexa.app.ui.components.GradientCircleButton
import com.bvmdebu.nodexa.app.ui.components.LocalMediaImage
import com.bvmdebu.nodexa.app.ui.components.SearchField
import com.bvmdebu.nodexa.app.ui.components.formatBytes
import com.bvmdebu.nodexa.app.ui.components.formatClockTime
import com.bvmdebu.nodexa.app.ui.components.formatDurationSeconds
import com.bvmdebu.nodexa.app.ui.components.statusLabel
import com.bvmdebu.nodexa.core.model.ChatMessage
import com.bvmdebu.nodexa.core.model.FileTransfer
import com.bvmdebu.nodexa.core.model.FileTransferState
import com.bvmdebu.nodexa.core.model.MessageKind
import com.bvmdebu.nodexa.core.model.MessageState
import com.bvmdebu.nodexa.core.model.actionMessageBody
import com.bvmdebu.nodexa.core.model.displayName
import com.bvmdebu.nodexa.core.model.exportChatAsJson
import com.bvmdebu.nodexa.core.model.exportChatAsText
import com.bvmdebu.nodexa.core.model.isActionMessage
import com.bvmdebu.nodexa.core.model.transferStats
import com.bvmdebu.nodexa.core.model.uniqueFileName
import com.bvmdebu.nodexa.core.tox.ToxClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import kotlin.random.Random

private val BubbleMine = Brush.linearGradient(listOf(Color(0xFF0F766E), Color(0xFF0369A1)))
private val DangerBubbleGradient = listOf(Color(0xFFDC2626), Color(0xFFB91C1C))
private const val PAGE_SIZE = 30
private const val LONG_MESSAGE_CHARS = 520
private const val LONG_MESSAGE_LINES = 10

private val UrlPattern = Regex("(https?://[^\\s]+|tox:[0-9A-Fa-f]{8,})")
private val SenderColorsDark = listOf(
    Color(0xFF2DD4BF), Color(0xFFA78BFA), Color(0xFF38BDF8), Color(0xFFF472B6),
    Color(0xFFFBBF24), Color(0xFF4ADE80), Color(0xFFFB7185), Color(0xFF22D3EE),
)
private val SenderColorsLight = listOf(
    Color(0xFF0F766E), Color(0xFF6D28D9), Color(0xFF0369A1), Color(0xFFBE185D),
    Color(0xFFB45309), Color(0xFF15803D), Color(0xFFBE123C), Color(0xFF0E7490),
)
private val ThumbGradients = listOf(
    listOf(Color(0xFF0E7490), Color(0xFF1D4ED8)),
    listOf(Color(0xFF7C3AED), Color(0xFFDB2777)),
    listOf(Color(0xFF0F766E), Color(0xFF065F46)),
    listOf(Color(0xFFB45309), Color(0xFF9D174D)),
    listOf(Color(0xFF4338CA), Color(0xFF0F766E)),
    listOf(Color(0xFF1E3A8A), Color(0xFF312E81)),
)

/** Deterministic, cross-platform string hash used for sender colours and thumbnails. */
private fun stableHash(key: String): Int {
    var hash = 0
    for (ch in key) hash = (hash * 31 + ch.code) and 0x7fffffff
    return hash
}

@Composable
private fun senderColor(key: String): Color {
    val palette = if (NodexaPalette.isDark) SenderColorsDark else SenderColorsLight
    return palette[stableHash(key) % palette.size]
}

private fun thumbBrush(message: ChatMessage, mine: Boolean): Brush {
    val index = stableHash(message.attachmentName ?: message.id) % ThumbGradients.size
    val shift = if (mine) 0 else 2
    return Brush.linearGradient(ThumbGradients[(index + shift) % ThumbGradients.size])
}

/** Linkifies URLs and `tox:` ids, and tints greentext lines. */
private fun buildChatText(
    text: String,
    linkColor: Color,
    toxColor: Color,
    greenColor: Color,
    onToxLink: (String) -> Unit,
): AnnotatedString = buildAnnotatedString {
    var lineStart = 0
    while (lineStart <= text.length) {
        val newline = text.indexOf('\n', lineStart)
        val lineEnd = if (newline < 0) text.length else newline
        if (lineEnd - lineStart > 1 && text[lineStart] == '>') {
            addStyle(SpanStyle(color = greenColor), lineStart, lineEnd)
        }
        if (newline < 0) break
        lineStart = newline + 1
    }
    var cursor = 0
    for (match in UrlPattern.findAll(text)) {
        if (match.range.first > cursor) append(text.substring(cursor, match.range.first))
        val raw = match.value.trimEnd('.', ',', ';', ':', '!', '?', ')', ']')
        val trailing = match.value.substring(raw.length)
        if (raw.startsWith("tox:", ignoreCase = true)) {
            withLink(
                LinkAnnotation.Clickable(
                    tag = raw,
                    styles = TextLinkStyles(style = SpanStyle(color = toxColor, fontWeight = FontWeight.SemiBold)),
                    linkInteractionListener = LinkInteractionListener { onToxLink(raw) },
                ),
            ) { append(raw) }
        } else {
            withLink(
                LinkAnnotation.Url(
                    url = raw,
                    styles = TextLinkStyles(style = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)),
                ),
            ) { append(raw) }
        }
        append(trailing)
        cursor = match.range.last + 1
    }
    if (cursor < text.length) append(text.substring(cursor))
}

private fun formatEta(seconds: Long): String =
    if (seconds < 60) "${seconds}s" else "${seconds / 60}m ${(seconds % 60).toString().padStart(2, '0')}s"

@Composable
private fun chatBackgroundColors(mode: String): List<Color> =
    backdropPalette(mode, NodexaPalette.isDark).chatTint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    client: ToxClient,
    contactId: String,
    onBack: () -> Unit,
    enterToSend: Boolean = true,
    onOpenInfo: (String) -> Unit = {},
) {
    val contacts by client.contacts.collectAsState()
    val messagesByContact by client.messages.collectAsState()
    val transfers by client.transfers.collectAsState()
    val typing by client.typing.collectAsState()
    val settings by client.settings.collectAsState()
    val contact = contacts.firstOrNull { it.id == contactId }
    val messages = messagesByContact[contactId].orEmpty()
    val callLog by client.callLog.collectAsState()
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val focusRequester = remember { FocusRequester() }

    var input by remember(contactId) {
        mutableStateOf(decodeChatDrafts(client.settings.value.chatDrafts)[contactId].orEmpty())
    }
    var selecting by remember(contactId) { mutableStateOf(false) }
    var selectedIds by remember(contactId) { mutableStateOf<Set<String>>(emptySet()) }
    var forwardOpen by remember(contactId) { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf<String?>(null) }
    var recording by remember { mutableStateOf(false) }
    var recordedMs by remember { mutableLongStateOf(0L) }
    var replyingTo by remember { mutableStateOf<ChatMessage?>(null) }
    var viewingMedia by remember { mutableStateOf<ChatMessage?>(null) }
    var exportOpen by remember { mutableStateOf(false) }
    var noticeIsError by remember { mutableStateOf(false) }
    var pageLimit by remember(contactId) { mutableStateOf(PAGE_SIZE) }
    val listState = rememberLazyListState()

    LaunchedEffect(contactId) { cancelChatNotification(contactId) }

    fun announce(text: String, error: Boolean = false) {
        notice = text
        noticeIsError = error
    }

    LaunchedEffect(recording) {
        while (recording) {
            delay(250)
            recordedMs += 250
        }
    }

    // Opening a chat marks it read, and each new incoming message does too —
    // including the Home Recents entry (persisted settings watermark).
    LaunchedEffect(contactId, messages.map { it.id }) {
        client.clearUnread(contactId)
        val last = messages.lastOrNull()?.timestamp
        if (last != null) {
            val s = client.settings.value
            val marks = decodeChatSeenMarks(s.recentsChatSeen).toMutableMap()
            if (last > (marks[contactId] ?: 0L)) {
                marks[contactId] = last
                client.saveSettings(s.copy(recentsChatSeen = encodeChatSeenMarks(marks)))
            }
        }
    }

    // Persist an unsent draft per chat (debounced); sending clears it.
    LaunchedEffect(contactId, input) {
        val current = decodeChatDrafts(client.settings.value.chatDrafts)[contactId].orEmpty()
        if (input == current) return@LaunchedEffect
        delay(350)
        val s = client.settings.value
        val drafts = decodeChatDrafts(s.chatDrafts).toMutableMap()
        if (input.isEmpty()) drafts.remove(contactId) else drafts[contactId] = input
        client.saveSettings(s.copy(chatDrafts = encodeChatDrafts(drafts)))
    }

    val visible = messages.filter { message ->
        (settings.groupSystemMessages || message.kind != MessageKind.SYSTEM) &&
            (searchQuery.isBlank() ||
                message.text.contains(searchQuery.trim(), ignoreCase = true) ||
                (message.attachmentName?.contains(searchQuery.trim(), ignoreCase = true) == true))
    }
    val today = Clock.System.todayIn(TimeZone.currentSystemDefault()).toEpochDays()
    val timeZone = TimeZone.currentSystemDefault()
    fun dayId(timestamp: Long): Int =
        Instant.fromEpochMilliseconds(timestamp).toLocalDateTime(timeZone).date.toEpochDays()
    fun dayLabel(timestamp: Long, day: Int): String {
        val diff = today - day
        return when (diff) {
            0 -> "Today"
            1 -> "Yesterday"
            else -> {
                val dt = Instant.fromEpochMilliseconds(timestamp).toLocalDateTime(timeZone)
                val month = dt.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
                "${dt.dayOfMonth} $month"
            }
        }
    }
    // Chronological timeline of messages plus (optionally) inline call events.
    val callEvents = if (settings.callEventsInChat && searchQuery.isBlank()) {
        callLog.filter { it.contactId == contactId && !it.conference }
    } else {
        emptyList()
    }
    val timeline = (
        visible.map { ChatTimelineEntry(timestamp = it.timestamp, message = it) } +
            callEvents.map { ChatTimelineEntry(timestamp = it.timestamp, call = it) }
        ).sortedBy { it.timestamp }
    val pagedTimeline = timeline.takeLast(pageLimit)
    val rows = pagedTimeline.mapIndexed { index, entry ->
        TimelineRow(
            timestamp = entry.timestamp,
            entry = entry,
            showHeader = index == 0 || dayId(pagedTimeline[index - 1].timestamp) != dayId(entry.timestamp),
        )
    }
    val hiddenOlder = (timeline.size - pagedTimeline.size).coerceAtLeast(0)
    var hasNewMessages by remember(contactId) { mutableStateOf(false) }
    LaunchedEffect(contactId, messages.size, searchOpen) {
        if (messages.isNotEmpty() && searchQuery.isBlank()) {
            // reverseLayout: index 0 is the newest message, just above the
            // composer. Only follow automatically when already near the bottom;
            // otherwise surface the "New messages" pill instead of yanking.
            if (listState.firstVisibleItemIndex <= 1) {
                runCatching { listState.animateScrollToItem(0) }
                hasNewMessages = false
            } else {
                hasNewMessages = true
            }
        }
    }
    LaunchedEffect(listState.firstVisibleItemIndex) {
        if (listState.firstVisibleItemIndex <= 1) hasNewMessages = false
    }
    // Reverse-layout paging: reaching the oldest loaded row pulls in the next page.
    LaunchedEffect(listState, hiddenOlder) {
        if (hiddenOlder <= 0) return@LaunchedEffect
        snapshotFlow {
            val info = listState.layoutInfo
            (info.visibleItemsInfo.lastOrNull()?.index ?: 0) to info.totalItemsCount
        }
            .distinctUntilChanged()
            .collect { (lastVisible, total) ->
                if (hiddenOlder > 0 && total > 0 && lastVisible >= total - 1) pageLimit += PAGE_SIZE
            }
    }

    val send: () -> Unit = {
        val text = input.trim()
        if (text.isNotEmpty()) {
            val replyId = replyingTo?.id
            scope.launch { client.sendMessage(contactId, text, replyId) }
            input = ""
            replyingTo = null
            notice = null
            noticeIsError = false
        }
    }
    val toggleRecording: () -> Unit = {
        if (!recording) {
            com.bvmdebu.nodexa.app.platform.requestMediaPermissions()
            if (startVoiceRecording()) {
                recording = true
                recordedMs = 0L
                announce("Recording voice message")
            } else {
                announce("Microphone unavailable or permission denied", error = true)
            }
        } else {
            recording = false
            val duration = recordedMs.coerceAtLeast(1000L)
            val captured = stopVoiceRecording(duration)
            if (captured != null) {
                scope.launch {
                    val name = uniqueFileName(captured.name, messages.map { it.attachmentName })
                    withContext(Dispatchers.Default) { saveLocalMedia(name, captured.bytes) }
                    client.sendVoiceMessage(contactId, duration, name)
                    announce("Voice message sent")
                }
            } else {
                announce("Recording was too short", error = true)
            }
        }
    }
    val cancelRecording: () -> Unit = {
        recording = false
        recordedMs = 0L
        cancelVoiceRecording()
    }
    var pendingCallVideo by remember { mutableStateOf<Boolean?>(null) }
    val startCallNow: (Boolean) -> Unit = { video ->
        scope.launch {
            val result = if (contact?.isGroup == true) {
                client.startGroupCall(contactId, video)
            } else {
                client.startCall(contactId, video)
            }
            result.onFailure { announce(it.message ?: "Could not start the call", error = true) }
        }
    }
    val runCall: (Boolean) -> Unit = { video ->
        if (settings.confirmCall) pendingCallVideo = video else startCallNow(video)
    }
    val backgroundColors = chatBackgroundColors(settings.chatBackground)

    LaunchedEffect(contactId) { runCatching { focusRequester.requestFocus() } }
    Box(
        Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.isCtrlPressed && event.key == Key.F) {
                    searchOpen = !searchOpen
                    if (!searchOpen) searchQuery = ""
                    true
                } else {
                    false
                }
            },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(backgroundColors)),
        )
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                if (selecting) {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                        navigationIcon = {
                            GlassIconButton(
                                Icons.Rounded.Close,
                                "Cancel selection",
                                onClick = {
                                    selecting = false
                                    selectedIds = emptySet()
                                },
                                modifier = Modifier.padding(start = 8.dp),
                                size = 38.dp,
                            )
                        },
                        title = {
                            Text(
                                if (selectedIds.isEmpty()) "Select messages" else "${selectedIds.size} selected",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        },
                        actions = {
                            GlassIconButton(
                                Icons.Rounded.ContentCopy,
                                "Copy selected",
                                onClick = {
                                    val text = messages.filter { it.id in selectedIds }
                                        .mapNotNull { m -> m.text.takeIf { it.isNotBlank() } }
                                        .joinToString("\n")
                                    if (text.isNotEmpty()) {
                                        clipboard.setText(AnnotatedString(text))
                                        announce("Copied ${selectedIds.size} message(s)")
                                    }
                                    selecting = false
                                    selectedIds = emptySet()
                                },
                                size = 36.dp,
                                iconSize = 18.dp,
                            )
                            Spacer(Modifier.width(4.dp))
                            GlassIconButton(
                                Icons.Rounded.Send,
                                "Forward selected",
                                onClick = { if (selectedIds.isNotEmpty()) forwardOpen = true },
                                size = 36.dp,
                                iconSize = 17.dp,
                                tint = if (selectedIds.isEmpty()) NodexaPalette.TextDim else NodexaPalette.Teal,
                            )
                            Spacer(Modifier.width(4.dp))
                            GlassIconButton(
                                Icons.Rounded.DeleteOutline,
                                "Delete selected",
                                onClick = {
                                    val ids = selectedIds
                                    selecting = false
                                    selectedIds = emptySet()
                                    scope.launch { ids.forEach { client.deleteMessage(contactId, it) } }
                                },
                                size = 36.dp,
                                iconSize = 18.dp,
                                tint = NodexaPalette.Red,
                            )
                        },
                    )
                } else TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    navigationIcon = {
                        GlassIconButton(
                            Icons.Rounded.ArrowBack,
                            "Back",
                            onBack,
                            modifier = Modifier.padding(start = 8.dp),
                            size = 38.dp,
                        )
                    },
                    title = {
                        Row(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onOpenInfo(contactId) }
                                .padding(end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Avatar(
                                name = contact?.displayName ?: contactId,
                                status = if (contact?.isGroup == true) null else contact?.connectionStatus,
                                sizeDp = 36.dp,
                                isGroup = contact?.isGroup == true,
                                avatarKey = contact?.avatarKey,
                            )
                            Spacer(Modifier.width(9.dp))
                            Column {
                                Text(
                                    contact?.displayName ?: contactId,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                when {
                                    typing.contains(contactId) -> TypingDots()
                                    contact?.isGroup == true -> Text(
                                        "${contact.memberCount} members",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NodexaPalette.TextSoft,
                                    )
                                    contact != null -> Text(
                                        statusLabel(contact.connectionStatus),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NodexaPalette.TextSoft,
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        GlassIconButton(
                            Icons.Rounded.Search,
                            "Search messages",
                            onClick = {
                                searchOpen = !searchOpen
                                if (!searchOpen) searchQuery = ""
                            },
                            size = 36.dp,
                            iconSize = 18.dp,
                            tint = if (searchOpen) NodexaPalette.Teal else NodexaPalette.Text,
                        )
                        Spacer(Modifier.width(4.dp))
                        GlassIconButton(
                            Icons.Rounded.Call,
                            "Voice call",
                            onClick = { runCall(false) },
                            size = 36.dp,
                            iconSize = 18.dp,
                        )
                        Spacer(Modifier.width(4.dp))
                        Box {
                            GlassIconButton(
                                Icons.Rounded.MoreVert,
                                "More",
                                onClick = { menuOpen = true },
                                size = 36.dp,
                                iconSize = 18.dp,
                            )
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                if (contact?.isGroup == true) {
                                    MenuItem("Start voice call", Icons.Rounded.Call) {
                                        menuOpen = false
                                        runCall(false)
                                    }
                                    MenuItem("Start video call", Icons.Rounded.Videocam) {
                                        menuOpen = false
                                        runCall(true)
                                    }
                                    MenuItem("Group info", Icons.Rounded.Groups) {
                                        menuOpen = false
                                        onOpenInfo(contactId)
                                    }
                                } else {
                                    MenuItem("Voice call", Icons.Rounded.Call) {
                                        menuOpen = false
                                        runCall(false)
                                    }
                                    MenuItem("Video call", Icons.Rounded.Videocam) {
                                        menuOpen = false
                                        runCall(true)
                                    }
                                    MenuItem("Friend info", Icons.Rounded.Person) {
                                        menuOpen = false
                                        onOpenInfo(contactId)
                                    }
                                }
                                MenuItem("Export chat", Icons.Rounded.Download) {
                                    menuOpen = false
                                    exportOpen = true
                                }
                                if (contact != null) {
                                    MenuItem(
                                        if (contact.pinned) "Unpin chat" else "Pin chat",
                                        Icons.Rounded.PushPin,
                                    ) {
                                        menuOpen = false
                                        scope.launch { client.setPinned(contactId, !contact.pinned) }
                                    }
                                    MenuItem(
                                        if (contact.muted) "Unmute" else "Mute",
                                        if (contact.muted) Icons.Rounded.Notifications else Icons.Rounded.NotificationsOff,
                                    ) {
                                        menuOpen = false
                                        scope.launch { client.setMuted(contactId, !contact.muted) }
                                    }
                                }
                                MenuItem("Mark unread", Icons.Rounded.MarkChatUnread) {
                                    menuOpen = false
                                    scope.launch {
                                        client.markUnread(contactId)
                                        onBack()
                                    }
                                }
                                MenuItem("Archive", Icons.Rounded.Archive) {
                                    menuOpen = false
                                    scope.launch {
                                        client.archiveContact(contactId)
                                        onBack()
                                    }
                                }
                                if (contact?.isGroup == true) {
                                    MenuItem("Leave group", Icons.Rounded.ExitToApp, danger = true) {
                                        menuOpen = false
                                        scope.launch {
                                            client.leaveGroup(contactId)
                                            onBack()
                                        }
                                    }
                                } else {
                                    MenuItem(
                                        if (contact?.blocked == true) "Unblock" else "Block",
                                        if (contact?.blocked == true) Icons.Rounded.LockOpen else Icons.Rounded.Block,
                                    ) {
                                        menuOpen = false
                                        scope.launch {
                                            if (contact?.blocked == true) client.unblockContact(contactId)
                                            else client.blockContact(contactId)
                                        }
                                    }
                                    MenuItem("Clear chat", Icons.Rounded.DeleteSweep) {
                                        menuOpen = false
                                        scope.launch { client.clearChatHistory(contactId) }
                                    }
                                    MenuItem("Delete chat", Icons.Rounded.DeleteOutline, danger = true) {
                                        menuOpen = false
                                        scope.launch {
                                            client.removeContact(contactId)
                                            onBack()
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                    },
                )
            },
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                notice?.let { text ->
                    val tone = if (noticeIsError) NodexaPalette.Red else NodexaPalette.Teal
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .background(tone.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            if (noticeIsError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = tone,
                            modifier = Modifier.size(17.dp),
                        )
                        Text(
                            text,
                            style = MaterialTheme.typography.bodySmall,
                            color = tone,
                            modifier = Modifier.weight(1f),
                        )
                        GlassIconButton(
                            Icons.Rounded.Close,
                            "Dismiss",
                            {
                                notice = null
                                noticeIsError = false
                            },
                            size = 26.dp,
                            iconSize = 14.dp,
                            tint = tone,
                            container = Color.Transparent,
                            border = Color.Transparent,
                        )
                    }
                }

                // Bottom-anchored list: newest message sits just above the composer
                // and older ones stack upward (like WhatsApp / Instagram DMs).
                Box(Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = listState,
                    reverseLayout = true,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(if (settings.compactMessages) 4.dp else 8.dp),
                ) {
                    if (messages.isEmpty()) {
                        item(key = "empty") {
                            Box(Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                                EmptyState(
                                    title = "Say hello",
                                    subtitle = "Messages travel directly to your friend, end-to-end encrypted.",
                                    icon = Icons.Rounded.ChatBubble,
                                )
                            }
                        }
                    } else if (visible.isEmpty()) {
                        item(key = "no-results") {
                            Box(Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                                EmptyState(
                                    title = "No messages match",
                                    subtitle = "Try a different search term.",
                                    icon = Icons.Rounded.Search,
                                )
                            }
                        }
                    } else {
                        items(rows.asReversed(), key = { row ->
                            val msg = row.entry.message
                            if (msg != null) "m-${msg.id}" else "c-${row.entry.call!!.id}"
                        }) { row ->
                            val timestamp = row.timestamp
                            val showHeader = row.showHeader
                            val message = row.entry.message
                            val callRecord = row.entry.call
                            Column(Modifier.fillMaxWidth().animateItem()) {
                                if (showHeader) {
                                    Box(
                                        Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            dayLabel(timestamp, dayId(timestamp)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NodexaPalette.TextSoft,
                                            modifier = Modifier
                                                .background(NodexaPalette.Tint, RoundedCornerShape(50))
                                                .padding(horizontal = 12.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                                if (callRecord != null) {
                                    CallEventRow(callRecord)
                                } else if (message != null) {
                                if (message.kind == MessageKind.SYSTEM) {
                                    SystemNoteRow(message.text)
                                } else {
                                val linkedTransfer = transfers.values.firstOrNull { it.messageId == message.id }
                                // Swipe a bubble to the right to quote it (in addition to long-press).
                                var swipeX by remember(message.id) { mutableFloatStateOf(0f) }
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer { translationX = swipeX }
                                        .pointerInput(message.id) {
                                            detectHorizontalDragGestures(
                                                onDragStart = { swipeX = 0f },
                                                onHorizontalDrag = { change, dragAmount ->
                                                    change.consume()
                                                    swipeX = (swipeX + dragAmount).coerceIn(0f, 88.dp.toPx())
                                                },
                                                onDragEnd = {
                                                    if (swipeX >= 48.dp.toPx()) replyingTo = message
                                                    swipeX = 0f
                                                },
                                                onDragCancel = { swipeX = 0f },
                                            )
                                        },
                                ) {
                                    MessageBubble(
                                        message = message,
                                        transfer = linkedTransfer,
                                        compact = settings.compactMessages,
                                        showSender = contact?.isGroup == true && !message.sentByMe && !message.senderName.isNullOrBlank(),
                                        stripExif = settings.stripExif,
                                        onCancelTransfer = {
                                            linkedTransfer?.let { t -> scope.launch { client.cancelTransfer(t.id) } }
                                        },
                                        onPauseTransfer = {
                                            linkedTransfer?.let { t -> scope.launch { client.pauseTransfer(t.id) } }
                                        },
                                        onResumeTransfer = {
                                            linkedTransfer?.let { t -> scope.launch { client.resumeTransfer(t.id) } }
                                        },
                                        selecting = selecting,
                                        selected = message.id in selectedIds,
                                        onToggleSelect = {
                                            selectedIds = if (message.id in selectedIds) {
                                                selectedIds - message.id
                                            } else {
                                                selectedIds + message.id
                                            }
                                        },
                                        onSelectMode = {
                                            selecting = true
                                            selectedIds = selectedIds + message.id
                                        },
                                        onReply = { replyingTo = message },
                                        onDelete = { scope.launch { client.deleteMessage(contactId, message.id) } },
                                        onReact = { key -> scope.launch { client.reactToMessage(contactId, message.id, key) } },
                                        onCopy = {
                                            clipboard.setText(AnnotatedString(message.text))
                                            notice = null
                                            noticeIsError = false
                                        },
                                        onOpenMedia = { viewingMedia = message },
                                        onToxLink = { raw ->
                                            val toxId = raw.substringAfter(':', raw)
                                            clipboard.setText(AnnotatedString(toxId))
                                            announce("Tox ID copied — paste it in Add friend")
                                        },
                                    )
                                }
                                }
                                }
                            }
                        }
                    }
                    if (hiddenOlder > 0) {
                        item(key = "older") {
                            Box(
                                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(
                                    Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(NodexaPalette.TintSoft)
                                        .border(1.dp, NodexaPalette.TintStroke, RoundedCornerShape(50))
                                        .clickable { pageLimit += PAGE_SIZE }
                                        .padding(horizontal = 14.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.History,
                                        contentDescription = null,
                                        tint = NodexaPalette.Teal,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        "Load $hiddenOlder older message${if (hiddenOlder == 1) "" else "s"}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = NodexaPalette.TextSoft,
                                    )
                                }
                            }
                        }
                    }
                    if (searchOpen) {
                        item(key = "search") {
                            SearchField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                                placeholder = "Search in conversation",
                            )
                        }
                    }
                    item(key = "encryption") {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = NodexaPalette.TextDim,
                                modifier = Modifier.size(11.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "End-to-end encrypted · peer-to-peer",
                                style = MaterialTheme.typography.labelSmall,
                                color = NodexaPalette.TextDim,
                            )
                        }
                    }
                }

                if (hasNewMessages) {
                    Row(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Brush.horizontalGradient(listOf(NodexaPalette.Teal, NodexaPalette.Sky)))
                            .clickable {
                                hasNewMessages = false
                                scope.launch { runCatching { listState.animateScrollToItem(0) } }
                            }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = NodexaPalette.TealDeep,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            "New messages",
                            style = MaterialTheme.typography.labelSmall,
                            color = NodexaPalette.TealDeep,
                        )
                    }
                }
                }

                // Faint centred divider dissolves the list edge into the composer.
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    NodexaPalette.Hairline,
                                    NodexaPalette.Hairline,
                                    Color.Transparent,
                                ),
                            ),
                        ),
                )

                replyingTo?.let { target ->
                    ReplyBanner(target) { replyingTo = null }
                }

                if (recording) {
                    RecordingBanner(recordedMs, onCancel = cancelRecording)
                } else {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AttachmentChip(Icons.Rounded.PhotoCamera, "Camera") {
                            com.bvmdebu.nodexa.app.platform.requestMediaPermissions()
                            captureCameraPhoto { picked ->
                                if (picked != null) {
                                    scope.launch {
                                        val name = uniqueFileName(picked.name, messages.map { it.attachmentName })
                                        withContext(Dispatchers.Default) {
                                            val bytes = if (settings.stripExif) stripImageMetadata(picked.bytes, picked.mimeType) else picked.bytes
                                            saveLocalMedia(name, bytes)
                                        }
                                        client.sendImage(contactId, name)
                                    }
                                }
                            }
                        }
                        AttachmentChip(Icons.Rounded.Image, "Photo") {
                            pickMedia("image") { picked ->
                                if (picked != null) {
                                    scope.launch {
                                        val name = uniqueFileName(picked.name, messages.map { it.attachmentName })
                                        withContext(Dispatchers.Default) {
                                            val bytes = if (settings.stripExif) stripImageMetadata(picked.bytes, picked.mimeType) else picked.bytes
                                            saveLocalMedia(name, bytes)
                                        }
                                        client.sendImage(contactId, name)
                                    }
                                }
                            }
                        }
                        AttachmentChip(Icons.Rounded.Videocam, "Video") {
                            pickMedia("video") { picked ->
                                if (picked != null) {
                                    scope.launch {
                                        val name = uniqueFileName(picked.name, messages.map { it.attachmentName })
                                        withContext(Dispatchers.Default) { saveLocalMedia(name, picked.bytes) }
                                        client.sendVideo(contactId, name, 30_000L)
                                    }
                                }
                            }
                        }
                        AttachmentChip(Icons.Rounded.AttachFile, "File") {
                            pickMedia("file") { picked ->
                                if (picked != null) {
                                    scope.launch {
                                        val name = uniqueFileName(picked.name, messages.map { it.attachmentName })
                                        withContext(Dispatchers.Default) { saveLocalMedia(name, picked.bytes) }
                                        client.sendFile(contactId, name, picked.bytes.size.toLong().coerceAtLeast(1L))
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = 2.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GlassCard(Modifier.weight(1f), shape = RoundedCornerShape(20.dp)) {
                        BasicTextField(
                            value = input,
                            onValueChange = { input = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 13.dp)
                                .onPreviewKeyEvent { event ->
                                    val isEnter = event.key == Key.Enter || event.key == Key.NumPadEnter
                                    if (enterToSend && isEnter && !event.isShiftPressed) {
                                        if (event.type == KeyEventType.KeyDown) send()
                                        true
                                    } else {
                                        false
                                    }
                                },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = NodexaPalette.Text),
                            cursorBrush = SolidColor(NodexaPalette.Teal),
                            maxLines = 4,
                            keyboardOptions = KeyboardOptions(
                                imeAction = if (enterToSend) ImeAction.Send else ImeAction.Default,
                            ),
                            keyboardActions = KeyboardActions(
                                onSend = { if (enterToSend) send() },
                            ),
                            decorationBox = { inner ->
                                Box {
                                    if (input.isEmpty()) {
                                        Text(
                                            "Message",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = NodexaPalette.TextDim,
                                        )
                                    }
                                    inner()
                                }
                            },
                        )
                    }
                    when {
                        recording -> GradientCircleButton(
                            icon = Icons.Rounded.Stop,
                            contentDescription = "Stop and send recording",
                            onClick = toggleRecording,
                            size = 48.dp,
                            gradient = DangerBubbleGradient,
                            tint = Color.White,
                        )
                        input.isNotBlank() -> GradientCircleButton(
                            icon = Icons.Rounded.Send,
                            contentDescription = "Send",
                            onClick = send,
                            size = 48.dp,
                        )
                        else -> GradientCircleButton(
                            icon = Icons.Rounded.Mic,
                            contentDescription = "Record voice message",
                            onClick = toggleRecording,
                            size = 48.dp,
                        )
                    }
                }
            }
        }

        viewingMedia?.let { media ->
            MediaViewer(
                message = media,
                onClose = { viewingMedia = null },
                onAction = { action ->
                    val name = media.attachmentName ?: if (media.kind == MessageKind.VIDEO) "video" else "photo"
                    when (action) {
                        "save" -> announce("Saving $name to Downloads arrives with the platform layer")
                        "share" -> announce("Sharing $name arrives with the platform layer")
                        else -> announce("Opening $name in an external app arrives with the platform layer")
                    }
                },
            )
        }

        if (exportOpen) {
            ExportDialog(
                contactName = contact?.displayName ?: contactId,
                messages = messages,
                onDismiss = { exportOpen = false },
            )
        }

        pendingCallVideo?.let { video ->
            val label = if (video) "video" else "voice"
            Dialog(onDismissRequest = { pendingCallVideo = null }) {
                GlassCard(Modifier.width(330.dp).padding(8.dp), shape = RoundedCornerShape(22.dp)) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Start $label call?", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Call ${contact?.displayName ?: contactId} directly over Tox?",
                            style = MaterialTheme.typography.bodySmall,
                            color = NodexaPalette.TextSoft,
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassButton(
                                text = "Cancel",
                                modifier = Modifier.weight(1f),
                                container = Color.Transparent,
                                onClick = { pendingCallVideo = null },
                            )
                            GradientButton(
                                text = "Call",
                                icon = if (video) Icons.Rounded.Videocam else Icons.Rounded.Call,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    pendingCallVideo = null
                                    startCallNow(video)
                                },
                            )
                        }
                    }
                }
            }
        }

        if (forwardOpen) {
            ForwardDialog(
                contacts = contacts,
                excludeId = contactId,
                onDismiss = { forwardOpen = false },
                onPick = { target ->
                    val ids = selectedIds
                    val payloads = messages.filter { it.id in ids }.map { m ->
                        m.text.ifBlank {
                            when (m.kind) {
                                MessageKind.IMAGE -> "[Photo]"
                                MessageKind.VIDEO -> "[Video]"
                                MessageKind.FILE -> "[File] ${m.attachmentName ?: ""}".trim()
                                MessageKind.VOICE -> "[Voice message]"
                                MessageKind.SYSTEM -> m.text
                                else -> ""
                            }
                        }
                    }.filter { it.isNotBlank() }
                    forwardOpen = false
                    selecting = false
                    selectedIds = emptySet()
                    scope.launch {
                        payloads.forEach { client.sendMessage(target.id, it) }
                        announce("Forwarded ${payloads.size} message(s) to ${target.name}")
                    }
                },
            )
        }
    }
}

@Composable
private fun MenuItem(
    label: String,
    icon: ImageVector,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    val tint = if (danger) NodexaPalette.Red else NodexaPalette.Text
    DropdownMenuItem(
        text = { Text(label, style = MaterialTheme.typography.bodyMedium, color = tint) },
        leadingIcon = { Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp)) },
        onClick = onClick,
    )
}

@Composable
private fun ReplyBanner(target: ChatMessage, onDismiss: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .background(NodexaPalette.Tint, RoundedCornerShape(14.dp))
            .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(3.dp).height(30.dp).background(NodexaPalette.Teal, RoundedCornerShape(2.dp)))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                if (target.sentByMe) "Replying to yourself" else "Replying to message",
                style = MaterialTheme.typography.labelSmall,
                color = NodexaPalette.Teal,
            )
            Text(
                target.text,
                style = MaterialTheme.typography.bodySmall,
                color = NodexaPalette.TextSoft,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        GlassIconButton(
            Icons.Rounded.Close,
            "Cancel reply",
            onDismiss,
            size = 32.dp,
            iconSize = 16.dp,
            container = Color.Transparent,
            border = Color.Transparent,
        )
    }
}

@Composable
private fun RecordingBanner(recordedMs: Long, onCancel: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "recording")
    val alpha by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "recordingAlpha",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .background(NodexaPalette.Red.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
            .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(9.dp).alpha(alpha).background(NodexaPalette.Red, CircleShape))
        Text(
            "Recording",
            style = MaterialTheme.typography.labelLarge,
            color = NodexaPalette.Red,
        )
        RecordingWave()
        Text(
            formatDurationSeconds(((recordedMs / 1000).toInt()).coerceAtLeast(0)),
            style = MaterialTheme.typography.labelLarge,
            color = NodexaPalette.Red,
            modifier = Modifier.weight(1f),
        )
        Text(
            "tap stop to send",
            style = MaterialTheme.typography.labelSmall,
            color = NodexaPalette.Red.copy(alpha = 0.72f),
        )
        GlassIconButton(
            Icons.Rounded.Close,
            "Discard recording",
            onCancel,
            size = 30.dp,
            iconSize = 15.dp,
            tint = NodexaPalette.Red,
            container = NodexaPalette.Red.copy(alpha = 0.10f),
            border = Color.Transparent,
        )
    }
}

@Composable
private fun RecordingWave() {
    val transition = rememberInfiniteTransition(label = "wave")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        repeat(7) { index ->
            val scale by transition.animateFloat(
                initialValue = 0.35f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(420, delayMillis = index * 70), RepeatMode.Reverse),
                label = "waveBar$index",
            )
            Box(
                Modifier
                    .width(2.5.dp)
                    .height((4 + (index % 3) * 4).dp * scale)
                    .background(NodexaPalette.Red.copy(alpha = 0.85f), RoundedCornerShape(2.dp)),
            )
        }
    }
}

@Composable
private fun AttachmentChip(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(NodexaPalette.TintSoft)
            .border(1.dp, NodexaPalette.TintStroke, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, contentDescription = null, tint = NodexaPalette.Teal, modifier = Modifier.size(17.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = NodexaPalette.TextSoft)
    }
}

@Composable
private fun SystemNoteRow(text: String) {
    Box(Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            color = NodexaPalette.TextSoft,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .background(NodexaPalette.Tint, RoundedCornerShape(50))
                .border(1.dp, NodexaPalette.TintStroke, RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 5.dp),
        )
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun MessageBubble(
    message: ChatMessage,
    transfer: FileTransfer?,
    compact: Boolean,
    showSender: Boolean = false,
    stripExif: Boolean = true,
    selecting: Boolean = false,
    selected: Boolean = false,
    onToggleSelect: () -> Unit = {},
    onSelectMode: () -> Unit = {},
    onCancelTransfer: () -> Unit = {},
    onPauseTransfer: () -> Unit = {},
    onResumeTransfer: () -> Unit = {},
    onReply: () -> Unit = {},
    onDelete: () -> Unit = {},
    onReact: (String) -> Unit = {},
    onCopy: () -> Unit = {},
    onOpenMedia: () -> Unit = {},
    onToxLink: (String) -> Unit = {},
) {
    val mine = message.sentByMe
    var menuOpen by remember(message.id) { mutableStateOf(false) }
    var infoOpen by remember(message.id) { mutableStateOf(false) }
    val shape = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomStart = if (mine) 20.dp else 6.dp,
        bottomEnd = if (mine) 6.dp else 20.dp,
    )
    val isMedia = message.kind == MessageKind.IMAGE || message.kind == MessageKind.VIDEO
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
    ) {
        Box {
            Surface(
                shape = shape,
                color = if (mine) Color.Transparent else NodexaPalette.Tint,
                border = when {
                    selected -> BorderStroke(2.dp, NodexaPalette.Teal)
                    mine -> null
                    else -> BorderStroke(1.dp, NodexaPalette.TintStroke)
                },
                modifier = Modifier
                    .widthIn(max = 312.dp)
                    .combinedClickable(
                        onClick = {
                            if (selecting) onToggleSelect() else if (isMedia) onOpenMedia()
                        },
                        onDoubleClick = { if (!selecting) onReact("love") },
                        onLongClick = { if (selecting) onToggleSelect() else menuOpen = true },
                    ),
            ) {
                Box(
                    if (mine) {
                        Modifier.background(
                            if (message.kind == MessageKind.IMAGE || message.kind == MessageKind.VIDEO) thumbBrush(message, mine) else BubbleMine,
                            shape,
                        )
                    } else {
                        Modifier
                    },
                ) {
                    Column(Modifier.padding(horizontal = if (compact) 10.dp else 12.dp, vertical = if (compact) 6.dp else 9.dp)) {
                        if (showSender) {
                            val sender = message.senderName ?: message.senderId
                            if (!sender.isNullOrBlank()) {
                                Text(
                                    sender,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = senderColor(message.senderId ?: sender),
                                    modifier = Modifier.padding(bottom = 3.dp),
                                )
                            }
                        }
                        message.replyToText?.let { quoted ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp)
                                    .background(
                                        if (mine) Color.Black.copy(alpha = 0.18f) else NodexaPalette.Tint,
                                        RoundedCornerShape(8.dp),
                                    )
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    Modifier
                                        .width(2.5.dp)
                                        .height(26.dp)
                                        .background(
                                            if (mine) Color.White.copy(alpha = 0.7f) else NodexaPalette.Teal,
                                            RoundedCornerShape(2.dp),
                                        ),
                                )
                                Spacer(Modifier.width(7.dp))
                                Column {
                                    Text(
                                        "Reply",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (mine) Color.White.copy(alpha = 0.75f) else NodexaPalette.TextSoft,
                                    )
                                    Text(
                                        quoted,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (mine) Color.White.copy(alpha = 0.92f) else NodexaPalette.Text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        when (message.kind) {
                            MessageKind.TEXT -> {
                                val action = isActionMessage(message.text)
                                val body = if (action) actionMessageBody(message.text) else message.text
                                val long = body.length > LONG_MESSAGE_CHARS || body.count { it == '\n' } >= LONG_MESSAGE_LINES
                                var expanded by remember(message.id) { mutableStateOf(false) }
                                val baseStyle = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge
                                val linkColor = if (mine) Color.White.copy(alpha = 0.95f) else NodexaPalette.Teal
                                val toxColor = if (mine) Color.White else NodexaPalette.Violet
                                val greenColor = if (mine) Color(0xFF86EFAC) else if (NodexaPalette.isDark) Color(0xFF4ADE80) else Color(0xFF15803D)
                                val annotated = remember(body, mine, linkColor, toxColor, greenColor) {
                                    buildChatText(
                                        text = body,
                                        linkColor = linkColor,
                                        toxColor = toxColor,
                                        greenColor = greenColor,
                                        onToxLink = onToxLink,
                                    )
                                }
                                Text(
                                    text = annotated,
                                    style = if (action) baseStyle.copy(fontStyle = FontStyle.Italic) else baseStyle,
                                    color = when {
                                        action && mine -> Color.White.copy(alpha = 0.95f)
                                        action -> NodexaPalette.Teal
                                        mine -> Color.White
                                        else -> NodexaPalette.Text
                                    },
                                    maxLines = if (long && !expanded) LONG_MESSAGE_LINES else Int.MAX_VALUE,
                                    overflow = if (long && !expanded) TextOverflow.Ellipsis else TextOverflow.Clip,
                                )
                                if (long) {
                                    Text(
                                        text = if (expanded) "Show less" else "Show more",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (mine) Color.White.copy(alpha = 0.9f) else NodexaPalette.Teal,
                                        modifier = Modifier
                                            .padding(top = 4.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { expanded = !expanded }
                                            .padding(horizontal = 2.dp, vertical = 1.dp),
                                    )
                                }
                            }
                            MessageKind.IMAGE -> MediaBubble(message, mine, isVideo = false)
                            MessageKind.VIDEO -> MediaBubble(message, mine, isVideo = true)
                            MessageKind.VOICE -> VoiceBubble(message, mine)
                            MessageKind.SYSTEM -> Unit
                            MessageKind.FILE -> FileBubble(
                                message = message,
                                mine = mine,
                                transfer = transfer,
                                onCancel = onCancelTransfer,
                                onPause = onPauseTransfer,
                                onResume = onResumeTransfer,
                            )
                        }
                        message.reaction?.let { key ->
                            Spacer(Modifier.height(4.dp))
                            Row(
                                Modifier
                                    .align(Alignment.End)
                                    .background(
                                        if (mine) Color.White.copy(alpha = 0.16f) else NodexaPalette.TintStrong,
                                        RoundedCornerShape(50),
                                    )
                                    .padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    reactionIcon(key),
                                    contentDescription = reactionLabel(key),
                                    tint = if (mine) Color.White else NodexaPalette.Pink,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    reactionLabel(key),
                                    fontSize = 10.sp,
                                    color = if (mine) Color.White else NodexaPalette.TextSoft,
                                )
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Row(
                            Modifier.align(Alignment.End),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                formatClockTime(message.timestamp),
                                fontSize = 10.sp,
                                color = if (mine) Color.White.copy(alpha = 0.78f) else NodexaPalette.TextSoft,
                            )
                            if (mine) {
                                val statusTint = Color.White.copy(alpha = if (message.state == MessageState.READ) 1f else 0.78f)
                                when (message.state) {
                                    MessageState.SENDING -> {
                                        val transition = rememberInfiniteTransition(label = "sending")
                                        val pulse by transition.animateFloat(
                                            initialValue = 0.45f,
                                            targetValue = 1f,
                                            animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
                                            label = "sendingPulse",
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Icon(
                                                Icons.Rounded.Schedule,
                                                contentDescription = "Sending",
                                                tint = statusTint.copy(alpha = pulse),
                                                modifier = Modifier.size(12.dp),
                                            )
                                            Text(
                                                "Sending…",
                                                fontSize = 10.sp,
                                                color = statusTint.copy(alpha = pulse),
                                            )
                                        }
                                    }
                                    MessageState.SENT -> Icon(
                                        Icons.Rounded.Done,
                                        contentDescription = "Sent",
                                        tint = statusTint,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    MessageState.DELIVERED, MessageState.READ -> Icon(
                                        Icons.Rounded.DoneAll,
                                        contentDescription = if (message.state == MessageState.READ) "Read" else "Delivered",
                                        tint = statusTint,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    MessageState.FAILED -> Icon(
                                        Icons.Rounded.ErrorOutline,
                                        contentDescription = "Failed",
                                        tint = Color(0xFFFFE0E0),
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                Row(
                    Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ReactionKeys.forEach { key ->
                        val selected = message.reaction == key
                        GlassIconButton(
                            icon = reactionIcon(key),
                            contentDescription = reactionLabel(key),
                            onClick = {
                                menuOpen = false
                                onReact(key)
                            },
                            size = 36.dp,
                            iconSize = 18.dp,
                            tint = if (selected) NodexaPalette.Pink else NodexaPalette.TextSoft,
                            container = if (selected) NodexaPalette.Pink.copy(alpha = 0.16f) else NodexaPalette.Tint,
                        )
                    }
                }
                HairlineSpace()
                DropdownMenuItem(
                    text = { Text("Reply", style = MaterialTheme.typography.bodyMedium) },
                    leadingIcon = { Icon(Icons.Rounded.Reply, null, modifier = Modifier.size(19.dp)) },
                    onClick = {
                        menuOpen = false
                        onReply()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Select", style = MaterialTheme.typography.bodyMedium) },
                    leadingIcon = { Icon(Icons.Rounded.CheckBox, null, modifier = Modifier.size(19.dp)) },
                    onClick = {
                        menuOpen = false
                        onSelectMode()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Info", style = MaterialTheme.typography.bodyMedium) },
                    leadingIcon = { Icon(Icons.Rounded.Info, null, modifier = Modifier.size(19.dp)) },
                    onClick = {
                        menuOpen = false
                        infoOpen = true
                    },
                )
                if (message.kind == MessageKind.TEXT) {
                    DropdownMenuItem(
                        text = { Text("Copy", style = MaterialTheme.typography.bodyMedium) },
                        leadingIcon = { Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(19.dp)) },
                        onClick = {
                            menuOpen = false
                            onCopy()
                        },
                    )
                }
                DropdownMenuItem(
                    text = { Text("Delete", style = MaterialTheme.typography.bodyMedium, color = NodexaPalette.Red) },
                    leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = NodexaPalette.Red, modifier = Modifier.size(19.dp)) },
                    onClick = {
                        menuOpen = false
                        onDelete()
                    },
                )
            }
        }
    }
    if (infoOpen) {
        MessageInfoDialog(message, stripExif = stripExif) { infoOpen = false }
    }
}

@Composable
private fun MessageInfoDialog(message: ChatMessage, stripExif: Boolean = true, onDismiss: () -> Unit) {
    val dt = Instant.fromEpochMilliseconds(message.timestamp).toLocalDateTime(TimeZone.currentSystemDefault())
    val stamp = "${dt.date} ${dt.hour.toString().padStart(2, '0')}:${dt.minute.toString().padStart(2, '0')}"
    val stateLabel = when (message.state) {
        MessageState.SENDING -> "Sending"
        MessageState.SENT -> "Sent"
        MessageState.DELIVERED -> "Delivered"
        MessageState.READ -> "Read"
        MessageState.FAILED -> "Failed"
    }
    val kindLabel = when (message.kind) {
        MessageKind.TEXT -> "Text"
        MessageKind.IMAGE -> "Photo"
        MessageKind.VIDEO -> "Video"
        MessageKind.FILE -> "File"
        MessageKind.VOICE -> "Voice message"
        MessageKind.SYSTEM -> "Group event"
    }
    Dialog(onDismissRequest = onDismiss) {
        GlassCard(Modifier.width(320.dp).padding(8.dp), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                Text("Message info", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                InfoRow("From", if (message.sentByMe) "You" else "Friend")
                message.senderName?.let { InfoRow("Sender", it) }
                InfoRow("Type", kindLabel)
                InfoRow("Status", stateLabel)
                InfoRow("Time", stamp)
                message.attachmentName?.let { InfoRow("Attachment", it) }
                message.durationMs?.let { InfoRow("Duration", "${it / 1000}s") }
                message.replyToText?.let { InfoRow("Reply to", it) }
                message.reaction?.let { InfoRow("Reaction", reactionLabel(it)) }
                if (message.kind == MessageKind.IMAGE && message.sentByMe) {
                    InfoRow("Metadata", if (stripExif) "EXIF stripped" else "Original EXIF kept")
                }
                Spacer(Modifier.height(10.dp))
                GlassButton(text = "Close", modifier = Modifier.fillMaxWidth(), onClick = onDismiss)
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = NodexaPalette.TextDim,
            modifier = Modifier.width(84.dp),
        )
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            color = NodexaPalette.Text,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ForwardDialog(
    contacts: List<Contact>,
    excludeId: String,
    onDismiss: () -> Unit,
    onPick: (Contact) -> Unit,
) {
    val candidates = contacts
        .filter { !it.blocked && !it.archived && it.id != excludeId }
        .sortedBy { it.name.lowercase() }
    Dialog(onDismissRequest = onDismiss) {
        GlassCard(Modifier.width(320.dp).padding(8.dp), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                Text("Forward to", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                if (candidates.isEmpty()) {
                    Text(
                        "No other chats to forward to yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NodexaPalette.TextSoft,
                    )
                } else {
                    LazyColumn(
                        Modifier.heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(candidates, key = { it.id }) { target ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onPick(target) }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Avatar(
                                    name = target.name,
                                    status = if (target.isGroup) null else target.connectionStatus,
                                    sizeDp = 36.dp,
                                    isGroup = target.isGroup,
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    target.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                GlassButton(text = "Cancel", modifier = Modifier.fillMaxWidth(), onClick = onDismiss)
            }
        }
    }
}

private val ReactionKeys = listOf("love", "like", "laugh", "wow", "sad")

private fun reactionIcon(key: String): ImageVector = when (key) {
    "love" -> Icons.Rounded.Favorite
    "like" -> Icons.Rounded.ThumbUp
    "laugh" -> Icons.Rounded.SentimentVerySatisfied
    "wow" -> Icons.Rounded.LocalFireDepartment
    else -> Icons.Rounded.SentimentDissatisfied
}

private fun reactionLabel(key: String): String = when (key) {
    "love" -> "Love"
    "like" -> "Like"
    "laugh" -> "Laugh"
    "wow" -> "Wow"
    else -> "Sad"
}

@Composable
private fun HairlineSpace() {
    Box(Modifier.fillMaxWidth().padding(vertical = 4.dp).height(1.dp).background(NodexaPalette.Hairline))
}

@Composable
private fun MediaBubble(message: ChatMessage, mine: Boolean, isVideo: Boolean) {
    Box(
        Modifier
            .width(210.dp)
            .height(132.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(thumbBrush(message, mine)),
        contentAlignment = Alignment.Center,
    ) {
        if (!isVideo) {
            LocalMediaImage(
                key = message.attachmentName,
                modifier = Modifier.matchParentSize(),
                contentDescription = "Open photo",
            ) {
                Icon(
                    Icons.Rounded.Image,
                    contentDescription = "Open photo",
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(34.dp),
                )
            }
        }
        if (isVideo) {
            Box(
                Modifier.size(44.dp).background(Color.Black.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.PlayArrow,
                    contentDescription = "Play video",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
        Row(
            Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
                .background(Color.Black.copy(alpha = 0.38f), RoundedCornerShape(50))
                .padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (isVideo) {
                Icon(Icons.Rounded.Videocam, null, tint = Color.White, modifier = Modifier.size(11.dp))
                Text(
                    formatDurationSeconds(((message.durationMs ?: 0L) / 1000).toInt()),
                    fontSize = 10.sp,
                    color = Color.White,
                )
            } else {
                Text(
                    message.attachmentName ?: "Photo",
                    fontSize = 10.sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun VoiceBubble(message: ChatMessage, mine: Boolean) {
    val duration = message.durationMs ?: 0L
    var playing by remember { mutableStateOf(false) }
    var playedMs by remember { mutableLongStateOf(0L) }

    DisposableEffect(message.id) {
        onDispose { com.bvmdebu.nodexa.app.platform.stopLocalAudio() }
    }

    LaunchedEffect(playing) {
        if (playing) {
            while (playedMs < duration) {
                delay(150)
                playedMs = (playedMs + 150).coerceAtMost(duration)
            }
            com.bvmdebu.nodexa.app.platform.stopLocalAudio()
            playing = false
        }
    }

    val progress = if (duration > 0) (playedMs.toFloat() / duration).coerceIn(0f, 1f) else 0f
    val bars = listOf(8, 14, 10, 18, 12, 20, 9, 15, 11, 17, 8, 13, 19, 10, 14, 7, 16, 9)
    val subtle = if (mine) Color.White.copy(alpha = 0.78f) else NodexaPalette.TextSoft
    val accent = if (mine) Color.White else NodexaPalette.Teal

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (mine) Color.White.copy(alpha = 0.20f) else NodexaPalette.TintStrong)
                .clickable {
                    if (playing) {
                        stopLocalAudio()
                        playing = false
                    } else {
                        if (duration > 0 && playedMs >= duration) playedMs = 0L
                        message.attachmentName?.takeIf { it.isNotBlank() }?.let { key ->
                            playLocalAudio(key)
                        }
                        playing = duration > 0
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (playing) "Pause" else "Play",
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.5.dp)) {
            bars.forEachIndexed { index, height ->
                val lit = index.toFloat() / bars.size <= progress
                Box(
                    Modifier
                        .width(2.5.dp)
                        .height(height.dp)
                        .background(
                            if (lit) accent else if (mine) Color.White.copy(alpha = 0.35f) else NodexaPalette.TintStrokeStrong,
                            RoundedCornerShape(2.dp),
                        ),
                )
            }
        }
        Text(
            formatDurationSeconds(((duration / 1000).toInt()).coerceAtLeast(0)),
            fontSize = 11.sp,
            color = subtle,
        )
    }
}

@Composable
private fun FileBubble(
    message: ChatMessage,
    mine: Boolean,
    transfer: FileTransfer?,
    onCancel: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
) {
    val active = transfer != null && transfer.state in listOf(FileTransferState.PENDING, FileTransferState.ACTIVE)
    val paused = transfer?.state == FileTransferState.PAUSED
    val titleColor = if (mine) Color.White else NodexaPalette.Text
    val subtitleColor = if (mine) Color.White.copy(alpha = 0.78f) else NodexaPalette.TextSoft
    val accent = if (mine) Color.White else NodexaPalette.Teal
    val actionContainer = if (mine) Color.White.copy(alpha = 0.16f) else NodexaPalette.TintStrong

    var lastSampleAt by remember(transfer?.id) { mutableLongStateOf(0L) }
    var lastSampleBytes by remember(transfer?.id) { mutableLongStateOf(0L) }
    var speedBps by remember(transfer?.id) { mutableLongStateOf(0L) }
    LaunchedEffect(transfer?.id, transfer?.progressBytes, transfer?.state) {
        val now = Clock.System.now().toEpochMilliseconds()
        val t = transfer
        if (t == null || t.state != FileTransferState.ACTIVE) {
            speedBps = 0L
            lastSampleAt = now
            lastSampleBytes = t?.progressBytes ?: 0L
            return@LaunchedEffect
        }
        if (lastSampleAt == 0L) {
            lastSampleAt = now
            lastSampleBytes = t.progressBytes
            return@LaunchedEffect
        }
        val elapsed = now - lastSampleAt
        val delta = t.progressBytes - lastSampleBytes
        if (elapsed >= 120L && delta > 0L) {
            speedBps = (delta * 1000L) / elapsed
            lastSampleAt = now
            lastSampleBytes = t.progressBytes
        }
    }
    val stats = transfer?.let { transferStats(it.progressBytes, it.sizeBytes, speedBps) }
    val rate = stats?.let { s ->
        val speed = s.bytesPerSecond
        val eta = s.etaSeconds
        when {
            speed <= 0L -> ""
            eta != null -> " · ${formatBytes(speed)}/s · ${formatEta(eta)} left"
            else -> " · ${formatBytes(speed)}/s"
        }
    }.orEmpty()

    Column(Modifier.width(232.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(40.dp)
                    .background(
                        if (mine) Color.White.copy(alpha = 0.18f) else NodexaPalette.TintStrong,
                        RoundedCornerShape(12.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.InsertDriveFile,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    message.attachmentName ?: "file",
                    style = MaterialTheme.typography.titleSmall,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    when {
                        active && transfer != null ->
                            "${formatBytes(transfer.progressBytes)} / ${formatBytes(transfer.sizeBytes)}$rate"
                        paused && transfer != null ->
                            "Paused · ${formatBytes(transfer.progressBytes)} / ${formatBytes(transfer.sizeBytes)}"
                        transfer?.state == FileTransferState.CANCELLED -> "Cancelled"
                        transfer?.state == FileTransferState.DONE -> "Sent · ${formatBytes(transfer.sizeBytes)}"
                        else -> "Shared file"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = subtitleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            when {
                active -> {
                    GlassIconButton(
                        Icons.Rounded.Pause,
                        "Pause transfer",
                        onPause,
                        size = 26.dp,
                        iconSize = 14.dp,
                        tint = accent,
                        container = actionContainer,
                        border = Color.Transparent,
                    )
                    Spacer(Modifier.width(4.dp))
                    GlassIconButton(
                        Icons.Rounded.Close,
                        "Cancel transfer",
                        onCancel,
                        size = 26.dp,
                        iconSize = 14.dp,
                        tint = accent,
                        container = actionContainer,
                        border = Color.Transparent,
                    )
                }
                paused -> {
                    GlassIconButton(
                        Icons.Rounded.PlayArrow,
                        "Resume transfer",
                        onResume,
                        size = 26.dp,
                        iconSize = 14.dp,
                        tint = accent,
                        container = actionContainer,
                        border = Color.Transparent,
                    )
                    Spacer(Modifier.width(4.dp))
                    GlassIconButton(
                        Icons.Rounded.Close,
                        "Cancel transfer",
                        onCancel,
                        size = 26.dp,
                        iconSize = 14.dp,
                        tint = accent,
                        container = actionContainer,
                        border = Color.Transparent,
                    )
                }
                transfer?.state == FileTransferState.DONE -> Icon(
                    Icons.Rounded.DoneAll,
                    contentDescription = "Transfer complete",
                    tint = accent,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        if (transfer != null && (active || paused)) {
            Spacer(Modifier.height(8.dp))
            val progress = if (transfer.sizeBytes > 0) {
                (transfer.progressBytes.toFloat() / transfer.sizeBytes).coerceIn(0f, 1f)
            } else {
                0f
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(50)),
                color = accent,
                trackColor = if (mine) Color.White.copy(alpha = 0.22f) else NodexaPalette.TintStrong,
            )
        }
    }
}

@Composable
private fun MediaViewer(message: ChatMessage, onClose: () -> Unit, onAction: (String) -> Unit = {}) {
    val isVideo = message.kind == MessageKind.VIDEO
    Box(
        Modifier.fillMaxSize().background(Color(0xF2070B14)).clickable(onClick = onClose),
    ) {
        GlassIconButton(
            Icons.Rounded.Close,
            "Close",
            onClose,
            modifier = Modifier.align(Alignment.TopEnd).padding(16.dp),
            tint = Color.White,
            container = Color.White.copy(alpha = 0.14f),
            border = Color.White.copy(alpha = 0.22f),
        )
        Column(
            Modifier.align(Alignment.Center).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .width(300.dp)
                    .height(400.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(thumbBrush(message, true)),
                contentAlignment = Alignment.Center,
            ) {
                if (!isVideo) {
                    LocalMediaImage(
                        key = message.attachmentName,
                        modifier = Modifier.fillMaxSize(),
                        contentDescription = message.attachmentName,
                    ) {
                        Icon(
                            Icons.Rounded.Image,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(64.dp),
                        )
                    }
                }
                if (isVideo) {
                    Box(
                        Modifier.size(72.dp).background(Color.Black.copy(alpha = 0.35f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.PlayArrow,
                            contentDescription = "Play video",
                            tint = Color.White,
                            modifier = Modifier.size(42.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                message.attachmentName ?: if (isVideo) "Video" else "Photo",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
            )
            if (isVideo) {
                Spacer(Modifier.height(4.dp))
                Text(
                    formatDurationSeconds(((message.durationMs ?: 0L) / 1000).toInt()),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.75f),
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(22.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MediaActionButton(Icons.Rounded.Download, "Save") { onAction("save") }
                MediaActionButton(Icons.Rounded.Share, "Share") { onAction("share") }
                MediaActionButton(Icons.Rounded.OpenInNew, "Open") { onAction("open") }
            }
        }
    }
}

@Composable
private fun MediaActionButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        GlassIconButton(
            icon,
            label,
            onClick,
            size = 44.dp,
            iconSize = 20.dp,
            tint = Color.White,
            container = Color.White.copy(alpha = 0.14f),
            border = Color.White.copy(alpha = 0.22f),
        )
        Spacer(Modifier.height(5.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
    }
}

@Composable
private fun ExportDialog(
    contactName: String,
    messages: List<ChatMessage>,
    onDismiss: () -> Unit,
) {
    var format by remember { mutableStateOf("Text") }
    var copied by remember(format) { mutableStateOf(false) }
    val encoded = remember(format, messages) {
        if (format == "JSON") exportChatAsJson(contactName, messages) else exportChatAsText(contactName, messages)
    }
    val clipboard = LocalClipboardManager.current
    Dialog(onDismissRequest = onDismiss) {
        GlassCard(Modifier.width(340.dp).padding(8.dp), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                Text("Export chat", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(3.dp))
                Text(
                    "${messages.size} message${if (messages.size == 1) "" else "s"} with $contactName",
                    style = MaterialTheme.typography.bodySmall,
                    color = NodexaPalette.TextSoft,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf("Text", "JSON").forEach { option ->
                        GlassChip(
                            text = option,
                            selected = format == option,
                            tint = NodexaPalette.Teal,
                            onClick = { format = option },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 230.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(NodexaPalette.Tint)
                        .border(1.dp, NodexaPalette.TintStroke, RoundedCornerShape(12.dp))
                        .padding(10.dp),
                ) {
                    Text(
                        encoded.take(1600),
                        style = MaterialTheme.typography.labelSmall,
                        color = NodexaPalette.TextSoft,
                        maxLines = 24,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(12.dp))
                GlassButton(
                    text = if (copied) "Copied to clipboard" else "Copy ${format.lowercase()} export",
                    onClick = {
                        clipboard.setText(AnnotatedString(encoded))
                        copied = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    icon = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                )
                Spacer(Modifier.height(7.dp))
                GlassButton(
                    text = "Close",
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    container = Color.Transparent,
                )
            }
        }
    }
}

@Composable
private fun TypingDots() {
    val transition = rememberInfiniteTransition(label = "typing")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        repeat(3) { index ->
            val alpha by transition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(450, delayMillis = index * 140),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "dot$index",
            )
            Box(Modifier.size(5.dp).alpha(alpha).background(NodexaPalette.Teal, CircleShape))
        }
        Spacer(Modifier.width(4.dp))
        Text("typing", style = MaterialTheme.typography.bodySmall, color = NodexaPalette.Teal)
    }
}


/** One chronological entry in the chat list (a message or an inline call event). */
private data class ChatTimelineEntry(
    val timestamp: Long,
    val message: ChatMessage? = null,
    val call: CallRecord? = null,
)

private data class TimelineRow(
    val timestamp: Long,
    val entry: ChatTimelineEntry,
    val showHeader: Boolean,
)

@Composable
private fun CallEventRow(record: CallRecord) {
    val missed = !record.answered && !record.outgoing
    val label = when {
        missed -> "Missed call"
        !record.answered -> if (record.outgoing) "No answer" else "Missed call"
        record.video -> "Video call"
        else -> "Voice call"
    }
    val icon = when {
        record.video -> Icons.Rounded.Videocam
        missed -> Icons.Rounded.CallMissed
        !record.answered -> Icons.Rounded.CallMade
        else -> Icons.Rounded.Call
    }
    val detail = if (record.answered && record.durationSeconds > 0) {
        "$label · ${formatDurationSeconds(record.durationSeconds)}"
    } else {
        label
    }
    Row(
        Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.Center,
    ) {
        Row(
            Modifier
                .background(NodexaPalette.Tint, RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (missed) NodexaPalette.Red else NodexaPalette.TextSoft,
                modifier = Modifier.size(13.dp),
            )
            Text(
                detail,
                style = MaterialTheme.typography.labelSmall,
                color = if (missed) NodexaPalette.Red else NodexaPalette.TextSoft,
            )
        }
    }
}
