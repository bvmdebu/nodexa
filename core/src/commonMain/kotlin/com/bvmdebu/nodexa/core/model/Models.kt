package com.bvmdebu.nodexa.core.model

enum class ConnectionStatus { CONNECTED, CONNECTING, OFFLINE }

enum class MessageState { SENDING, SENT, DELIVERED, READ, FAILED }

enum class MessageKind { TEXT, IMAGE, FILE, VOICE, VIDEO, SYSTEM }

enum class FileTransferState { PENDING, ACTIVE, PAUSED, DONE, CANCELLED, FAILED }

data class Contact(
    val id: String,
    val name: String,
    val lastSeen: Long?,
    val connectionStatus: ConnectionStatus,
    val isGroup: Boolean = false,
    val memberCount: Int = 0,
    val blocked: Boolean = false,
    val archived: Boolean = false,
    val pinned: Boolean = false,
    val muted: Boolean = false,
    /** Status message for friends, or a short description for groups. */
    val about: String = "",
    /** Local alias set by the user; overrides [name] in the UI when present. */
    val alias: String? = null,
    val favorite: Boolean = false,
    /** Avatar preset key synced from the friend's signed profile update. */
    val avatarKey: String? = null,
    /** Pinned group topic (groups only). */
    val topic: String = "",
    /** Welcome message posted when a friend is invited to the group (groups only). */
    val greeting: String = "",
)

/** Name shown in the UI: the user's alias when set, otherwise the profile name. */
val Contact.displayName: String
    get() = alias?.takeIf { it.isNotBlank() } ?: name

/** Presence states shown to friends. */
object Presence {
    const val ONLINE = "Online"
    const val AWAY = "Away"
    const val BUSY = "Busy"
    val options: List<String> = listOf(ONLINE, AWAY, BUSY)
    /** Idle time before presence drops from Online to Away. */
    const val AUTO_AWAY_TIMEOUT_MS: Long = 5 * 60_000L

    fun normalize(raw: String): String =
        options.firstOrNull { it.equals(raw.trim(), ignoreCase = true) } ?: ONLINE

    fun shouldAutoAway(now: Long, lastActivityAt: Long, timeoutMs: Long = AUTO_AWAY_TIMEOUT_MS): Boolean =
        timeoutMs > 0L && lastActivityAt > 0L && now - lastActivityAt >= timeoutMs
}

/** A local Tox identity profile (one savedata instance on the real backend). */
data class ToxProfile(
    val id: String,
    val name: String,
    val about: String = "",
    val toxId: String = "",
    val avatarKey: String = "",
    val presence: String = "Online",
)

data class ChatMessage(
    val id: String,
    val contactId: String,
    val text: String,
    val sentByMe: Boolean,
    val timestamp: Long,
    val state: MessageState,
    val kind: MessageKind = MessageKind.TEXT,
    val attachmentName: String? = null,
    val durationMs: Long? = null,
    val replyToText: String? = null,
    /** Reaction key: love, like, laugh, wow or sad. Null means no reaction. */
    val reaction: String? = null,
    /** Tox peer id of the sender for received group messages. */
    val senderId: String? = null,
    /** Display name of the sender for received group messages. */
    val senderName: String? = null,
)

data class CallRecord(
    val id: String,
    val contactId: String,
    val video: Boolean,
    val outgoing: Boolean,
    val answered: Boolean,
    val durationSeconds: Int,
    val timestamp: Long,
    val conference: Boolean = false,
)

data class FileTransfer(
    val id: String,
    val contactId: String,
    val messageId: String,
    val fileName: String,
    val sizeBytes: Long,
    val progressBytes: Long,
    val incoming: Boolean,
    val state: FileTransferState,
    /** Expected SHA-256 of the file contents (hash-verified transfers). */
    val sha256: String = "",
    /** True once the transfer finished and the hash matched. */
    val verified: Boolean = false,
)

enum class CallState { RINGING, ACTIVE, ENDED }

