package com.bvmdebu.nodexa.app.ui

import kotlin.math.roundToInt
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.CallMade
import androidx.compose.material.icons.rounded.CallMissed
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.sp
import com.bvmdebu.nodexa.app.Screen
import com.bvmdebu.nodexa.app.theme.NodexaPalette
import com.bvmdebu.nodexa.app.ui.components.Avatar
import com.bvmdebu.nodexa.app.ui.components.EmptyState
import com.bvmdebu.nodexa.app.ui.components.GlassCard
import com.bvmdebu.nodexa.app.ui.components.GlassIconButton
import com.bvmdebu.nodexa.app.ui.components.IconTile
import com.bvmdebu.nodexa.app.ui.components.GradientCircleButton
import com.bvmdebu.nodexa.app.ui.components.Hairline
import com.bvmdebu.nodexa.app.ui.components.SearchField
import com.bvmdebu.nodexa.app.ui.components.SectionHeader
import com.bvmdebu.nodexa.app.ui.components.StatusPill
import com.bvmdebu.nodexa.app.ui.components.UnreadBadge
import com.bvmdebu.nodexa.app.ui.components.formatRelativeTime
import com.bvmdebu.nodexa.app.ui.components.statusColor
import com.bvmdebu.nodexa.app.ui.components.statusLabel
import com.bvmdebu.nodexa.core.model.CallRecord
import com.bvmdebu.nodexa.core.model.ChatMessage
import com.bvmdebu.nodexa.core.model.FriendRequest
import com.bvmdebu.nodexa.core.model.GroupInvite
import com.bvmdebu.nodexa.core.model.Contact
import com.bvmdebu.nodexa.core.model.MessageKind
import com.bvmdebu.nodexa.core.model.actionMessageBody
import com.bvmdebu.nodexa.core.model.displayName
import com.bvmdebu.nodexa.core.model.isActionMessage
import com.bvmdebu.nodexa.core.store.decodeChatDrafts
import com.bvmdebu.nodexa.core.store.decodeChatSeenMarks
import com.bvmdebu.nodexa.core.tox.ToxClient
import kotlinx.datetime.Clock
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsScreen(
    client: ToxClient,
    onOpenChat: (String) -> Unit,
    onNavigate: (Screen) -> Unit,
) {
    val contacts by client.contacts.collectAsState()
    val requests by client.friendRequests.collectAsState()
    val invites by client.groupInvites.collectAsState()
    val connection by client.connectionStatus.collectAsState()
    val unread by client.unreadCounts.collectAsState()
    val messages by client.messages.collectAsState()
    val callLog by client.callLog.collectAsState()
    val myName by client.myName.collectAsState()
    val myAbout by client.myAbout.collectAsState()
    val settings by client.settings.collectAsState()
    val profiles by client.profiles.collectAsState()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    var profilesExpanded by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var query by remember { mutableStateOf("") }

    // Android back closes the drawer before leaving Home.
    PlatformBackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    val requestCount = requests.size
    val inviteCount = invites.size
    val totalUnread = unread.values.sum()
    val compact = settings.compactChatList

    // Unified Recents feed: upcoming friend/group requests, recent messages
    // from chats and groups, and call events, newest first. Seen marks are
    // persisted in settings so dismissed entries stay cleared across restarts.
    val clearAllAt = settings.recentsClearAllAt
    val chatSeen = decodeChatSeenMarks(settings.recentsChatSeen)
    val requestsSeenAt = maxOf(clearAllAt, settings.recentsRequestsSeenAt)
    val callsSeenAt = maxOf(clearAllAt, settings.recentsCallsSeenAt)
    val recentItems: List<HomeRecent> = run {
        val q = query.trim()
        fun match(text: String) = q.isEmpty() || text.contains(q, ignoreCase = true)
        val items = mutableListOf<HomeRecent>()
        requests.forEach { r ->
            if (r.timestamp > requestsSeenAt && match("friend request ${r.message}")) {
                items += HomeRecent.FriendRequestItem(r)
            }
        }
        invites.forEach { i ->
            if (i.timestamp > requestsSeenAt && match("group invite ${i.groupName} ${i.inviterName}")) {
                items += HomeRecent.GroupInviteItem(i)
            }
        }
        contacts.filter { !it.blocked && !it.archived }.forEach { c ->
            val last = messages[c.id]?.lastOrNull()
            val seen = maxOf(clearAllAt, chatSeen[c.id] ?: 0L)
            if (last != null && last.timestamp > seen && (match(c.name) || match(last.text))) {
                items += HomeRecent.MessageItem(c, last)
            }
        }
        callLog.forEach { rec ->
            val contact = contacts.firstOrNull { it.id == rec.contactId }
            val label = callRecordLabel(rec)
            if (rec.timestamp > callsSeenAt && (match(label) || match(contact?.name ?: ""))) {
                items += HomeRecent.CallItem(rec, contact)
            }
        }
        items.sortedWith(compareByDescending<HomeRecent> { it.timestamp }.thenBy { it.rank })
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = NodexaPalette.SurfaceHigh,
                drawerContentColor = NodexaPalette.Text,
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 20.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(myName, null, sizeDp = 48.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(myName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                myAbout.ifBlank { "On Nodexa" },
                                style = MaterialTheme.typography.bodySmall,
                                color = NodexaPalette.TextSoft,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    StatusPill(connection)
                    Spacer(Modifier.height(14.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { profilesExpanded = !profilesExpanded }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = NodexaPalette.TextSoft, modifier = Modifier.size(18.dp))
                        Text("Switch profile", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        Icon(
                            if (profilesExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = NodexaPalette.TextDim,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    if (profilesExpanded) {
                        val others = profiles.filter { it.id != settings.activeProfileId }
                        if (others.isEmpty()) {
                            Text(
                                "No other profiles yet",
                                style = MaterialTheme.typography.bodySmall,
                                color = NodexaPalette.TextDim,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            )
                        } else {
                            others.forEach { profile ->
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            scope.launch {
                                                client.switchProfile(profile.id)
                                                drawerState.close()
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                                ) {
                                    Avatar(profile.name, null, sizeDp = 30.dp, avatarKey = profile.avatarKey.ifEmpty { null })
                                    Text(
                                        profile.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { closeAndGo(scope, drawerState) { onNavigate(Screen.Profile) } }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = NodexaPalette.TextSoft, modifier = Modifier.size(18.dp))
                        Text("Manage profiles", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    Hairline()
                    Spacer(Modifier.height(8.dp))
                }
                DrawerItem("New conference", Icons.Rounded.Videocam) {
                    closeAndGo(scope, drawerState) { onNavigate(Screen.NewConference) }
                }
                DrawerItem("Blocked", Icons.Rounded.Block) {
                    closeAndGo(scope, drawerState) { onNavigate(Screen.Blocked) }
                }
                Spacer(Modifier.height(8.dp))
                Box(Modifier.padding(horizontal = 18.dp)) { Hairline() }
                Spacer(Modifier.height(8.dp))
                DrawerItem("Reconnect now", Icons.Rounded.Refresh) {
                    scope.launch {
                        client.refreshCommunityNodes()
                        client.reconnect()
                        drawerState.close()
                    }
                }
                DrawerItem("Settings", Icons.Rounded.Settings) {
                    closeAndGo(scope, drawerState) { onNavigate(Screen.Settings) }
                }
                DrawerItem("Backup & restore", Icons.Rounded.CloudUpload) {
                    closeAndGo(scope, drawerState) { onNavigate(Screen.Backup) }
                }
                DrawerItem("About", Icons.Rounded.Info) {
                    closeAndGo(scope, drawerState) { onNavigate(Screen.About) }
                }
            }
        },
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    navigationIcon = {
                        Box(
                            Modifier
                                .padding(start = 10.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { scope.launch { drawerState.open() } }
                                .padding(4.dp),
                        ) {
                            Avatar(myName, null, sizeDp = 38.dp)
                        }
                    },
                    title = {
                        Column(Modifier.clickable { scope.launch { drawerState.open() } }) {
                            Text("Nodexa", style = MaterialTheme.typography.titleLarge)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Box(Modifier.size(7.dp).background(statusColor(connection), CircleShape))
                                Text(
                                    statusLabel(connection),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NodexaPalette.TextSoft,
                                )
                            }
                        }
                    },
                )
            },
            floatingActionButton = {
                GradientCircleButton(
                    icon = Icons.Rounded.PersonAdd,
                    contentDescription = "Add friend",
                    onClick = { onNavigate(Screen.AddFriend) },
                    size = 58.dp,
                )
            },
            bottomBar = {
                NodexaBottomBar(
                    selected = "home",
                    showSocial = !settings.disableSocialHub,
                    onNavigate = onNavigate,
                    onReselect = { scope.launch { listState.animateScrollToItem(0) } },
                )
            },
        ) { padding ->
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 10.dp),
            ) {
                item {
                    SearchField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = "Search recents",
                    )
                }
                item {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        QuickTile(
                            Icons.Rounded.PersonAdd,
                            "Requests",
                            NodexaPalette.Teal,
                            Modifier.weight(1f),
                            badge = requestCount + inviteCount,
                        ) {
                            onNavigate(Screen.Requests)
                        }
                        QuickTile(Icons.Rounded.Groups, "Groups", NodexaPalette.Violet, Modifier.weight(1f)) {
                            onNavigate(Screen.Groups)
                        }
                        QuickTile(Icons.Rounded.ChatBubble, "Chats", NodexaPalette.Sky, Modifier.weight(1f)) {
                            onNavigate(Screen.Chats)
                        }
                        QuickTile(Icons.Rounded.Archive, "Archived", NodexaPalette.Amber, Modifier.weight(1f)) {
                            onNavigate(Screen.Archive)
                        }
                    }
                }
                item {
                    SectionHeader(
                        text = if (query.isBlank()) "Recents" else "Results",
                        modifier = Modifier.padding(top = 8.dp),
                        trailing = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (totalUnread > 0) {
                                    Text(
                                        "$totalUnread unread",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NodexaPalette.Teal,
                                    )
                                }
                                if (recentItems.isNotEmpty()) {
                                    Text(
                                        "Clear all",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NodexaPalette.TextSoft,
                                        modifier = Modifier.clickable {
                                            val now = Clock.System.now().toEpochMilliseconds()
                                            scope.launch {
                                                client.saveSettings(client.settings.value.copy(recentsClearAllAt = now))
                                            }
                                        },
                                    )
                                }
                            }
                        },
                    )
                }
                if (recentItems.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(top = 48.dp), contentAlignment = Alignment.Center) {
                            EmptyState(
                                title = if (query.isBlank()) "Nothing recent yet" else "No matches for \"$query\"",
                                subtitle = if (query.isBlank()) "New messages, calls and requests will show up here."
                                else "Try a different name or keyword.",
                                icon = Icons.Rounded.History,
                            )
                        }
                    }
                } else {
                    items(
                        recentItems,
                        key = { item ->
                            when (item) {
                                is HomeRecent.FriendRequestItem -> "req-${item.request.id}"
                                is HomeRecent.GroupInviteItem -> "inv-${item.invite.id}"
                                is HomeRecent.MessageItem -> "msg-${item.contact.id}"
                                is HomeRecent.CallItem -> "call-${item.record.id}"
                            }
                        },
                    ) { item ->
                        when (item) {
                            is HomeRecent.FriendRequestItem -> RecentRequestRow(item.request) {
                                onNavigate(Screen.Requests)
                            }
                            is HomeRecent.GroupInviteItem -> RecentInviteRow(item.invite) {
                                onNavigate(Screen.Requests)
                            }
                            is HomeRecent.MessageItem -> SwipeChatRow(
                                contact = item.contact,
                                last = item.last,
                                unreadCount = unread[item.contact.id] ?: 0,
                                compact = compact,
                                draft = decodeChatDrafts(settings.chatDrafts)[item.contact.id],
                                onOpenChat = { onOpenChat(item.contact.id) },
                                onPin = {
                                    scope.launch {
                                        client.setPinned(item.contact.id, !item.contact.pinned)
                                    }
                                },
                                onArchive = {
                                    scope.launch { client.archiveContact(item.contact.id) }
                                },
                            )
                            is HomeRecent.CallItem -> RecentCallRow(item.record, item.contact) {
                                onNavigate(Screen.Recents)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Items of the unified Home "Recents" feed. */
private sealed interface HomeRecent {
    val timestamp: Long
    val rank: Int get() = 0

    data class FriendRequestItem(val request: FriendRequest) : HomeRecent {
        override val timestamp: Long get() = request.timestamp
    }

    data class GroupInviteItem(val invite: GroupInvite) : HomeRecent {
        override val timestamp: Long get() = invite.timestamp
    }

    data class MessageItem(val contact: Contact, val last: ChatMessage) : HomeRecent {
        override val timestamp: Long get() = last.timestamp
        override val rank: Int get() = 1
    }

    data class CallItem(val record: CallRecord, val contact: Contact?) : HomeRecent {
        override val timestamp: Long get() = record.timestamp
        override val rank: Int get() = 2
    }
}

private fun callRecordLabel(record: CallRecord): String = when {
    record.conference -> "Conference call"
    !record.answered -> if (record.outgoing) "No answer" else "Missed call"
    record.video -> "Video call"
    else -> "Voice call"
}

@Composable
private fun RecentRequestRow(request: FriendRequest, onClick: () -> Unit) {
    GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTile(Icons.Rounded.PersonAdd, NodexaPalette.TextSoft, size = 40.dp, corner = 13.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Friend request",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    request.message.ifBlank { "Tap to review" },
                    style = MaterialTheme.typography.bodySmall,
                    color = NodexaPalette.TextSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                formatRelativeTime(request.timestamp),
                style = MaterialTheme.typography.labelSmall,
                color = NodexaPalette.TextDim,
            )
        }
    }
}

@Composable
private fun RecentInviteRow(invite: GroupInvite, onClick: () -> Unit) {
    GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTile(Icons.Rounded.Groups, NodexaPalette.TextSoft, size = 40.dp, corner = 13.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Group invite · ${invite.groupName}",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "Invited by ${invite.inviterName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = NodexaPalette.TextSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                formatRelativeTime(invite.timestamp),
                style = MaterialTheme.typography.labelSmall,
                color = NodexaPalette.TextDim,
            )
        }
    }
}

@Composable
private fun RecentCallRow(record: CallRecord, contact: Contact?, onClick: () -> Unit) {
    val missed = !record.answered && !record.outgoing
    val icon = when {
        record.conference || record.video -> Icons.Rounded.Videocam
        missed -> Icons.Rounded.CallMissed
        !record.answered -> Icons.Rounded.CallMade
        else -> Icons.Rounded.Call
    }
    GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTile(icon, NodexaPalette.TextSoft, size = 40.dp, corner = 13.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    contact?.name ?: "Unknown",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    callRecordLabel(record),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (missed) NodexaPalette.Red else NodexaPalette.TextSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                formatRelativeTime(record.timestamp),
                style = MaterialTheme.typography.labelSmall,
                color = NodexaPalette.TextDim,
            )
        }
    }
}

