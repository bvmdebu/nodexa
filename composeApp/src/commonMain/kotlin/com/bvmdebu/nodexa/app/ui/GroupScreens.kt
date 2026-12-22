package com.bvmdebu.nodexa.app.ui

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ExitToApp
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.bvmdebu.nodexa.app.theme.NodexaPalette
import com.bvmdebu.nodexa.app.ui.components.Avatar
import com.bvmdebu.nodexa.app.ui.components.AvatarPresets
import com.bvmdebu.nodexa.app.ui.components.EmptyState
import com.bvmdebu.nodexa.app.ui.components.GlassButton
import com.bvmdebu.nodexa.app.ui.components.GlassCard
import com.bvmdebu.nodexa.app.ui.components.GlassChip
import com.bvmdebu.nodexa.app.ui.components.GlassIconButton
import com.bvmdebu.nodexa.app.ui.components.GradientButton
import com.bvmdebu.nodexa.app.ui.components.GradientCircleButton
import com.bvmdebu.nodexa.app.ui.components.Hairline
import com.bvmdebu.nodexa.app.ui.components.IconTile
import com.bvmdebu.nodexa.app.ui.components.NodexaTextField
import com.bvmdebu.nodexa.app.ui.components.NodexaTopBar
import com.bvmdebu.nodexa.app.ui.components.SectionHeader
import com.bvmdebu.nodexa.app.ui.components.StatusPill
import com.bvmdebu.nodexa.app.ui.components.UnreadBadge
import com.bvmdebu.nodexa.app.ui.components.formatRelativeTime
import com.bvmdebu.nodexa.core.model.Contact
import com.bvmdebu.nodexa.core.model.GroupInvite
import com.bvmdebu.nodexa.core.model.GroupMember
import com.bvmdebu.nodexa.core.model.GroupRoles
import com.bvmdebu.nodexa.core.model.MessageKind
import com.bvmdebu.nodexa.core.tox.ToxClient
import kotlinx.coroutines.launch

@Composable
fun GroupsScreen(
    client: ToxClient,
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit,
    onOpenGroupInfo: (String) -> Unit,
) {
    val contacts by client.contacts.collectAsState()
    val messages by client.messages.collectAsState()
    val unread by client.unreadCounts.collectAsState()
    val scope = rememberCoroutineScope()
    val groups = contacts.filter { it.isGroup && !it.blocked }
    var showCreate by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            NodexaTopBar(
                title = "Groups",
                subtitle = when {
                    groups.isEmpty() -> "Private, invite-only spaces"
                    else -> "${groups.size} groups · ${groups.sumOf { it.memberCount }} members"
                },
                onBack = onBack,
                actions = {
                    GlassIconButton(Icons.Rounded.Add, "Create group", { showCreate = true })
                },
            )
        },
        floatingActionButton = {
            GradientCircleButton(
                icon = Icons.Rounded.GroupAdd,
                contentDescription = "Create group",
                onClick = { showCreate = true },
                size = 58.dp,
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "groups-header") {
                SectionHeader(
                    text = "Your groups",
                    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                ) {
                    Text(
                        "${groups.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = NodexaPalette.TextDim,
                    )
                }
            }
            if (groups.isEmpty()) {
                item(key = "empty") {
                    Box(Modifier.fillMaxWidth().padding(top = 48.dp), contentAlignment = Alignment.Center) {
                        EmptyState(
                            title = "No groups yet",
                            subtitle = "Create an invite-only group and bring friends into one encrypted conversation.",
                            icon = Icons.Rounded.Groups,
                        )
                    }
                }
            } else {
                items(groups, key = { it.id }) { group ->
                    GroupRow(
                        group = group,
                        lastText = previewOf(messages[group.id].orEmpty().lastOrNull()?.kind, messages[group.id].orEmpty().lastOrNull()?.text),
                        unreadCount = unread[group.id] ?: 0,
                        onClick = { onOpenChat(group.id) },
                        onInfo = { onOpenGroupInfo(group.id) },
                    )
                }
            }
        }
    }

    if (showCreate) {
        CreateGroupDialog(
            onDismiss = { showCreate = false },
            onCreate = { name ->
                client.createGroup(name).fold(
                    onSuccess = {
                        showCreate = false
                        null
                    },
                    onFailure = { error -> "Could not create group: ${error.message ?: "unknown error"}" },
                )
            },
        )
    }
}

