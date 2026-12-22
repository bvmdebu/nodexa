package com.bvmdebu.nodexa.app.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Star
import com.bvmdebu.nodexa.core.model.displayName
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bvmdebu.nodexa.app.Screen
import com.bvmdebu.nodexa.app.theme.NodexaPalette
import com.bvmdebu.nodexa.app.ui.components.Avatar
import com.bvmdebu.nodexa.app.ui.components.EmptyState
import com.bvmdebu.nodexa.app.ui.components.GlassCard
import com.bvmdebu.nodexa.app.ui.components.GradientCircleButton
import com.bvmdebu.nodexa.app.ui.components.Hairline
import com.bvmdebu.nodexa.app.ui.components.NodexaTopBar
import com.bvmdebu.nodexa.app.ui.components.SearchField
import com.bvmdebu.nodexa.app.ui.components.statusLabel
import com.bvmdebu.nodexa.core.store.decodeChatDrafts
import com.bvmdebu.nodexa.core.tox.ToxClient
import kotlinx.coroutines.launch

/**
 * Bottom navigation shared by the three top-level destinations. Settings
 * lives in the drawer, Groups/Requests/Archive live in the Home hero section.
 */
@Composable
fun NodexaBottomBar(
    selected: String,
    showSocial: Boolean,
    onNavigate: (Screen) -> Unit,
    onReselect: ((String) -> Unit)? = null,
    language: String = "System",
) {
    Column(Modifier.fillMaxWidth()) {
        // Soft scrim so scrolling content dissolves into the bar edge.
        Box(
            Modifier
                .fillMaxWidth()
                .height(20.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, NodexaPalette.Surface.copy(alpha = 0.92f)),
                    ),
                ),
        )
        Column(Modifier.fillMaxWidth().background(NodexaPalette.Surface.copy(alpha = 0.92f))) {
            Hairline()
            NavigationBar(containerColor = Color.Transparent, tonalElevation = 0.dp) {
                NavigationBarItem(
                    selected = selected == "home",
                    onClick = {
                        if (selected == "home") onReselect?.invoke("home") else onNavigate(Screen.Contacts)
                    },
                    icon = { Icon(Icons.Rounded.Home, contentDescription = localizeLabel(language, "Home")) },
                    label = { Text(localizeLabel(language, "Home")) },
                    colors = bottomBarColors(),
                )
                if (showSocial) {
                    NavigationBarItem(
                        selected = selected == "social",
                        onClick = {
                            if (selected == "social") onReselect?.invoke("social") else onNavigate(Screen.SocialHub)
                        },
                        icon = { Icon(Icons.Rounded.Explore, contentDescription = localizeLabel(language, "Social")) },
                        label = { Text(localizeLabel(language, "Social")) },
                        colors = bottomBarColors(),
                    )
                }
                NavigationBarItem(
                    selected = selected == "calls",
                    onClick = {
                        if (selected == "calls") onReselect?.invoke("calls") else onNavigate(Screen.Recents)
                    },
                    icon = { Icon(Icons.Rounded.Call, contentDescription = localizeLabel(language, "Calls")) },
                    label = { Text(localizeLabel(language, "Calls")) },
                    colors = bottomBarColors(),
                )
            }
        }
    }
}

@Composable
private fun bottomBarColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = NodexaPalette.Teal,
    selectedTextColor = NodexaPalette.Teal,
    indicatorColor = NodexaPalette.Teal.copy(alpha = 0.18f),
    unselectedIconColor = NodexaPalette.TextSoft,
    unselectedTextColor = NodexaPalette.TextSoft,
)

/**
 * All conversations (friends and groups that have exchanged messages), with a
 * "Chat+" action that opens the full address book to start a new chat.
 */
