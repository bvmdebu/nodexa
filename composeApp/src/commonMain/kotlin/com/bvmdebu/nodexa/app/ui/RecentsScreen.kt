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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.CallMade
import androidx.compose.material.icons.rounded.CallMissed
import androidx.compose.material.icons.rounded.CallReceived
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bvmdebu.nodexa.app.theme.NodexaPalette
import com.bvmdebu.nodexa.app.ui.components.Avatar
import com.bvmdebu.nodexa.app.ui.components.EmptyState
import com.bvmdebu.nodexa.app.ui.components.GlassButton
import com.bvmdebu.nodexa.app.ui.components.GlassCard
import com.bvmdebu.nodexa.app.ui.components.GlassChip
import com.bvmdebu.nodexa.app.ui.components.GlassIconButton
import com.bvmdebu.nodexa.app.ui.components.GradientButton
import com.bvmdebu.nodexa.app.ui.components.GradientCircleButton
import com.bvmdebu.nodexa.app.ui.components.IconTile
import com.bvmdebu.nodexa.app.ui.components.NodexaTopBar
import com.bvmdebu.nodexa.app.ui.components.SearchField
import com.bvmdebu.nodexa.app.ui.components.formatDurationSeconds
import com.bvmdebu.nodexa.app.ui.components.formatRelativeTime
import com.bvmdebu.nodexa.core.model.CallRecord
import com.bvmdebu.nodexa.core.model.Contact
import com.bvmdebu.nodexa.core.tox.ToxClient
import kotlinx.coroutines.launch

@Composable
fun RecentsScreen(
    client: ToxClient,
    onBack: () -> Unit,
    onNewConference: () -> Unit = {},
    bottomBar: (@Composable () -> Unit)? = null,
) {
    val callLog by client.callLog.collectAsState()
    val contacts by client.contacts.collectAsState()
    val scope = rememberCoroutineScope()
    var filter by remember { mutableStateOf("All") }
    var confirmClear by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }

    val filtered = when (filter) {
        "Missed" -> callLog.filter { !it.answered }
        "Conferences" -> callLog.filter { it.conference }
        else -> callLog
    }
    val missedCount = callLog.count { !it.answered }
    val talkSeconds = callLog.filter { it.answered }.sumOf { it.durationSeconds }

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = { bottomBar?.invoke() },
        topBar = {
            NodexaTopBar(
                title = "Calls",
                subtitle = "Call & conference history",
                onBack = onBack,
                actions = {
                    GlassIconButton(Icons.Rounded.Add, "New conference", onNewConference)
                    if (callLog.isNotEmpty()) {
                        GlassIconButton(
                            Icons.Rounded.DeleteSweep,
                            "Clear call history",
                            { confirmClear = true },
                            tint = NodexaPalette.TextSoft,
                        )
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "stats") {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    RecentStat("${callLog.size}", "Calls", NodexaPalette.Teal, Modifier.weight(1f))
                    RecentStat("$missedCount", "Missed", NodexaPalette.Red, Modifier.weight(1f))
                    RecentStat(
                        "${talkSeconds / 60}m",
                        "Talk time",
                        NodexaPalette.Violet,
                        Modifier.weight(1f),
                    )
                }
            }
            item(key = "filters") {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("All", "Missed", "Conferences").forEach { option ->
                        GlassChip(
                            text = option,
                            selected = filter == option,
                            onClick = { filter = option },
                            icon = when (option) {
                                "Missed" -> Icons.Rounded.CallMissed
                                "Conferences" -> Icons.Rounded.Groups
                                else -> Icons.Rounded.Call
                            },
                        )
                    }
                }
            }
            notice?.let { text ->
                item(key = "notice") {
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
                            text,
                            style = MaterialTheme.typography.bodySmall,
                            color = NodexaPalette.Red,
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
                            tint = NodexaPalette.Red,
                        )
                    }
                }
            }
            if (filtered.isEmpty()) {
                item(key = "empty") {
                    Box(Modifier.fillMaxWidth().padding(top = 56.dp), contentAlignment = Alignment.Center) {
                        EmptyState(
                            title = when {
                                callLog.isEmpty() -> "No calls yet"
                                filter == "Missed" -> "No missed calls"
                                filter == "Conferences" -> "No conferences yet"
                                else -> "Nothing here"
                            },
                            subtitle = if (callLog.isEmpty()) {
                                "Call a friend from their chat, or start a conference with up to 21 people."
                            } else {
                                "Try a different filter."
                            },
                            icon = if (filter == "Conferences") Icons.Rounded.Groups else Icons.Rounded.Call,
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { record ->
                    CallRecordRow(
                        record = record,
                        contact = contacts.firstOrNull { it.id == record.contactId },
                        onCallBack = {
                            scope.launch {
                                val result = if (record.conference && (record.contactId == "conference" || contacts.firstOrNull { it.id == record.contactId }?.isGroup == true)) {
                                    if (contacts.firstOrNull { it.id == record.contactId }?.isGroup == true) {
                                        client.startGroupCall(record.contactId, record.video)
                                    } else {
                                        client.startConference(
                                            contacts.filter { !it.isGroup && !it.blocked && it.connectionStatus != com.bvmdebu.nodexa.core.model.ConnectionStatus.OFFLINE }
                                                .map { it.id }.take(4),
                                            record.video,
                                        )
                                    }
                                } else {
                                    client.startCall(record.contactId, record.video)
                                }
                                result.onFailure { notice = it.message ?: "Could not start the call" }
                            }
                        },
                        onDelete = { scope.launch { client.deleteCallRecord(record.id) } },
                    )
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = NodexaPalette.Surface,
            title = { Text("Clear call history?") },
            text = {
                Text(
                    "Removes every call and conference entry stored on this device. Your chats are not affected.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NodexaPalette.TextSoft,
                )
            },
            confirmButton = {
                GradientButton(
                    text = "Clear",
                    icon = Icons.Rounded.DeleteSweep,
                    height = 42.dp,
                    gradient = listOf(NodexaPalette.Red, NodexaPalette.Rose),
                    onClick = {
                        confirmClear = false
                        scope.launch { client.clearCallHistory() }
                    },
                )
            },
            dismissButton = {
                GlassButton(
                    text = "Cancel",
                    icon = Icons.Rounded.Close,
                    height = 42.dp,
                    onClick = { confirmClear = false },
                )
            },
        )
    }
}

@Composable
private fun RecentStat(value: String, label: String, tint: Color, modifier: Modifier = Modifier) {
    GlassCard(modifier, shape = RoundedCornerShape(18.dp)) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = tint)
            Text(label, style = MaterialTheme.typography.labelSmall, color = NodexaPalette.TextSoft)
        }
    }
}

