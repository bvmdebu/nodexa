package com.bvmdebu.nodexa.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.bvmdebu.nodexa.app.theme.NodexaPalette
import com.bvmdebu.nodexa.app.platform.AddFriendPrefill
import com.bvmdebu.nodexa.app.ui.components.Avatar
import com.bvmdebu.nodexa.app.ui.components.EmptyState
import com.bvmdebu.nodexa.app.ui.components.GlassButton
import com.bvmdebu.nodexa.app.ui.components.GlassCard
import com.bvmdebu.nodexa.app.ui.components.GlassIconButton
import com.bvmdebu.nodexa.app.ui.components.GradientCircleButton
import com.bvmdebu.nodexa.app.ui.components.GradientButton
import com.bvmdebu.nodexa.app.ui.components.Hairline
import com.bvmdebu.nodexa.app.ui.components.IconTile
import com.bvmdebu.nodexa.app.ui.components.NodexaSwitch
import com.bvmdebu.nodexa.app.ui.components.NodexaTextField
import com.bvmdebu.nodexa.app.ui.components.NodexaTopBar
import com.bvmdebu.nodexa.app.ui.components.QrPattern
import com.bvmdebu.nodexa.app.ui.components.SectionHeader
import com.bvmdebu.nodexa.app.ui.components.StatusPill
import com.bvmdebu.nodexa.app.ui.components.formatDurationSeconds
import com.bvmdebu.nodexa.app.ui.components.formatRelativeTime
import com.bvmdebu.nodexa.core.model.Contact
import com.bvmdebu.nodexa.core.model.GroupInvite
import com.bvmdebu.nodexa.core.model.MessageKind
import com.bvmdebu.nodexa.core.model.ToxId
import com.bvmdebu.nodexa.core.model.displayName
import com.bvmdebu.nodexa.core.tox.ToxClient
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AddFriendScreen(
    client: ToxClient,
    onBack: () -> Unit,
    onAdded: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val toxId by client.toxId.collectAsState()
    var toxInput by remember { mutableStateOf(AddFriendPrefill.text.orEmpty().also { AddFriendPrefill.text = null }) }
    var message by remember { mutableStateOf("Hi, I'd like to add you on Nodexa.") }
    var error by remember { mutableStateOf<String?>(null) }
    var copied by remember { mutableStateOf(false) }
    var showQr by remember { mutableStateOf(false) }
    var qrNotice by remember { mutableStateOf<String?>(null) }
    var scanOpen by remember { mutableStateOf(false) }
    var scanError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800)
            copied = false
        }
    }
    LaunchedEffect(qrNotice) {
        if (qrNotice != null) {
            delay(2600)
            qrNotice = null
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { NodexaTopBar(title = "Add friend", subtitle = "Peer-to-peer invitation", onBack = onBack) },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconTile(Icons.Rounded.PersonAdd, NodexaPalette.TextSoft, size = 52.dp, corner = 18.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Add a friend", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "Share your Tox ID or paste a friend's. No account, phone number or server needed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = NodexaPalette.TextSoft,
                        )
                    }
                }
            }

            GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Your Tox ID", style = MaterialTheme.typography.labelLarge, color = NodexaPalette.Teal)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "Your public address on the Tox network",
                                style = MaterialTheme.typography.bodySmall,
                                color = NodexaPalette.TextSoft,
                            )
                        }
                        GlassIconButton(
                            if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                            "Copy Tox ID",
                            onClick = {
                                toxId?.value?.let { value ->
                                    runCatching { clipboard.setText(AnnotatedString(value)) }
                                    copied = true
                                }
                            },
                            size = 36.dp,
                            iconSize = 17.dp,
                            tint = if (copied) NodexaPalette.Green else NodexaPalette.Text,
                        )
                        Spacer(Modifier.width(6.dp))
                        GlassIconButton(
                            Icons.Rounded.QrCode2,
                            "Show QR code",
                            onClick = { showQr = !showQr },
                            size = 36.dp,
                            iconSize = 17.dp,
                            tint = if (showQr) NodexaPalette.Teal else NodexaPalette.Text,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        toxId?.value?.chunked(38)?.joinToString("\n") ?: "Generating...",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            lineHeight = MaterialTheme.typography.bodySmall.lineHeight * 1.2f,
                        ),
                        color = NodexaPalette.TextSoft,
                    )
                    if (showQr) {
                        Spacer(Modifier.height(14.dp))
                        Box(
                            Modifier
                                .align(Alignment.CenterHorizontally)
                                .clip(RoundedCornerShape(20.dp))
                                .background(NodexaPalette.TintSoft)
                                .border(1.dp, NodexaPalette.TintStroke, RoundedCornerShape(18.dp))
                                .padding(14.dp),
                        ) {
                            QrPattern(toxId?.value.orEmpty(), Modifier.size(176.dp))
                        }
                        qrNotice?.let { message ->
                            Spacer(Modifier.height(8.dp))
                            Text(
                                message,
                                style = MaterialTheme.typography.bodySmall,
                                color = NodexaPalette.Teal,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            GlassButton(
                                text = "Save PNG",
                                icon = Icons.Rounded.Download,
                                height = 36.dp,
                                onClick = { qrNotice = "Saving the QR PNG to Downloads arrives with the platform layer" },
                            )
                            Spacer(Modifier.width(10.dp))
                            GlassButton(
                                text = "Share link",
                                icon = Icons.Rounded.ContentCopy,
                                height = 36.dp,
                                onClick = {
                                    toxId?.value?.let { value ->
                                        runCatching { clipboard.setText(AnnotatedString("tox:$value")) }
                                    }
                                    qrNotice = "tox: link copied"
                                },
                            )
                        }
                    }
                }
            }

            GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Add by Tox ID",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                        )
                        GlassButton(
                            text = "Scan QR",
                            icon = Icons.Rounded.QrCodeScanner,
                            height = 34.dp,
                            onClick = {
                                scanError = null
                                scanOpen = true
                            },
                        )
                    }
                    NodexaTextField(
                        value = toxInput,
                        onValueChange = {
                            toxInput = it
                            error = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = "76 hexadecimal characters",
                        leadingIcon = Icons.Rounded.Key,
                        trailingIcon = {
                            GlassIconButton(
                                Icons.Rounded.ContentPaste,
                                "Paste Tox ID",
                                onClick = {
                                    val pasted = runCatching { clipboard.getText()?.text }.getOrNull()
                                    if (!pasted.isNullOrBlank()) {
                                        toxInput = pasted.trim()
                                        error = null
                                    }
                                },
                                size = 32.dp,
                                iconSize = 16.dp,
                                container = Color.Transparent,
                                border = Color.Transparent,
                            )
                        },
                    )
                    NodexaTextField(
                        value = message,
                        onValueChange = { message = it.take(300) },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = "Say hello",
                        leadingIcon = Icons.Rounded.ChatBubble,
                        singleLine = false,
                        minLines = 2,
                    )
                    Text(
                        "${message.length}/300",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (message.length >= 300) NodexaPalette.Amber else NodexaPalette.TextDim,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End,
                    )
                    error?.let { text ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .background(NodexaPalette.Red.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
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
                                text,
                                style = MaterialTheme.typography.bodySmall,
                                color = NodexaPalette.Red,
                            )
                        }
                    }
                    GradientButton(
                        text = "Send friend request",
                        icon = Icons.Rounded.Send,
                        enabled = toxInput.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            scope.launch {
                                client.addContact(toxInput, message).fold(
                                    onSuccess = { onAdded() },
                                    onFailure = { error = it.message ?: "Invalid Tox ID" },
                                )
                            }
                        },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (scanOpen) {
        Dialog(onDismissRequest = { scanOpen = false }) {
            GlassCard(Modifier.width(330.dp).padding(8.dp), shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.padding(18.dp)) {
                    Text("Scan QR code", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(10.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.Black.copy(alpha = 0.35f))
                            .border(1.5.dp, NodexaPalette.Teal.copy(alpha = 0.7f), RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Rounded.QrCodeScanner,
                                contentDescription = null,
                                tint = NodexaPalette.Teal,
                                modifier = Modifier.size(54.dp),
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Camera preview arrives with the platform layer",
                                style = MaterialTheme.typography.labelSmall,
                                color = NodexaPalette.TextSoft,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "For now, paste a friend's Tox ID or tox: link from the clipboard to simulate a scan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NodexaPalette.TextSoft,
                    )
                    scanError?.let {
                        Spacer(Modifier.height(6.dp))
                        Text(it, style = MaterialTheme.typography.bodySmall, color = NodexaPalette.Red)
                    }
                    Spacer(Modifier.height(12.dp))
                    GradientButton(
                        text = "Paste from clipboard",
                        icon = Icons.Rounded.ContentPaste,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            val pasted = runCatching { clipboard.getText()?.text }.getOrNull()?.trim().orEmpty()
                            ToxId.parse(pasted).fold(
                                onSuccess = { parsed ->
                                    toxInput = parsed.value
                                    error = null
                                    scanOpen = false
                                },
                                onFailure = { scanError = "Clipboard doesn't contain a Tox ID or tox: link" },
                            )
                        },
                    )
                    Spacer(Modifier.height(6.dp))
                    GlassButton(
                        text = "Cancel",
                        modifier = Modifier.fillMaxWidth(),
                        container = Color.Transparent,
                        onClick = { scanOpen = false },
                    )
                }
            }
        }
    }
}