@Composable
fun ChatsScreen(
    client: ToxClient,
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit,
    onAddChat: () -> Unit,
) {
    val contacts by client.contacts.collectAsState()
    val messages by client.messages.collectAsState()
    val unread by client.unreadCounts.collectAsState()
    val settings by client.settings.collectAsState()
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    val compact = settings.compactChatList

    val chats = contacts
        // Chats holds 1:1 conversations only — groups live on the Groups page.
        .filter { !it.isGroup && !it.blocked && !it.archived && messages[it.id].orEmpty().isNotEmpty() }
        .filter { c ->
            query.isBlank() ||
                c.name.contains(query.trim(), ignoreCase = true) ||
                c.displayName.contains(query.trim(), ignoreCase = true) ||
                messages[c.id].orEmpty().lastOrNull()?.text?.contains(query.trim(), ignoreCase = true) == true
        }
        .sortedWith(
            compareByDescending<com.bvmdebu.nodexa.core.model.Contact> { it.pinned }
                .thenByDescending { it.favorite }
                .thenByDescending { messages[it.id]?.lastOrNull()?.timestamp ?: 0L },
        )

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            NodexaTopBar(
                title = "Chats",
                subtitle = if (chats.isEmpty()) "No conversations yet" else "${chats.size} conversations",
                onBack = onBack,
            )
        },
        floatingActionButton = {
            GradientCircleButton(
                icon = Icons.Rounded.AddComment,
                contentDescription = "New chat",
                onClick = onAddChat,
                size = 58.dp,
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 10.dp),
        ) {
            item {
                SearchField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = "Search chats",
                )
            }
            if (chats.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(top = 64.dp), contentAlignment = Alignment.Center) {
                        EmptyState(
                            title = if (query.isBlank()) "No chats yet" else "No matches for \"$query\"",
                            subtitle = "Tap the button to pick a contact and start chatting.",
                            icon = Icons.Rounded.ChatBubble,
                        )
                    }
                }
            } else {
                items(chats, key = { it.id }) { contact ->
                    SwipeChatRow(
                        contact = contact,
                        last = messages[contact.id].orEmpty().lastOrNull(),
                        unreadCount = unread[contact.id] ?: 0,
                        compact = compact,
                        draft = decodeChatDrafts(settings.chatDrafts)[contact.id],
                        onOpenChat = { onOpenChat(contact.id) },
                        onPin = { scope.launch { client.setPinned(contact.id, !contact.pinned) } },
                        onArchive = { scope.launch { client.archiveContact(contact.id) } },
                    )
                }
            }
        }
    }
}

/**
 * Full address book: every friend, not only the ones with existing chats.
 * Picking a contact opens (or starts) its conversation.
 */
@Composable
fun AllContactsScreen(
    client: ToxClient,
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit,
) {
    val contacts by client.contacts.collectAsState()
    var query by remember { mutableStateOf("") }

    val friends = contacts
        .filter { !it.isGroup && !it.blocked }
        .filter { query.isBlank() || it.name.contains(query.trim(), ignoreCase = true) }
        .sortedBy { it.name.lowercase() }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            NodexaTopBar(
                title = "All contacts",
                subtitle = if (friends.isEmpty()) "No contacts yet" else "${friends.size} contacts",
                onBack = onBack,
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                SearchField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = "Search contacts",
                )
            }
            if (friends.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(top = 64.dp), contentAlignment = Alignment.Center) {
                        EmptyState(
                            title = if (query.isBlank()) "No contacts yet" else "No matches for \"$query\"",
                            subtitle = if (query.isBlank()) "Add a friend to start chatting." else "Try a different name.",
                            icon = Icons.Rounded.PersonAdd,
                        )
                    }
                }
            } else {
                items(friends, key = { it.id }) { contact ->
                    GlassCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onOpenChat(contact.id) }
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Avatar(
                                name = contact.displayName,
                                status = contact.connectionStatus,
                                sizeDp = 44.dp,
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
                                }
                                Text(
                                    contact.about.ifBlank { statusLabel(contact.connectionStatus) },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NodexaPalette.TextSoft,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                Icons.Rounded.ChatBubble,
                                contentDescription = "Open chat",
                                tint = NodexaPalette.Teal,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