private fun previewOf(kind: MessageKind?, text: String?): String = when (kind) {
    null -> "No messages yet"
    MessageKind.IMAGE -> "Photo"
    MessageKind.VIDEO -> "Video"
    MessageKind.VOICE -> "Voice message"
    MessageKind.FILE -> "File · ${text ?: "attachment"}"
    MessageKind.SYSTEM -> text ?: "Group update"
    else -> text ?: ""
}

@Composable
private fun InviteCard(invite: GroupInvite, client: ToxClient) {
    val scope = rememberCoroutineScope()
    var error by remember(invite.id) { mutableStateOf<String?>(null) }
    GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(Icons.Rounded.Email, NodexaPalette.TextSoft)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        invite.groupName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "Invited by ${invite.inviterName} · ${formatRelativeTime(invite.timestamp)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = NodexaPalette.TextSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                GradientCircleButton(
                    icon = Icons.Rounded.Check,
                    contentDescription = "Accept invite to ${invite.groupName}",
                    onClick = {
                        scope.launch {
                            client.acceptGroupInvite(invite.id).onFailure { error = it.message }
                        }
                    },
                    size = 38.dp,
                )
                Spacer(Modifier.width(6.dp))
                GlassIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Decline invite to ${invite.groupName}",
                    onClick = { scope.launch { client.declineGroupInvite(invite.id) } },
                    size = 38.dp,
                    iconSize = 17.dp,
                    tint = NodexaPalette.Red,
                )
            }
            error?.let { text ->
                Spacer(Modifier.height(8.dp))
                Text(text, style = MaterialTheme.typography.bodySmall, color = NodexaPalette.Red)
            }
        }
    }
}

@Composable
private fun GroupRow(
    group: Contact,
    lastText: String,
    unreadCount: Int,
    onClick: () -> Unit,
    onInfo: () -> Unit,
) {
    GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick).padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(name = group.name, status = null, sizeDp = 48.dp, isGroup = true, avatarKey = group.avatarKey)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        group.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (group.muted) {
                        Spacer(Modifier.width(6.dp))
                        Box(Modifier.size(6.dp).background(NodexaPalette.TextDim, CircleShape))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "${group.memberCount} members",
                        style = MaterialTheme.typography.labelSmall,
                        color = NodexaPalette.TextDim,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        lastText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (unreadCount > 0) NodexaPalette.Text else NodexaPalette.TextSoft,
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
            Spacer(Modifier.width(6.dp))
            GlassIconButton(
                icon = Icons.Rounded.Info,
                contentDescription = "Group info",
                onClick = onInfo,
                size = 36.dp,
                iconSize = 17.dp,
                container = Color.Transparent,
                border = Color.Transparent,
                tint = NodexaPalette.TextSoft,
            )
        }
    }
}

@Composable
private fun CreateGroupDialog(
    onDismiss: () -> Unit,
    onCreate: suspend (String) -> String?,
) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NodexaPalette.Surface,
        title = { Text("Create a private group", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                NodexaTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = "Group name",
                    leadingIcon = Icons.Rounded.Groups,
                )
                Text(
                    "Groups are owner-managed and invite-only. Invitations travel directly over Tox, never through a server.",
                    style = MaterialTheme.typography.bodySmall,
                    color = NodexaPalette.TextSoft,
                )
                error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = NodexaPalette.Red) }
            }
        },
        confirmButton = {
            GradientButton(
                text = "Create",
                icon = Icons.Rounded.GroupAdd,
                height = 42.dp,
                enabled = !busy && name.isNotBlank(),
                onClick = {
                    busy = true
                    scope.launch {
                        val failure = onCreate(name)
                        busy = false
                        if (failure != null) error = failure
                    }
                },
            )
        },
        dismissButton = {
            GlassButton(
                text = "Cancel",
                icon = Icons.Rounded.Close,
                height = 42.dp,
                onClick = onDismiss,
            )
        },
    )
}