@Composable
fun FriendRequestsScreen(client: ToxClient, onBack: () -> Unit) {
    val requests by client.friendRequests.collectAsState()
    val invites by client.groupInvites.collectAsState()
    val scope = rememberCoroutineScope()
    val pending = requests.size + invites.size

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            NodexaTopBar(
                title = "Requests",
                subtitle = if (pending == 0) "All caught up" else "$pending pending",
                onBack = onBack,
            )
        },
    ) { padding ->
        if (pending == 0) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = "No pending requests",
                    subtitle = "New friend requests and group invites will show up here.",
                    icon = Icons.Rounded.PersonAdd,
                )
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (requests.isNotEmpty()) {
                    item(key = "friend-requests-header") {
                        SectionHeader("Friend requests · ${requests.size}")
                    }
                    items(requests, key = { "fr-${it.id}" }) { request ->
                        GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                            Column(Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconTile(Icons.Rounded.PersonAdd, NodexaPalette.TextSoft)
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text("Friend request", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            formatRelativeTime(request.timestamp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NodexaPalette.TextDim,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    request.message.ifBlank { "Hi, let's connect on Nodexa." },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NodexaPalette.Text,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    request.publicKey.chunked(38).joinToString("\n"),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = NodexaPalette.TextDim,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(14.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    GradientButton(
                                        text = "Accept",
                                        icon = Icons.Rounded.Check,
                                        height = 44.dp,
                                        modifier = Modifier.weight(1f),
                                        onClick = { scope.launch { client.acceptRequest(request.id) } },
                                    )
                                    GlassButton(
                                        text = "Decline",
                                        icon = Icons.Rounded.Close,
                                        height = 44.dp,
                                        contentColor = NodexaPalette.Red,
                                        modifier = Modifier.weight(1f),
                                        onClick = { scope.launch { client.declineRequest(request.id) } },
                                    )
                                }
                            }
                        }
                    }
                }
                if (invites.isNotEmpty()) {
                    item(key = "group-invites-header") {
                        SectionHeader("Group invites · ${invites.size}")
                    }
                    items(invites, key = { "gi-${it.id}" }) { invite ->
                        GroupInviteCard(invite, client)
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupInviteCard(invite: GroupInvite, client: ToxClient) {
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
                        "Group invite · ${invite.inviterName} · ${formatRelativeTime(invite.timestamp)}",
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
fun BlockedScreen(client: ToxClient, onBack: () -> Unit) {
    val contacts by client.contacts.collectAsState()
    val scope = rememberCoroutineScope()
    val blocked = contacts.filter { it.blocked }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            NodexaTopBar(
                title = "Blocked",
                subtitle = if (blocked.isEmpty()) "Nobody is blocked" else "${blocked.size} blocked",
                onBack = onBack,
            )
        },
    ) { padding ->
        if (blocked.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = "Nobody is blocked",
                    subtitle = "Blocked friends can't message or call you.",
                    icon = Icons.Rounded.Block,
                )
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(blocked, key = { it.id }) { contact ->
                    GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Avatar(name = contact.name, status = null, sizeDp = 44.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(contact.name, style = MaterialTheme.typography.titleMedium)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.Block,
                                        contentDescription = null,
                                        tint = NodexaPalette.Red,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        "Blocked",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NodexaPalette.Red,
                                    )
                                }
                            }
                            GlassIconButton(
                                Icons.Rounded.LockOpen,
                                "Unblock ${contact.name}",
                                onClick = { scope.launch { client.unblockContact(contact.id) } },
                                size = 38.dp,
                                iconSize = 18.dp,
                                tint = NodexaPalette.Green,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ArchiveScreen(
    client: ToxClient,
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit,
) {
    val contacts by client.contacts.collectAsState()
    val messages by client.messages.collectAsState()
    val scope = rememberCoroutineScope()
    val archived = contacts.filter { it.archived }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            NodexaTopBar(
                title = "Archive",
                subtitle = if (archived.isEmpty()) "No archived chats" else "${archived.size} archived",
                onBack = onBack,
            )
        },
    ) { padding ->
        if (archived.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = "Archive is empty",
                    subtitle = "Archived chats stay here until you restore them.",
                    icon = Icons.Rounded.Archive,
                )
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(archived, key = { it.id }) { contact ->
                    val last = messages[contact.id].orEmpty().lastOrNull()
                    GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onOpenChat(contact.id) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Avatar(
                                name = contact.name,
                                status = if (contact.isGroup) null else contact.connectionStatus,
                                sizeDp = 44.dp,
                                isGroup = contact.isGroup,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(contact.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    when {
                                        last == null -> "No messages"
                                        last.kind == MessageKind.IMAGE -> "Photo"
                                        last.kind == MessageKind.VIDEO -> "Video"
                                        last.kind == MessageKind.FILE -> "File · ${last.attachmentName ?: "attachment"}"
                                        last.kind == MessageKind.VOICE -> "Voice message"
                                        else -> last.text
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NodexaPalette.TextSoft,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (last != null) {
                                Text(
                                    formatRelativeTime(last.timestamp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NodexaPalette.TextDim,
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            GlassIconButton(
                                Icons.Rounded.Unarchive,
                                "Unarchive ${contact.name}",
                                onClick = { scope.launch { client.unarchiveContact(contact.id) } },
                                size = 36.dp,
                                iconSize = 17.dp,
                                tint = NodexaPalette.Teal,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FriendInfoScreen(
    client: ToxClient,
    contactId: String,
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit,
) {
    val contacts by client.contacts.collectAsState()
    val messages by client.messages.collectAsState()
    val callLog by client.callLog.collectAsState()
    val scope = rememberCoroutineScope()
    val contact = contacts.firstOrNull { it.id == contactId }
    val settings by client.settings.collectAsState()
    var confirmRemove by remember { mutableStateOf(false) }
    var keepHistory by remember { mutableStateOf(false) }
    var aliasDialog by remember { mutableStateOf(false) }
    var aliasInput by remember(contact?.alias) { mutableStateOf(contact?.alias.orEmpty()) }
    var pendingCall by remember { mutableStateOf<Boolean?>(null) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { NodexaTopBar(title = "Friend info", onBack = onBack) },
    ) { padding ->
        if (contact == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = "Friend not found",
                    subtitle = "This contact may have been removed.",
                    icon = Icons.Rounded.Person,
                )
            }
        } else {
            val chatMessages = messages[contact.id].orEmpty()
            val mediaCount = chatMessages.count {
                it.kind == MessageKind.IMAGE || it.kind == MessageKind.VIDEO ||
                    it.kind == MessageKind.VOICE || it.kind == MessageKind.FILE
            }
            val calls = callLog.count { it.contactId == contact.id }
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                    Column(
                        Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier
                                .size(100.dp)
                                .border(
                                    2.dp,
                                    Brush.linearGradient(listOf(NodexaPalette.Teal, NodexaPalette.Violet)),
                                    CircleShape,
                                )
                                .padding(5.dp),
                        ) {
                            Avatar(
                                name = contact.displayName,
                                status = contact.connectionStatus,
                                sizeDp = 86.dp,
                                avatarKey = contact.avatarKey,
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(contact.displayName, style = MaterialTheme.typography.headlineSmall)
                        if (contact.alias != null) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "Saved as ${contact.name}",
                                style = MaterialTheme.typography.labelSmall,
                                color = NodexaPalette.TextDim,
                            )
                        }
                        if (contact.about.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                contact.about,
                                style = MaterialTheme.typography.bodyMedium,
                                color = NodexaPalette.TextSoft,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            StatusPill(contact.connectionStatus)
                            contact.lastSeen?.let { seen ->
                                Text(
                                    "Last seen ${formatRelativeTime(seen)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NodexaPalette.TextDim,
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ActionTile(Icons.Rounded.ChatBubble, "Chat", NodexaPalette.Teal, Modifier.weight(1f)) {
                                onOpenChat(contact.id)
                            }
                            ActionTile(Icons.Rounded.Call, "Call", NodexaPalette.Sky, Modifier.weight(1f)) {
                                if (settings.confirmCall) {
                                    pendingCall = false
                                } else {
                                    scope.launch { client.startCall(contact.id, video = false) }
                                }
                            }
                            ActionTile(Icons.Rounded.Videocam, "Video", NodexaPalette.Violet, Modifier.weight(1f)) {
                                if (settings.confirmCall) {
                                    pendingCall = true
                                } else {
                                    scope.launch { client.startCall(contact.id, video = true) }
                                }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("${chatMessages.size}", "Messages", Modifier.weight(1f))
                    StatTile("$mediaCount", "Media", Modifier.weight(1f))
                    StatTile("$calls", "Calls", Modifier.weight(1f))
                }

                GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                    Column {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    aliasInput = contact.alias.orEmpty()
                                    aliasDialog = true
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconTile(Icons.Rounded.Edit, NodexaPalette.TextSoft, size = 36.dp, corner = 12.dp)
                            Spacer(Modifier.width(11.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Alias", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    contact.alias ?: "Set a private name only you see",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NodexaPalette.TextSoft,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = NodexaPalette.TextDim,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Hairline()
                        ToggleOptionRow(
                            icon = if (contact.favorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            tint = if (contact.favorite) NodexaPalette.Amber else NodexaPalette.TextSoft,
                            title = "Favorite",
                            subtitle = "Keep this friend above other conversations",
                            checked = contact.favorite,
                            onCheckedChange = { scope.launch { client.setFavorite(contact.id, it) } },
                        )
                        Hairline()
                        ToggleOptionRow(
                            icon = Icons.Rounded.PushPin,
                            tint = NodexaPalette.TextSoft,
                            title = "Pin chat",
                            subtitle = "Keep this conversation at the top",
                            checked = contact.pinned,
                            onCheckedChange = { scope.launch { client.setPinned(contact.id, it) } },
                        )
                        Hairline()
                        ToggleOptionRow(
                            icon = if (contact.muted) Icons.Rounded.NotificationsOff else Icons.Rounded.Notifications,
                            tint = NodexaPalette.TextSoft,
                            title = "Mute notifications",
                            subtitle = "Messages still arrive quietly",
                            checked = contact.muted,
                            onCheckedChange = { scope.launch { client.setMuted(contact.id, it) } },
                        )
                        Hairline()
                        ToggleOptionRow(
                            icon = Icons.Rounded.Archive,
                            tint = NodexaPalette.TextSoft,
                            title = "Archive chat",
                            subtitle = "Move it out of the main list",
                            checked = contact.archived,
                            onCheckedChange = { scope.launch { client.archiveContact(contact.id) } },
                        )
                        Hairline()
                        ToggleOptionRow(
                            icon = Icons.Rounded.Block,
                            tint = NodexaPalette.TextSoft,
                            title = "Block friend",
                            subtitle = "Blocked friends can't call or message you",
                            checked = contact.blocked,
                            onCheckedChange = { scope.launch { client.blockContact(contact.id) } },
                        )
                    }
                }

                GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { confirmRemove = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconTile(Icons.Rounded.DeleteOutline, NodexaPalette.Red)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Remove friend",
                                style = MaterialTheme.typography.titleSmall,
                                color = NodexaPalette.Red,
                            )
                            Text(
                                "Deletes the chat and removes them from your list",
                                style = MaterialTheme.typography.bodySmall,
                                color = NodexaPalette.TextSoft,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    if (confirmRemove && contact != null) {
        AlertDialog(
            onDismissRequest = { confirmRemove = false },
            containerColor = NodexaPalette.Surface,
            title = { Text("Remove ${contact.displayName}?") },
            text = {
                Column {
                    Text(
                        "This removes the friend from your list. They can send you a new request later.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NodexaPalette.TextSoft,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NodexaSwitch(checked = keepHistory, onCheckedChange = { keepHistory = it })
                        Spacer(Modifier.width(9.dp))
                        Column {
                            Text("Keep chat history", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Hidden locally until you reconnect with them",
                                style = MaterialTheme.typography.bodySmall,
                                color = NodexaPalette.TextSoft,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                GradientButton(
                    text = "Remove",
                    icon = Icons.Rounded.DeleteOutline,
                    height = 42.dp,
                    gradient = listOf(NodexaPalette.Red, NodexaPalette.Rose),
                    onClick = {
                        confirmRemove = false
                        scope.launch {
                            client.removeContact(contact.id, keepHistory = keepHistory)
                            onBack()
                        }
                    },
                )
            },
            dismissButton = {
                GlassButton(
                    text = "Cancel",
                    icon = Icons.Rounded.Close,
                    height = 42.dp,
                    onClick = { confirmRemove = false },
                )
            },
        )
    }

    if (aliasDialog && contact != null) {
        AlertDialog(
            onDismissRequest = { aliasDialog = false },
            containerColor = NodexaPalette.Surface,
            title = { Text("Alias for ${contact.name}") },
            text = {
                Column {
                    Text(
                        "Shown instead of their profile name on this device only.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NodexaPalette.TextSoft,
                    )
                    Spacer(Modifier.height(10.dp))
                    NodexaTextField(
                        value = aliasInput,
                        onValueChange = { aliasInput = it.take(60) },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = contact.name,
                        leadingIcon = Icons.Rounded.Edit,
                    )
                }
            },
            confirmButton = {
                GradientButton(
                    text = "Save",
                    icon = Icons.Rounded.Check,
                    height = 42.dp,
                    onClick = {
                        aliasDialog = false
                        scope.launch { client.setContactAlias(contact.id, aliasInput.trim().ifEmpty { null }) }
                    },
                )
            },
            dismissButton = {
                GlassButton(
                    text = "Clear",
                    height = 42.dp,
                    onClick = {
                        aliasDialog = false
                        scope.launch { client.setContactAlias(contact.id, null) }
                    },
                )
            },
        )
    }

    pendingCall?.let { video ->
        val target = contact
        if (target != null) {
            AlertDialog(
                onDismissRequest = { pendingCall = null },
                containerColor = NodexaPalette.Surface,
                title = { Text(if (video) "Start video call?" else "Start voice call?") },
                text = {
                    Text(
                        "Call ${target.displayName} directly over Tox?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NodexaPalette.TextSoft,
                    )
                },
                confirmButton = {
                    GradientButton(
                        text = "Call",
                        icon = if (video) Icons.Rounded.Videocam else Icons.Rounded.Call,
                        height = 42.dp,
                        onClick = {
                            pendingCall = null
                            scope.launch { client.startCall(target.id, video) }
                        },
                    )
                },
                dismissButton = {
                    GlassButton(
                        text = "Cancel",
                        icon = Icons.Rounded.Close,
                        height = 42.dp,
                        onClick = { pendingCall = null },
                    )
                },
            )
        }
    }
}

@Composable
private fun ActionTile(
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
private fun StatTile(value: String, label: String, modifier: Modifier = Modifier) {
    GlassCard(modifier, shape = RoundedCornerShape(18.dp)) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = NodexaPalette.Teal)
            Text(label, style = MaterialTheme.typography.labelSmall, color = NodexaPalette.TextSoft)
        }
    }
}

@Composable
private fun ToggleOptionRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon, tint)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = NodexaPalette.TextSoft)
        }
        NodexaSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

// Referenced to keep the formatting helper available for future friend-call details.
private fun callSummary(record: com.bvmdebu.nodexa.core.model.CallRecord): String =
    if (record.answered) "${if (record.video) "Video" else "Voice"} call · ${formatDurationSeconds(record.durationSeconds)}"
    else "Missed call"