data class CallInfo(
    val contactId: String,
    val video: Boolean,
    val state: CallState,
    val startedAt: Long? = null,
    val outgoing: Boolean = true,
    val conference: Boolean = false,
    /** For conferences: the other participants (contact ids, or member ids for group calls). */
    val participants: List<String> = emptyList(),
    /** Outgoing call to an offline friend: keep waiting for them until the 30s ring timeout. */
    val waiting: Boolean = false,
)

data class FriendRequest(
    val id: String,
    val publicKey: String,
    val message: String,
    val timestamp: Long,
)

data class PostComment(
    val id: String,
    val postId: String,
    val author: String,
    val text: String,
    val timestamp: Long,
)

data class HubPost(
    val id: String,
    val author: String,
    val text: String,
    val timestamp: Long,
    val likes: Int = 0,
    val likedByMe: Boolean = false,
    /** Empty means shared with all friends; otherwise visible to these contact ids. */
    val audience: List<String> = emptyList(),
    /** "Photo" or "Video" when the post carries a media preview. */
    val mediaLabel: String? = null,
    val views: Int = 0,
    val viewedByMe: Boolean = false,
    val comments: List<PostComment> = emptyList(),
    /** Attachment file name, e.g. photo-1.jpg, clip.mp4, voice-1.m4a or notes.pdf. */
    val attachmentName: String? = null,
    /** Trimmed duration for video/voice attachments (milliseconds). */
    val trimMs: Long? = null,
    /** Optional text markup overlay drawn on media. */
    val markup: String? = null,
    /** SHA-256 fingerprint of the attached media (hash-verified transfer). */
    val mediaSha256: String = "",
    /** Author of the original post when this is a repost. */
    val repostOfAuthor: String? = null,
)

data class Story(
    val id: String,
    val author: String,
    val text: String,
    val timestamp: Long,
    /** "Photo", "Video", "Voice" or "File" when the story carries media. */
    val mediaLabel: String? = null,
    val attachmentName: String? = null,
    val trimMs: Long? = null,
    val markup: String? = null,
    val mediaSha256: String = "",
    /** Saved/downloaded statuses survive the 24-hour expiry. */
    val saved: Boolean = false,
)

data class GroupMember(
    val contactId: String,
    val role: String = "member",
    val name: String = "",
)

data class GroupInvite(
    val id: String,
    val groupId: String,
    val groupName: String,
    val inviterId: String,
    val inviterName: String,
    val timestamp: Long,
)

data class ToxOptions(
    val udpEnabled: Boolean = true,
    val localDiscovery: Boolean = true,
    val proxyHost: String? = null,
    val proxyPort: Int? = null,
    val dataDir: String? = null,
)

/** A Tox DHT bootstrap node: the only external dependency of the app. */
data class BootstrapNode(
    val host: String,
    val port: Int,
    val publicKey: String,
)