@Composable
fun GroupInfoScreen(
    client: ToxClient,
    groupId: String,
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit,
) {
    val contacts by client.contacts.collectAsState()
    val membersByGroup by client.groupMembers.collectAsState()
    val messages by client.messages.collectAsState()
    val scope = rememberCoroutineScope()

    val group = contacts.firstOrNull { it.id == groupId && it.isGroup }
    val members = membersByGroup[groupId].orEmpty()
    val isOwner = members.any { it.contactId == "me" && it.role == GroupRoles.OWNER }
    val isModerator = members.any { it.contactId == "me" && it.role == GroupRoles.MODERATOR }
    val actorRole = if (isOwner) GroupRoles.OWNER else if (isModerator) GroupRoles.MODERATOR else null
    var showInvite by remember { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }
    var manageMember by remember { mutableStateOf<GroupMember?>(null) }
    var confirmLeave by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    var noticeIsError by remember { mutableStateOf(false) }

    fun report(error: Throwable?) {
        if (error == null) {
            notice = null
        } else {
            noticeIsError = true
            notice = error.message ?: "Something went wrong"
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            NodexaTopBar(
                title = "Group info",
                subtitle = group?.name,
                onBack = onBack,
                actions = {
                    if (isOwner && group != null) {
                        GlassIconButton(Icons.Rounded.Edit, "Edit group", { showEdit = true })
                    }
                },
            )
        },
    ) { padding ->
        if (group == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = "Group not found",
                    subtitle = "You may have left this group.",
                    icon = Icons.Rounded.Groups,
                )
            }
            return@Scaffold
        }

        val memberName = remember(members, contacts) {
            members.associate { member ->
                member.contactId to when {
                    member.contactId == "me" -> "You"
                    member.name.isNotBlank() -> member.name
                    else -> contacts.firstOrNull { it.id == member.contactId }?.name ?: member.contactId
                }
            }
        }
        val eligible = contacts.filter { candidate ->
            !candidate.isGroup && !candidate.blocked && members.none { it.contactId == candidate.id }
        }
        val messageCount = messages[groupId].orEmpty().size

        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            notice?.let { text ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(
                            (if (noticeIsError) NodexaPalette.Red else NodexaPalette.Teal).copy(alpha = 0.12f),
                            RoundedCornerShape(14.dp),
                        )
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        if (noticeIsError) Icons.Rounded.Info else Icons.Rounded.Check,
                        contentDescription = null,
                        tint = if (noticeIsError) NodexaPalette.Red else NodexaPalette.Teal,
                        modifier = Modifier.size(17.dp),
                    )
                    Text(
                        text,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (noticeIsError) NodexaPalette.Red else NodexaPalette.Teal,
                        modifier = Modifier.weight(1f),
                    )
                    GlassIconButton(
                        Icons.Rounded.Close,
                        "Dismiss",
                        { notice = null },
                        size = 26.dp,
                        iconSize = 14.dp,
                        container = Color.Transparent,
                        border = Color.Transparent,
                        tint = NodexaPalette.TextSoft,
                    )
                }
            }

            GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                Column(
                    Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Avatar(name = group.name, status = null, sizeDp = 92.dp, isGroup = true, avatarKey = group.avatarKey)
                    Spacer(Modifier.height(12.dp))
                    Text(group.name, style = MaterialTheme.typography.headlineSmall)
                    if (group.topic.isNotBlank()) {
                        Spacer(Modifier.height(5.dp))
                        Text(
                            "# ${group.topic}",
                            style = MaterialTheme.typography.labelMedium,
                            color = NodexaPalette.Teal,
                            textAlign = TextAlign.Center,
                        )
                    }
                    if (group.about.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            group.about,
                            style = MaterialTheme.typography.bodyMedium,
                            color = NodexaPalette.TextSoft,
                            textAlign = TextAlign.Center,
                        )
                    }
                    if (group.greeting.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Greeting · ${group.greeting}",
                            style = MaterialTheme.typography.labelSmall,
                            color = NodexaPalette.TextDim,
                            textAlign = TextAlign.Center,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatusPill(group.connectionStatus)
                        Row(
                            Modifier
                                .background(NodexaPalette.Tint, RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                Icons.Rounded.Groups,
                                contentDescription = null,
                                tint = NodexaPalette.Violet,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                "${members.size} members",
                                style = MaterialTheme.typography.labelSmall,
                                color = NodexaPalette.TextSoft,
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        GroupActionTile(Icons.Rounded.ChatBubble, "Chat", NodexaPalette.Teal, Modifier.weight(1f)) {
                            onOpenChat(group.id)
                        }
                        GroupActionTile(Icons.Rounded.Call, "Voice call", NodexaPalette.Sky, Modifier.weight(1f)) {
                            scope.launch {
                                client.startGroupCall(group.id, video = false).onFailure {
                                    noticeIsError = true
                                    notice = it.message ?: "Could not start group call"
                                }
                            }
                        }
                        GroupActionTile(Icons.Rounded.Videocam, "Video call", NodexaPalette.Violet, Modifier.weight(1f)) {
                            scope.launch {
                                client.startGroupCall(group.id, video = true).onFailure {
                                    noticeIsError = true
                                    notice = it.message ?: "Could not start group call"
                                }
                            }
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GroupStatTile("${members.size}", "Members", Modifier.weight(1f))
                GroupStatTile("$messageCount", "Messages", Modifier.weight(1f))
                GroupStatTile(
                    GroupRoles.label(actorRole ?: GroupRoles.MEMBER),
                    "Your role",
                    Modifier.weight(1f),
                )
            }

            if (isOwner) {
                if (showInvite) {
                    GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconTile(Icons.Rounded.PersonAdd, NodexaPalette.TextSoft)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Invite a friend", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Invites are delivered privately over Tox.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NodexaPalette.TextSoft,
                                    )
                                }
                                GlassIconButton(
                                    Icons.Rounded.Close,
                                    "Close invite panel",
                                    { showInvite = false },
                                    size = 32.dp,
                                    iconSize = 15.dp,
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Hairline()
                            if (eligible.isEmpty()) {
                                Text(
                                    "All of your friends are already in this group.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NodexaPalette.TextSoft,
                                    modifier = Modifier.padding(vertical = 12.dp),
                                )
                            } else {
                                eligible.forEach { friend ->
                                    Row(
                                        Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Avatar(friend.name, friend.connectionStatus, sizeDp = 38.dp)
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(friend.name, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                friend.about.ifBlank { "Friend" },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = NodexaPalette.TextDim,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        GlassIconButton(
                                            Icons.Rounded.PersonAdd,
                                            "Invite ${friend.name}",
                                            onClick = {
                                                scope.launch {
                                                    client.inviteToGroup(group.id, friend.id).fold(
                                                        onSuccess = {
                                                            noticeIsError = false
                                                            notice = "Invite sent to ${friend.name}"
                                                        },
                                                        onFailure = { report(it) },
                                                    )
                                                }
                                            },
                                            size = 34.dp,
                                            iconSize = 17.dp,
                                            tint = NodexaPalette.Teal,
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    GradientButton(
                        text = "Invite friends",
                        icon = Icons.Rounded.PersonAdd,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { showInvite = true },
                    )
                }
            }

            GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(vertical = 6.dp)) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Members",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "${members.size} of 8",
                            style = MaterialTheme.typography.labelSmall,
                            color = NodexaPalette.TextDim,
                        )
                    }
                    members.forEachIndexed { index, member ->
                        if (index > 0) Hairline(Modifier.padding(horizontal = 16.dp))
                        val isMe = member.contactId == "me"
                        val canManageTarget = !isMe && GroupRoles.canManage(actorRole, member.role)
                        MemberRow(
                            member = member,
                            displayName = memberName[member.contactId] ?: member.contactId,
                            canRemove = canManageTarget,
                            onRemove = {
                                scope.launch {
                                    client.removeGroupMember(group.id, member.contactId).fold(
                                        onSuccess = {
                                            noticeIsError = false
                                            notice = "Removed ${memberName[member.contactId]}"
                                        },
                                        onFailure = { report(it) },
                                    )
                                }
                            },
                            onClick = if (isMe) null else ({ manageMember = member }),
                        )
                    }
                }
            }

            GlassButton(
                text = "Leave group",
                icon = Icons.Rounded.ExitToApp,
                modifier = Modifier.fillMaxWidth(),
                contentColor = NodexaPalette.Red,
                container = NodexaPalette.Red.copy(alpha = 0.08f),
                borderColor = NodexaPalette.Red.copy(alpha = 0.25f),
                onClick = { confirmLeave = true },
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showEdit && group != null) {
        GroupProfileDialog(
            initial = group,
            onDismiss = { showEdit = false },
            onSave = { name, topic, description, greeting, avatarKey ->
                client.updateGroupProfile(groupId, name, topic, description, greeting, avatarKey).fold(
                    onSuccess = {
                        showEdit = false
                        noticeIsError = false
                        notice = "Group details updated"
                        null
                    },
                    onFailure = { it.message ?: "Could not update group" },
                )
            },
        )
    }

    manageMember?.let { member ->
        val targetName = member.name.ifBlank {
            contacts.firstOrNull { it.id == member.contactId }?.name ?: member.contactId
        }
        MemberActionsDialog(
            member = member,
            displayName = targetName,
            canChangeRole = isOwner,
            canKick = GroupRoles.canManage(actorRole, member.role),
            onSetRole = { role ->
                scope.launch {
                    client.setGroupMemberRole(groupId, member.contactId, role).fold(
                        onSuccess = {
                            noticeIsError = false
                            notice = "$targetName is now ${GroupRoles.label(role).lowercase()}"
                            manageMember = null
                        },
                        onFailure = { report(it) },
                    )
                }
            },
            onMessagePrivately = {
                manageMember = null
                scope.launch {
                    client.openPrivateChat(groupId, member.contactId).fold(
                        onSuccess = { onOpenChat(it) },
                        onFailure = { report(it) },
                    )
                }
            },
            onKick = {
                manageMember = null
                scope.launch {
                    client.removeGroupMember(groupId, member.contactId).fold(
                        onSuccess = {
                            noticeIsError = false
                            notice = "Removed $targetName"
                        },
                        onFailure = { report(it) },
                    )
                }
            },
            onDismiss = { manageMember = null },
        )
    }

    if (confirmLeave) {
        AlertDialog(
            onDismissRequest = { confirmLeave = false },
            containerColor = NodexaPalette.Surface,
            title = { Text("Leave ${group?.name ?: "group"}?") },
            text = {
                Text(
                    "You will stop receiving messages and calls from this group. The owner can invite you again later.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NodexaPalette.TextSoft,
                )
            },
            confirmButton = {
                GradientButton(
                    text = "Leave",
                    icon = Icons.Rounded.ExitToApp,
                    height = 42.dp,
                    gradient = listOf(NodexaPalette.Red, NodexaPalette.Rose),
                    onClick = {
                        confirmLeave = false
                        scope.launch {
                            client.leaveGroup(groupId)
                            onBack()
                        }
                    },
                )
            },
            dismissButton = {
                GlassButton(
                    text = "Stay",
                    icon = Icons.Rounded.Close,
                    height = 42.dp,
                    onClick = { confirmLeave = false },
                )
            },
        )
    }
}

@Composable
private fun MemberRow(
    member: GroupMember,
    displayName: String,
    canRemove: Boolean,
    onRemove: () -> Unit,
    onClick: (() -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(name = displayName, status = null, sizeDp = 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                displayName,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (member.role == GroupRoles.OWNER) {
                    Icon(
                        Icons.Rounded.Star,
                        contentDescription = null,
                        tint = NodexaPalette.Amber,
                        modifier = Modifier.size(12.dp),
                    )
                }
                Text(
                    GroupRoles.label(member.role),
                    style = MaterialTheme.typography.labelSmall,
                    color = roleColor(member.role),
                )
            }
        }
        if (canRemove) {
            GlassIconButton(
                Icons.Rounded.PersonRemove,
                "Remove $displayName",
                onRemove,
                size = 34.dp,
                iconSize = 17.dp,
                tint = NodexaPalette.Red,
                container = NodexaPalette.Red.copy(alpha = 0.08f),
                border = NodexaPalette.Red.copy(alpha = 0.20f),
            )
        }
    }
}