@Composable
private fun CallRecordRow(
    record: CallRecord,
    contact: Contact?,
    onCallBack: () -> Unit,
    onDelete: () -> Unit,
) {
    val name = contact?.name ?: if (record.conference) "Conference" else record.contactId
    val (icon, tint) = callDirectionVisual(record)
    val summary = callSummary(record)
    GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box {
                Avatar(
                    name = name,
                    status = if (contact?.isGroup == false) contact.connectionStatus else null,
                    sizeDp = 44.dp,
                    isGroup = contact?.isGroup == true || (record.conference && record.contactId == "conference"),
                )
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .size(21.dp)
                        .background(NodexaPalette.Surface, CircleShape)
                        .border(1.dp, NodexaPalette.CardBorder, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(12.dp))
                }
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (record.conference) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            Icons.Rounded.Groups,
                            contentDescription = "Conference",
                            tint = NodexaPalette.Violet,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        formatRelativeTime(record.timestamp),
                        style = MaterialTheme.typography.labelSmall,
                        color = NodexaPalette.TextDim,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (record.video) {
                        Icon(
                            Icons.Rounded.Videocam,
                            contentDescription = "Video",
                            tint = NodexaPalette.TextDim,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                    Text(
                        summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (!record.answered) NodexaPalette.Red else NodexaPalette.TextSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            GlassIconButton(
                icon = if (record.video) Icons.Rounded.Videocam else Icons.Rounded.Call,
                contentDescription = "Call back $name",
                onClick = onCallBack,
                size = 34.dp,
                iconSize = 16.dp,
                tint = NodexaPalette.Teal,
                container = NodexaPalette.Teal.copy(alpha = 0.10f),
                border = NodexaPalette.Teal.copy(alpha = 0.22f),
            )
            Spacer(Modifier.width(4.dp))
            GlassIconButton(
                icon = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete call record",
                onClick = onDelete,
                size = 34.dp,
                iconSize = 16.dp,
                tint = NodexaPalette.TextSoft,
                container = Color.Transparent,
                border = Color.Transparent,
            )
        }
    }
}

@Composable
private fun callDirectionVisual(record: CallRecord): Pair<ImageVector, Color> = when {
    !record.answered -> Icons.Rounded.CallMissed to NodexaPalette.Red
    record.outgoing -> Icons.Rounded.CallMade to NodexaPalette.Teal
    else -> Icons.Rounded.CallReceived to NodexaPalette.Sky
}

private fun callSummary(record: CallRecord): String {
    val kind = when {
        record.conference -> "Conference"
        record.video -> "Video call"
        else -> "Voice call"
    }
    return when {
        !record.answered && record.outgoing -> "$kind · Cancelled"
        !record.answered -> "Missed · $kind"
        else -> {
            val arrow = if (record.outgoing) "Outgoing" else "Incoming"
            "$arrow · $kind · ${formatDurationSeconds(record.durationSeconds)}"
        }
    }
}

@Composable
fun NewConferenceScreen(
    client: ToxClient,
    onBack: () -> Unit,
) {
    val contacts by client.contacts.collectAsState()
    val scope = rememberCoroutineScope()
    val friends = contacts.filter { !it.isGroup && !it.blocked }
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf(setOf<String>()) }
    var video by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val visible = friends.filter {
        query.isBlank() || it.name.contains(query.trim(), ignoreCase = true)
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            NodexaTopBar(
                title = "New conference",
                subtitle = if (selected.isEmpty()) "Up to 21 participants" else "${selected.size + 1} of 21 seats",
                onBack = onBack,
                actions = {
                    if (selected.isNotEmpty()) {
                        GlassIconButton(Icons.Rounded.Close, "Clear selection", { selected = emptySet() })
                    }
                },
            )
        },
        bottomBar = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(NodexaPalette.Surface.copy(alpha = 0.92f))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                GradientButton(
                    text = when {
                        selected.isEmpty() -> "Select friends to call"
                        else -> "Start ${if (video) "video" else "voice"} conference"
                    },
                    icon = if (video) Icons.Rounded.Videocam else Icons.Rounded.Call,
                    enabled = selected.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        scope.launch {
                            client.startConference(selected.toList(), video).onFailure {
                                error = it.message ?: "Could not start the conference"
                            }
                        }
                    },
                )
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "intro") {
                GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconTile(Icons.Rounded.Groups, NodexaPalette.TextSoft, size = 50.dp, corner = 17.dp)
                        Spacer(Modifier.width(13.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Start a conference", style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(3.dp))
                            Text(
                                "Everyone connects directly over Tox. No bridge server and no account needed.",
                                style = MaterialTheme.typography.bodySmall,
                                color = NodexaPalette.TextSoft,
                            )
                        }
                    }
                }
            }
            item(key = "mode") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassChip(
                        text = "Voice",
                        selected = !video,
                        icon = Icons.Rounded.Call,
                        onClick = { video = false },
                    )
                    GlassChip(
                        text = "Video",
                        selected = video,
                        icon = Icons.Rounded.Videocam,
                        tint = NodexaPalette.Violet,
                        onClick = { video = true },
                    )
                    Spacer(Modifier.weight(1f))
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(NodexaPalette.Teal.copy(alpha = 0.12f))
                            .padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = NodexaPalette.Teal,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            "${selected.size} selected",
                            style = MaterialTheme.typography.labelSmall,
                            color = NodexaPalette.Teal,
                        )
                    }
                }
            }
            error?.let { text ->
                item(key = "error") {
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
                            text,
                            style = MaterialTheme.typography.bodySmall,
                            color = NodexaPalette.Red,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            item(key = "search") {
                SearchField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = "Search friends",
                )
            }
            item(key = "friends-header") {
                Text(
                    "FRIENDS",
                    style = MaterialTheme.typography.labelMedium,
                    color = NodexaPalette.TextDim,
                    letterSpacing = 0.7.sp,
                    modifier = Modifier.padding(start = 6.dp, top = 4.dp),
                )
            }
            if (visible.isEmpty()) {
                item(key = "empty") {
                    Box(Modifier.fillMaxWidth().padding(top = 30.dp), contentAlignment = Alignment.Center) {
                        EmptyState(
                            title = "No friends found",
                            subtitle = "Add friends first to invite them to a conference.",
                            icon = Icons.Rounded.Search,
                        )
                    }
                }
            } else {
                items(visible, key = { it.id }) { friend ->
                    val isSelected = friend.id in selected
                    GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isSelected) {
                                        selected = selected - friend.id
                                        error = null
                                    } else if (selected.size >= 20) {
                                        error = "A conference holds up to 21 people including you"
                                    } else {
                                        selected = selected + friend.id
                                        error = null
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Avatar(friend.name, friend.connectionStatus, sizeDp = 42.dp)
                            Spacer(Modifier.width(11.dp))
                            Column(Modifier.weight(1f)) {
                                Text(friend.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    friend.about.ifBlank { "Friend" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NodexaPalette.TextSoft,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Box(
                                Modifier
                                    .size(26.dp)
                                    .background(
                                        if (isSelected) NodexaPalette.Teal else NodexaPalette.Tint,
                                        CircleShape,
                                    )
                                    .border(
                                        1.dp,
                                        if (isSelected) NodexaPalette.Teal else NodexaPalette.TintStrokeStrong,
                                        CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isSelected) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        tint = NodexaPalette.TealDeep,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// Retains the icon reference for call-control reuse in this package.
@Suppress("unused")
private val EndCallIcon = Icons.Rounded.CallEnd