private fun closeAndGo(scope: kotlinx.coroutines.CoroutineScope, state: androidx.compose.material3.DrawerState, go: () -> Unit) {
    scope.launch { state.close() }
    go()
}

@Composable
private fun QuickTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
    badge: Int = 0,
    onClick: () -> Unit,
) {
    val accent = NodexaPalette.Teal
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 900f),
        label = "quickTile",
    )
    GlassCard(modifier, shape = RoundedCornerShape(16.dp)) {
        Column(
            Modifier
                .fillMaxWidth()
                .scale(scale)
                .clickable(interactionSource = interaction, indication = null, onClick = onClick)
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box {
                Box(
                    Modifier
                        .size(40.dp)
                        .background(
                            Brush.linearGradient(
                                listOf(accent.copy(alpha = 0.18f), accent.copy(alpha = 0.08f)),
                            ),
                            RoundedCornerShape(12.dp),
                        )
                        .border(1.dp, accent.copy(alpha = 0.22f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                }
                if (badge > 0) {
                    UnreadBadge(badge, Modifier.align(Alignment.TopEnd).offset(x = 7.dp, y = (-5).dp))
                }
            }
            Spacer(Modifier.height(7.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = NodexaPalette.TextSoft)
        }
    }
}

/**
 * Swipe gestures for a conversation row:
 *  - swipe right past the threshold toggles Pin
 *  - swipe left past the threshold archives the chat
 * The row springs back to rest afterwards.
 */
@Composable
fun SwipeChatRow(
    contact: Contact,
    last: ChatMessage?,
    unreadCount: Int,
    compact: Boolean,
    draft: String? = null,
    onOpenChat: () -> Unit,
    onPin: () -> Unit,
    onArchive: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val offset = remember(contact.id) { Animatable(0f) }
    val density = LocalDensity.current
    val revealPx = with(density) { 104.dp.toPx() }
    val thresholdPx = with(density) { 56.dp.toPx() }
    val drag = rememberDraggableState { delta ->
        scope.launch {
            offset.snapTo((offset.value + delta).coerceIn(-revealPx, revealPx))
        }
    }
    val shape = RoundedCornerShape(18.dp)
    Box(Modifier.fillMaxWidth().clip(shape)) {
        // Revealed hint layer (pin on the left, archive on the right).
        Row(
            Modifier
                .matchParentSize()
                .background(
                    if (offset.value >= 0f) NodexaPalette.Teal.copy(alpha = 0.16f)
                    else NodexaPalette.Amber.copy(alpha = 0.18f),
                )
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.alpha(if (offset.value > 0f) (offset.value / thresholdPx).coerceIn(0f, 1f) else 0f),
            ) {
                Icon(
                    Icons.Rounded.PushPin,
                    contentDescription = null,
                    tint = NodexaPalette.Teal,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    if (contact.pinned) "Unpin" else "Pin",
                    style = MaterialTheme.typography.labelSmall,
                    color = NodexaPalette.Teal,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.alpha(if (offset.value < 0f) (-offset.value / thresholdPx).coerceIn(0f, 1f) else 0f),
            ) {
                Text(
                    "Archive",
                    style = MaterialTheme.typography.labelSmall,
                    color = NodexaPalette.Amber,
                )
                Icon(
                    Icons.Rounded.Archive,
                    contentDescription = null,
                    tint = NodexaPalette.Amber,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Box(
            Modifier
                .offset { IntOffset(offset.value.roundToInt(), 0) }
                .draggable(
                    state = drag,
                    orientation = Orientation.Horizontal,
                    onDragStopped = {
                        val value = offset.value
                        if (value > thresholdPx) onPin()
                        else if (value < -thresholdPx) onArchive()
                        offset.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = 500f))
                    },
                ),
        ) {
            ChatRow(
                contact = contact,
                last = last,
                unreadCount = unreadCount,
                compact = compact,
                draft = draft,
                onClick = onOpenChat,
            )
        }
    }
}

@Composable
fun ChatRow(
    contact: Contact,
    last: ChatMessage?,
    unreadCount: Int,
    compact: Boolean,
    draft: String? = null,
    onClick: () -> Unit,
) {
    val preview = if (!draft.isNullOrBlank()) {
        "Draft: ${draft.lineSequence().joinToString(" ")}"
    } else {
        when {
            last == null -> "Start the conversation"
            last.kind == MessageKind.IMAGE -> "Photo"
            last.kind == MessageKind.VIDEO -> "Video"
            last.kind == MessageKind.FILE -> "File · ${last.attachmentName ?: "attachment"}"
            last.kind == MessageKind.VOICE -> "Voice message · ${((last.durationMs ?: 0L) / 1000)}s"
            last.kind == MessageKind.SYSTEM -> last.text
            isActionMessage(last.text) -> {
                val body = actionMessageBody(last.text)
                if (last.sentByMe) "You $body" else body
            }
            last.senderName != null -> "${last.senderName}: ${last.text}"
            else -> (if (last.sentByMe) "You: " else "") + last.text
        }
    }
    val isDraft = !draft.isNullOrBlank()
    GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = if (compact) 8.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(
                name = contact.displayName,
                status = if (contact.isGroup) null else contact.connectionStatus,
                sizeDp = if (compact) 40.dp else 48.dp,
                isGroup = contact.isGroup,
                avatarKey = contact.avatarKey,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        contact.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (contact.favorite) {
                        Spacer(Modifier.width(5.dp))
                        Icon(
                            Icons.Rounded.Star,
                            contentDescription = "Favorite",
                            tint = NodexaPalette.Amber,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                    if (contact.pinned) {
                        Spacer(Modifier.width(5.dp))
                        Icon(
                            Icons.Rounded.PushPin,
                            contentDescription = "Pinned",
                            tint = NodexaPalette.TextDim,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                    if (contact.muted) {
                        Spacer(Modifier.width(5.dp))
                        Icon(
                            Icons.Rounded.NotificationsOff,
                            contentDescription = "Muted",
                            tint = NodexaPalette.TextDim,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    if (last != null) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            formatRelativeTime(last.timestamp),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (unreadCount > 0) NodexaPalette.Teal else NodexaPalette.TextDim,
                        )
                    }
                }
                if (!compact) {
                    Spacer(Modifier.height(3.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        preview,
                        style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodySmall,
                        color = when {
                            isDraft -> NodexaPalette.Teal
                            unreadCount > 0 -> NodexaPalette.Text
                            else -> NodexaPalette.TextSoft
                        },
                        fontWeight = if (unreadCount > 0 || isDraft) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (unreadCount > 0) {
                        Spacer(Modifier.width(8.dp))
                        UnreadBadge(unreadCount)
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerItem(
    label: String,
    icon: ImageVector,
    badge: Int = 0,
    onClick: () -> Unit,
) {
    NavigationDrawerItem(
        label = { Text(label, style = MaterialTheme.typography.titleSmall) },
        selected = false,
        icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp)) },
        badge = if (badge > 0) ({ UnreadBadge(badge) }) else null,
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = NavigationDrawerItemDefaults.colors(
            unselectedContainerColor = Color.Transparent,
            unselectedTextColor = NodexaPalette.Text,
            unselectedIconColor = NodexaPalette.TextSoft,
        ),
        modifier = Modifier.padding(horizontal = 12.dp),
    )
}