@Composable
private fun roleColor(role: String): Color = when (GroupRoles.normalize(role)) {
    GroupRoles.OWNER -> NodexaPalette.Amber
    GroupRoles.MODERATOR -> NodexaPalette.Teal
    GroupRoles.OBSERVER -> NodexaPalette.TextDim
    else -> NodexaPalette.TextSoft
}

@Composable
private fun MemberActionsDialog(
    member: GroupMember,
    displayName: String,
    canChangeRole: Boolean,
    canKick: Boolean,
    onSetRole: (String) -> Unit,
    onMessagePrivately: () -> Unit,
    onKick: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        GlassCard(Modifier.width(330.dp).padding(8.dp), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(displayName, null, sizeDp = 42.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            displayName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            GroupRoles.label(member.role),
                            style = MaterialTheme.typography.labelSmall,
                            color = roleColor(member.role),
                        )
                    }
                    GlassIconButton(Icons.Rounded.Close, "Close", onDismiss, size = 30.dp, iconSize = 15.dp)
                }
                if (canChangeRole) {
                    Text("Role", style = MaterialTheme.typography.labelMedium, color = NodexaPalette.TextSoft)
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        GroupRoles.assignable.forEach { role ->
                            GlassChip(
                                text = GroupRoles.label(role),
                                selected = GroupRoles.normalize(member.role) == role,
                                tint = NodexaPalette.Teal,
                                onClick = { onSetRole(role) },
                            )
                        }
                    }
                }
                Hairline()
                GlassButton(
                    text = "Message privately",
                    icon = Icons.Rounded.ChatBubble,
                    modifier = Modifier.fillMaxWidth(),
                    height = 40.dp,
                    onClick = onMessagePrivately,
                )
                if (canKick) {
                    GlassButton(
                        text = "Kick from group",
                        icon = Icons.Rounded.PersonRemove,
                        modifier = Modifier.fillMaxWidth(),
                        height = 40.dp,
                        contentColor = NodexaPalette.Red,
                        container = NodexaPalette.Red.copy(alpha = 0.08f),
                        borderColor = NodexaPalette.Red.copy(alpha = 0.25f),
                        onClick = onKick,
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupProfileDialog(
    initial: Contact,
    onDismiss: () -> Unit,
    onSave: suspend (name: String, topic: String, description: String, greeting: String, avatarKey: String?) -> String?,
) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(initial.name) }
    var topic by remember { mutableStateOf(initial.topic) }
    var description by remember { mutableStateOf(initial.about) }
    var greeting by remember { mutableStateOf(initial.greeting) }
    var avatarKey by remember { mutableStateOf(initial.avatarKey) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(Modifier.width(360.dp).padding(8.dp), shape = RoundedCornerShape(22.dp)) {
            Column(
                Modifier.heightIn(max = 720.dp).verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Edit group", style = MaterialTheme.typography.titleLarge)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Avatar(
                        name = name.ifBlank { initial.name },
                        status = null,
                        sizeDp = 54.dp,
                        isGroup = true,
                        avatarKey = avatarKey,
                    )
                    Column {
                        Text("Group avatar", style = MaterialTheme.typography.titleSmall)
                        Text("Pick a gradient or keep the default", style = MaterialTheme.typography.labelSmall, color = NodexaPalette.TextDim)
                    }
                }
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .border(
                                if (avatarKey == null) 2.dp else 1.dp,
                                if (avatarKey == null) NodexaPalette.Violet else Color.Transparent,
                                CircleShape,
                            )
                            .padding(2.dp)
                            .clickable { avatarKey = null },
                    ) {
                        Avatar(name.ifBlank { initial.name }, null, sizeDp = 34.dp, isGroup = true)
                    }
                    AvatarPresets.forEach { (key, _) ->
                        Box(
                            Modifier
                                .clip(CircleShape)
                                .border(
                                    if (avatarKey == key) 2.dp else 1.dp,
                                    if (avatarKey == key) NodexaPalette.Violet else Color.Transparent,
                                    CircleShape,
                                )
                                .padding(2.dp)
                                .clickable { avatarKey = key },
                        ) {
                            Avatar(name.ifBlank { initial.name }, null, sizeDp = 34.dp, avatarKey = key)
                        }
                    }
                }
                NodexaTextField(
                    value = name,
                    onValueChange = { name = it.take(60); error = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = "Name",
                    leadingIcon = Icons.Rounded.Groups,
                )
                NodexaTextField(
                    value = topic,
                    onValueChange = { topic = it.take(120) },
                    modifier = Modifier.fillMaxWidth(),
                    label = "Topic",
                    placeholder = "Pinned topic line",
                )
                NodexaTextField(
                    value = description,
                    onValueChange = { description = it.take(500) },
                    modifier = Modifier.fillMaxWidth(),
                    label = "Description",
                    singleLine = false,
                    minLines = 2,
                )
                NodexaTextField(
                    value = greeting,
                    onValueChange = { greeting = it.take(300) },
                    modifier = Modifier.fillMaxWidth(),
                    label = "Greeting",
                    placeholder = "Posted when you invite someone",
                    singleLine = false,
                    minLines = 2,
                )
                error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = NodexaPalette.Red) }
                GradientButton(
                    text = "Save changes",
                    icon = Icons.Rounded.Check,
                    enabled = !busy && name.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        busy = true
                        scope.launch {
                            val failure = onSave(name, topic, description, greeting, avatarKey)
                            busy = false
                            if (failure != null) error = failure
                        }
                    },
                )
                GlassButton(
                    text = "Cancel",
                    modifier = Modifier.fillMaxWidth(),
                    container = Color.Transparent,
                    onClick = onDismiss,
                )
            }
        }
    }
}

@Composable
private fun GroupActionTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    GlassCard(modifier, shape = RoundedCornerShape(18.dp)) {
        Column(
            Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.size(42.dp).background(tint.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = NodexaPalette.TextSoft)
        }
    }
}

@Composable
private fun GroupStatTile(value: String, label: String, modifier: Modifier = Modifier) {
    GlassCard(modifier, shape = RoundedCornerShape(18.dp)) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                value,
                style = MaterialTheme.typography.titleLarge,
                color = NodexaPalette.Teal,
                maxLines = 1,
            )
            Text(label, style = MaterialTheme.typography.labelSmall, color = NodexaPalette.TextSoft)
        }
    }
}

// Keep the chip import available for future role controls in this file.
@Suppress("unused")
@Composable
private fun RoleChip(role: String) {
    GlassChip(text = if (role == "owner") "Owner" else "Member", selected = role == "owner", onClick = {})
}