/** App-wide preferences (persisted alongside the profile). */
data class NodexaSettings(
    val notificationsEnabled: Boolean = true,
    val showNotificationContent: Boolean = true,
    val enterToSend: Boolean = true,
    val lockEnabled: Boolean = false,
    val biometricEnabled: Boolean = false,
    val compactChatList: Boolean = false,
    val compactMessages: Boolean = false,
    val incognitoKeyboard: Boolean = true,
    val windowSecurity: Boolean = false,
    /** "None", "Images" or "All" — which incoming attachments are accepted automatically. */
    val autoAcceptPolicy: String = "None",
    /** Strip EXIF metadata (location, camera details) from outgoing photos. */
    val stripExif: Boolean = true,
    val autoAcceptRequests: Boolean = false,
    val autoJoinGroupInvites: Boolean = false,
    val disableSocialHub: Boolean = false,
    val udpEnabled: Boolean = true,
    val localDiscovery: Boolean = true,
    val forceUdpOnly: Boolean = false,
    val forceTcpOnly: Boolean = false,
    val hybridMode: Boolean = true,
    /** "Low" (8 kbps), "Normal" (20 kbps) or "High" (64 kbps). */
    val callAudioQuality: String = "Normal",
    /** "Low", "Medium" or "High" encoder preset. */
    val callVideoQuality: String = "Medium",
    /** Start outgoing video calls with the camera muted. */
    val videoStartCameraOff: Boolean = false,
    /** Show call history rows inline in conversations. */
    val callEventsInChat: Boolean = true,    /** Hides the built-in community bootstrap nodes (custom nodes still apply). */
    val communityNodesDisabled: Boolean = false,
    /** Encoded user-added bootstrap nodes, one `host|port|publicKey` per line. */
    val customBootstrapNodes: String = "",
    val batterySaver: Boolean = false,
    val backgroundKeepAlive: Boolean = false,
    val notificationSound: String = "Ping",
    val callRingtone: String = "On & On",
    val chatBackground: String = "Aurora",
    /** "system", "light" or "dark". */
    val themeMode: String = "system",
    /** Persisted Home-Recents dismissal watermarks (survive restarts). */
    val recentsClearAllAt: Long = 0L,
    val recentsCallsSeenAt: Long = 0L,
    val recentsRequestsSeenAt: Long = 0L,
    /** Per-chat last seen message timestamps, `contactId=timestamp` lines. */
    val recentsChatSeen: String = "",
    /** Unsent composer drafts per chat, `contactId=escaped text` lines. */
    val chatDrafts: String = "",
    /** "Online", "Away" or "Busy". */
    val myPresence: String = "Online",
    /** Drop to Away automatically after a period without activity. */
    val autoAway: Boolean = true,
    /** Avatar preset key, empty = generated identicon gradient. */
    val myAvatarKey: String = "",
    /** Encoded local Tox profiles (`encodeProfiles`), persists inactive identities. */
    val profilesData: String = "",
    /** Id of the active profile inside [profilesData]. */
    val activeProfileId: String = "",
    /** Editable quick replies offered when declining an incoming call, one per line. */
    val quickCallReplies: String = DEFAULT_QUICK_CALL_REPLIES,
    /** Show join/leave/role-change system notes inside group chats. */
    val groupSystemMessages: Boolean = true,
    /** Keep cached group member lists across restarts so peers show while offline. */
    val persistGroupPeerlist: Boolean = true,
    /** Feed authors hidden by the user, one name per line. */
    val hiddenHubAuthors: String = "",
    /** Back up only the user's own Social Hub posts (incl. reposts) and statuses; the rest never is. */
    val backupSocialHubSelf: Boolean = false,
    /** Cached community node directory fetched from nodes.tox.chat (`host|port|key` lines). */
    val fetchedCommunityNodes: String = "",
    val communityNodesRefreshedAt: Long = 0L,
    /** "None", "SOCKS5" or "HTTP". */
    val proxyType: String = "None",
    val proxyHost: String = "",
    val proxyPort: Int = 0,
    /** "15s", "30s" or "60s" — re-bootstrap/offline timeout. */
    val reconnectTimeout: String = "30s",
    /** "1 min", "2 min", "5 min" or "Never" — battery-saving idle timeout. */
    val batteryTimeout: String = "2 min",
    val wifiOnly: Boolean = false,
    val confirmCall: Boolean = false,
    val confirmQuit: Boolean = false,
    /** "Small", "Default", "Large" or "Extra large". */
    val fontSize: String = "Default",
    /** "Teal", "Violet", "Sky", "Pink", "Amber" or "Green". */
    val accentColor: String = "Teal",
    /** "System", "English", "Español", "Deutsch", "Français" or "हिन्दी". */
    val language: String = "System",
)

/** Live per-friend transport health (UDP/TCP + latency). */
data class PeerHealth(
    val contactId: String,
    val udp: Boolean,
    val tcp: Boolean,
    val latencyMs: Int,
)

/** A TCP relay from the bootstrap directories and its current status. */
data class RelayStatus(
    val host: String,
    val port: Int,
    val latencyMs: Int,
    val connected: Boolean,
)
