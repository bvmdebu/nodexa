package com.bvmdebu.nodexa.core.store

import com.bvmdebu.nodexa.core.model.AccentColorOptions
import com.bvmdebu.nodexa.core.model.AppLanguages
import com.bvmdebu.nodexa.core.model.AutoAcceptPolicy
import com.bvmdebu.nodexa.core.model.BatteryTimeouts
import com.bvmdebu.nodexa.core.model.CallRecord
import com.bvmdebu.nodexa.core.model.ChatMessage
import com.bvmdebu.nodexa.core.model.ConnectionStatus
import com.bvmdebu.nodexa.core.model.Contact
import com.bvmdebu.nodexa.core.model.FriendRequest
import com.bvmdebu.nodexa.core.model.GroupInvite
import com.bvmdebu.nodexa.core.model.GroupMember
import com.bvmdebu.nodexa.core.model.HubPost
import com.bvmdebu.nodexa.core.model.MessageKind
import com.bvmdebu.nodexa.core.model.MessageState
import com.bvmdebu.nodexa.core.model.NodexaSettings
import com.bvmdebu.nodexa.core.model.PostComment
import com.bvmdebu.nodexa.core.model.Presence
import com.bvmdebu.nodexa.core.model.ProxyTypes
import com.bvmdebu.nodexa.core.model.ReconnectTimeouts
import com.bvmdebu.nodexa.core.model.Story
import com.bvmdebu.nodexa.core.model.FontSizes

/**
 * Escapable record serialisation for [NodexaSnapshot], shared by the encrypted
 * local database. Plaintext only ever exists in memory between [encode] and
 * the cipher wrapper, so no field is written unprotected.
 */
object SnapshotCodec {

    private const val RECORD = '\u001E'
    private const val FIELD = '\u001F'
    private const val ESCAPE = '\u001D'
    private const val VERSION = "nodexa-snapshot-v1"

    fun encode(snapshot: NodexaSnapshot): String = buildString {
        fun value(vararg parts: String?) =
            parts.joinToString(FIELD.toString()) { escape(it ?: "") }

        append(escape(VERSION)); append(RECORD)
        append(escape(snapshot.myName)); append(RECORD)
        append(escape(snapshot.myAbout)); append(RECORD)
        append(snapshot.hubDataBytes); append(RECORD)

        append(S_CONTACTS); append(RECORD)
        snapshot.contacts.forEach { c ->
            append(
                value(
                    c.id, c.name, c.lastSeen?.toString(), c.connectionStatus.name,
                    c.isGroup.toString(), c.memberCount.toString(), c.blocked.toString(),
                    c.archived.toString(), c.pinned.toString(), c.muted.toString(), c.about,
                    c.alias, c.favorite.toString(), c.avatarKey, c.topic, c.greeting,
                ),
            )
            append(RECORD)
        }

        append(S_MESSAGES); append(RECORD)
        snapshot.messages.forEach { (contactId, messages) ->
            append(escape(contactId)); append(RECORD)
            messages.forEach { m ->
                append(
                    value(
                        m.id, m.text, m.sentByMe.toString(), m.timestamp.toString(),
                        m.state.name, m.kind.name, m.attachmentName,
                        m.durationMs?.toString(), m.replyToText, m.reaction,
                        m.senderId, m.senderName,
                    ),
                )
                append(RECORD)
            }
        }

        append(S_REQUESTS); append(RECORD)
        snapshot.friendRequests.forEach { r ->
            append(value(r.id, r.publicKey, r.message, r.timestamp.toString()))
            append(RECORD)
        }

        append(S_POSTS); append(RECORD)
        snapshot.hubPosts.forEach { p ->
            append(
                value(
                    p.id, p.author, p.text, p.timestamp.toString(), p.likes.toString(),
                    p.likedByMe.toString(), p.audience.joinToString(","), p.mediaLabel,
                    p.views.toString(), p.viewedByMe.toString(),
                    p.attachmentName, p.trimMs?.toString(), p.markup, p.mediaSha256, p.repostOfAuthor,
                ),
            )
            append(RECORD)
            p.comments.forEach { c ->
                append(value("c", c.id, c.author, c.text, c.timestamp.toString()))
                append(RECORD)
            }
        }

        append(S_STORIES); append(RECORD)
        snapshot.stories.forEach { s ->
            append(
                value(
                    s.id, s.author, s.text, s.timestamp.toString(), s.mediaLabel,
                    s.attachmentName, s.trimMs?.toString(), s.markup, s.mediaSha256, s.saved.toString(),
                ),
            )
            append(RECORD)
        }

        append(S_CALLS); append(RECORD)
        snapshot.callLog.forEach { r ->
            append(
                value(
                    r.id, r.contactId, r.video.toString(), r.outgoing.toString(),
                    r.answered.toString(), r.durationSeconds.toString(), r.timestamp.toString(),
                    r.conference.toString(),
                ),
            )
            append(RECORD)
        }

        append(S_UNREAD); append(RECORD)
        snapshot.unread.forEach { (key, value) -> append(escape("$key=$value")); append(RECORD) }

        append(S_GROUPS); append(RECORD)
        snapshot.groupMembers.forEach { (groupId, members) ->
            members.forEach { m ->
                append(value(groupId, m.contactId, m.role, m.name))
                append(RECORD)
            }
        }

        append(S_INVITES); append(RECORD)
        snapshot.groupInvites.forEach { i ->
            append(value(i.id, i.groupId, i.groupName, i.inviterId, i.inviterName, i.timestamp.toString()))
            append(RECORD)
        }

        append(S_SETTINGS); append(RECORD)
        snapshot.settings.fieldMap().forEach { (key, value) ->
            append(escape("$key=$value")); append(RECORD)
        }
    }

    fun decode(text: String): NodexaSnapshot {
        val records = splitRecords(text)
        require(records.isNotEmpty() && unescape(records[0]) == VERSION) { "unknown snapshot version" }
        var index = 1
        val myName = unescape(records[index++])
        val myAbout = unescape(records[index++])
        val hubDataBytes = records[index++].toLongOrNull() ?: 0L

        fun section(name: String): List<String> {
            var cursor = index
            while (cursor < records.size && records[cursor] != name) cursor++
            require(cursor < records.size) { "missing snapshot section" }
            val rows = mutableListOf<String>()
            cursor++
            while (cursor < records.size && !isHeader(records[cursor])) rows += records[cursor++]
            index = cursor
            return rows
        }

        val contacts = section(S_CONTACTS).map { raw ->
            val f = fields(raw).map { unescape(it) }
            Contact(
                id = f[0], name = f[1],
                lastSeen = f[2].toLongOrNull(),
                connectionStatus = ConnectionStatus.valueOf(f[3]),
                isGroup = f[4].toBoolean(), memberCount = f[5].toIntOrNull() ?: 0, blocked = f[6].toBoolean(),
                archived = f[7].toBoolean(), pinned = f[8].toBoolean(), muted = f[9].toBoolean(), about = f[10],
                alias = f.getOrNull(11)?.ifEmpty { null },
                favorite = f.getOrNull(12)?.toBoolean() ?: false,
                avatarKey = f.getOrNull(13)?.ifEmpty { null },
                topic = f.getOrNull(14) ?: "",
                greeting = f.getOrNull(15) ?: "",
            )
        }

        val messages = mutableMapOf<String, MutableList<ChatMessage>>()
        var currentContact: String? = null
        section(S_MESSAGES).forEach { raw ->
            val f = fields(raw).map { unescape(it) }
            if (f.size == 10 || f.size == 12) {
                val target = currentContact ?: error("message before its contact")
                messages.getOrPut(target) { mutableListOf() } += ChatMessage(
                    id = f[0], contactId = target, text = f[1], sentByMe = f[2].toBoolean(), timestamp = f[3].toLong(),
                    state = MessageState.valueOf(f[4]), kind = MessageKind.valueOf(f[5]),
                    attachmentName = f[6].ifEmpty { null }, durationMs = f[7].toLongOrNull(),
                    replyToText = f[8].ifEmpty { null }, reaction = f[9].ifEmpty { null },
                    senderId = f.getOrNull(10)?.ifEmpty { null },
                    senderName = f.getOrNull(11)?.ifEmpty { null },
                )
            } else {
                currentContact = f.first()
                messages.getOrPut(currentContact!!) { mutableListOf() }
            }
        }

        val requests = section(S_REQUESTS).map { raw ->
            val f = fields(raw).map { unescape(it) }
            FriendRequest(f[0], f[1], f[2], f[3].toLong())
        }

        val posts = mutableListOf<HubPost>()
        section(S_POSTS).forEach { raw ->
            val f = fields(raw).map { unescape(it) }
            when (f.size) {
                10, 15 -> posts += HubPost(
                    id = f[0], author = f[1], text = f[2], timestamp = f[3].toLong(),
                    likes = f[4].toIntOrNull() ?: 0, likedByMe = f[5].toBoolean(),
                    audience = f[6].split(",").filter { it.isNotEmpty() },
                    mediaLabel = f[7].ifEmpty { null }, views = f[8].toIntOrNull() ?: 0,
                    viewedByMe = f[9].toBoolean(),
                    attachmentName = f.getOrNull(10)?.ifEmpty { null },
                    trimMs = f.getOrNull(11)?.toLongOrNull(),
                    markup = f.getOrNull(12)?.ifEmpty { null },
                    mediaSha256 = f.getOrNull(13) ?: "",
                    repostOfAuthor = f.getOrNull(14)?.ifEmpty { null },
                )
                else -> {
                    val post = posts.lastOrNull() ?: error("comment before its post")
                    posts[posts.lastIndex] = post.copy(
                        comments = post.comments +
                            PostComment(f[1], post.id, f[2], f[3], f[4].toLong()),
                    )
                }
            }
        }

        val stories = section(S_STORIES).map { raw ->
            val f = fields(raw).map { unescape(it) }
            Story(
                id = f[0],
                author = f[1],
                text = f[2],
                timestamp = f[3].toLong(),
                mediaLabel = f[4].ifEmpty { null },
                attachmentName = f.getOrNull(5)?.ifEmpty { null },
                trimMs = f.getOrNull(6)?.toLongOrNull(),
                markup = f.getOrNull(7)?.ifEmpty { null },
                mediaSha256 = f.getOrNull(8) ?: "",
                saved = f.getOrNull(9)?.toBoolean() ?: false,
            )
        }

        val callLog = section(S_CALLS).map { raw ->
            val f = fields(raw).map { unescape(it) }
            CallRecord(
                id = f[0], contactId = f[1], video = f[2].toBoolean(), outgoing = f[3].toBoolean(),
                answered = f[4].toBoolean(),
                durationSeconds = f[5].toIntOrNull() ?: 0,
                timestamp = f[6].toLongOrNull() ?: 0L, conference = f[7].toBoolean(),
            )
        }

        val unread = mutableMapOf<String, Int>()
        section(S_UNREAD).forEach { raw ->
            val pair = unescape(raw)
            val at = pair.indexOf('=')
            if (at >= 0) unread[pair.take(at)] = (pair.drop(at + 1).toIntOrNull() ?: 0)
        }

        val groupMembers = mutableMapOf<String, MutableList<GroupMember>>()
        section(S_GROUPS).forEach { raw ->
            val f = fields(raw).map { unescape(it) }
            groupMembers.getOrPut(f[0]) { mutableListOf() } += GroupMember(f[1], f[2], f[3])
        }

        val invites = section(S_INVITES).map { raw ->
            val f = fields(raw).map { unescape(it) }
            GroupInvite(f[0], f[1], f[2], f[3], f[4], f[5].toLongOrNull() ?: 0L)
        }

        val settingsMap = mutableMapOf<String, String>()
        section(S_SETTINGS).forEach { raw ->
            val pair = unescape(raw)
            val at = pair.indexOf('=')
            if (at >= 0) settingsMap[pair.take(at)] = pair.drop(at + 1)
        }

        return NodexaSnapshot(
            contacts = contacts,
            messages = messages,
            friendRequests = requests,
            hubPosts = posts,
            stories = stories,
            callLog = callLog,
            unread = unread,
            myName = myName,
            myAbout = myAbout,
            groupMembers = groupMembers,
            groupInvites = invites,
            settings = settingsFromFieldMap(settingsMap),
            hubDataBytes = hubDataBytes,
        )
    }

    private val headers = setOf(S_CONTACTS, S_MESSAGES, S_REQUESTS, S_POSTS, S_STORIES, S_CALLS, S_UNREAD, S_GROUPS, S_INVITES, S_SETTINGS)

    private fun isHeader(raw: String): Boolean = raw in headers

    private fun splitRecords(text: String): List<String> {
        val out = mutableListOf<String>()
        val sb = StringBuilder()
        var escaping = false
        for (ch in text) {
            when {
                escaping -> { sb.append(ESCAPE); sb.append(ch); escaping = false }
                ch == ESCAPE -> escaping = true
                ch == RECORD -> { out += sb.toString(); sb.clear() }
                else -> sb.append(ch)
            }
        }
        if (sb.isNotEmpty()) out += sb.toString()
        return out
    }

    private fun fields(record: String): List<String> {
        val out = mutableListOf<String>()
        val sb = StringBuilder()
        var escaping = false
        for (ch in record) {
            when {
                escaping -> { sb.append(ESCAPE); sb.append(ch); escaping = false }
                ch == ESCAPE -> escaping = true
                ch == FIELD -> { out += sb.toString(); sb.clear() }
                else -> sb.append(ch)
            }
        }
        out += sb.toString()
        return out
    }

    private fun escape(value: String): String {
        val sb = StringBuilder(value.length + 8)
        for (ch in value) {
            when (ch) {
                '\\' -> sb.append(ESCAPE).append('\\')
                '\n' -> sb.append(ESCAPE).append('n')
                RECORD -> sb.append(ESCAPE).append('r')
                FIELD -> sb.append(ESCAPE).append('f')
                ESCAPE -> sb.append(ESCAPE).append(ESCAPE)
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun unescape(value: String): String {
        val sb = StringBuilder(value.length)
        var escaping = false
        for (ch in value) {
            when {
                escaping -> {
                    sb.append(
                        when (ch) {
                            '\\' -> '\\'; 'n' -> '\n'; 'r' -> RECORD; 'f' -> FIELD; else -> ch
                        },
                    )
                    escaping = false
                }
                ch == ESCAPE -> escaping = true
                else -> sb.append(ch)
            }
        }
        if (escaping) sb.append(ESCAPE)
        return sb.toString()
    }

    internal const val S_CONTACTS = "#contacts"
    internal const val S_MESSAGES = "#messages"
    internal const val S_REQUESTS = "#requests"
    internal const val S_POSTS = "#posts"
    internal const val S_STORIES = "#stories"
    internal const val S_CALLS = "#calls"
    internal const val S_UNREAD = "#unread"
    internal const val S_GROUPS = "#groups"
    internal const val S_INVITES = "#invites"
    internal const val S_SETTINGS = "#settings"
}

/** Settings serialisation for the snapshot codec (mirrors the plaintext map). */
fun NodexaSettings.fieldMap(): Map<String, String> = mapOf(
    "notificationsEnabled" to notificationsEnabled.toString(),
    "showNotificationContent" to showNotificationContent.toString(),
    "enterToSend" to enterToSend.toString(),
    "lockEnabled" to lockEnabled.toString(),
    "biometricEnabled" to biometricEnabled.toString(),
    "compactChatList" to compactChatList.toString(),
    "compactMessages" to compactMessages.toString(),
    "incognitoKeyboard" to incognitoKeyboard.toString(),
    "windowSecurity" to windowSecurity.toString(),
    "autoAcceptPolicy" to autoAcceptPolicy,
    "stripExif" to stripExif.toString(),
    "autoAcceptRequests" to autoAcceptRequests.toString(),
    "autoJoinGroupInvites" to autoJoinGroupInvites.toString(),
    "disableSocialHub" to disableSocialHub.toString(),
    "udpEnabled" to udpEnabled.toString(),
    "localDiscovery" to localDiscovery.toString(),
    "forceUdpOnly" to forceUdpOnly.toString(),
    "forceTcpOnly" to forceTcpOnly.toString(),
    "hybridMode" to hybridMode.toString(),
    "callAudioQuality" to callAudioQuality,
    "callVideoQuality" to callVideoQuality,
    "videoStartCameraOff" to videoStartCameraOff.toString(),
    "callEventsInChat" to callEventsInChat.toString(),
    "communityNodesDisabled" to communityNodesDisabled.toString(),
    "customBootstrapNodes" to customBootstrapNodes,
    "batterySaver" to batterySaver.toString(),
    "backgroundKeepAlive" to backgroundKeepAlive.toString(),
    "notificationSound" to notificationSound,
    "callRingtone" to callRingtone,
    "chatBackground" to chatBackground,
    "themeMode" to themeMode,
    "recentsClearAllAt" to recentsClearAllAt.toString(),
    "recentsCallsSeenAt" to recentsCallsSeenAt.toString(),
    "recentsRequestsSeenAt" to recentsRequestsSeenAt.toString(),
    "recentsChatSeen" to recentsChatSeen,
    "chatDrafts" to chatDrafts,
    "myPresence" to myPresence,
    "autoAway" to autoAway.toString(),
    "myAvatarKey" to myAvatarKey,
    "profilesData" to profilesData,
    "activeProfileId" to activeProfileId,
    "quickCallReplies" to quickCallReplies,
    "groupSystemMessages" to groupSystemMessages.toString(),
    "persistGroupPeerlist" to persistGroupPeerlist.toString(),
    "hiddenHubAuthors" to hiddenHubAuthors,
    "backupSocialHubSelf" to backupSocialHubSelf.toString(),
    "fetchedCommunityNodes" to fetchedCommunityNodes,
    "communityNodesRefreshedAt" to communityNodesRefreshedAt.toString(),
    "proxyType" to proxyType,
    "proxyHost" to proxyHost,
    "proxyPort" to proxyPort.toString(),
    "reconnectTimeout" to reconnectTimeout,
    "batteryTimeout" to batteryTimeout,
    "wifiOnly" to wifiOnly.toString(),
    "confirmCall" to confirmCall.toString(),
    "confirmQuit" to confirmQuit.toString(),
    "fontSize" to fontSize,
    "accentColor" to accentColor,
    "language" to language,
)

fun settingsFromFieldMap(map: Map<String, String>): NodexaSettings {
    val defaults = NodexaSettings()
    fun bool(key: String, fallback: Boolean): Boolean = when (map[key]) {
        "true" -> true
        "false" -> false
        else -> fallback
    }
    return NodexaSettings(
        notificationsEnabled = bool("notificationsEnabled", defaults.notificationsEnabled),
        showNotificationContent = bool("showNotificationContent", defaults.showNotificationContent),
        enterToSend = bool("enterToSend", defaults.enterToSend),
        lockEnabled = bool("lockEnabled", defaults.lockEnabled),
        biometricEnabled = bool("biometricEnabled", defaults.biometricEnabled),
        compactChatList = bool("compactChatList", defaults.compactChatList),
        compactMessages = bool("compactMessages", defaults.compactMessages),
        incognitoKeyboard = bool("incognitoKeyboard", defaults.incognitoKeyboard),
        windowSecurity = bool("windowSecurity", defaults.windowSecurity),
        autoAcceptPolicy = map["autoAcceptPolicy"]?.let { AutoAcceptPolicy.normalize(it) }
            ?: if (map["autoDownloadMedia"] == "true") AutoAcceptPolicy.ALL else defaults.autoAcceptPolicy,
        stripExif = bool("stripExif", defaults.stripExif),
        autoAcceptRequests = bool("autoAcceptRequests", defaults.autoAcceptRequests),
        autoJoinGroupInvites = bool("autoJoinGroupInvites", defaults.autoJoinGroupInvites),
        disableSocialHub = bool("disableSocialHub", defaults.disableSocialHub),
        udpEnabled = bool("udpEnabled", defaults.udpEnabled),
        localDiscovery = bool("localDiscovery", defaults.localDiscovery),
        forceUdpOnly = bool("forceUdpOnly", defaults.forceUdpOnly),
        forceTcpOnly = bool("forceTcpOnly", defaults.forceTcpOnly),
        hybridMode = bool("hybridMode", defaults.hybridMode),
        callAudioQuality = map["callAudioQuality"] ?: defaults.callAudioQuality,
        callVideoQuality = map["callVideoQuality"] ?: defaults.callVideoQuality,
        videoStartCameraOff = bool("videoStartCameraOff", defaults.videoStartCameraOff),
        callEventsInChat = bool("callEventsInChat", defaults.callEventsInChat),
        communityNodesDisabled = bool("communityNodesDisabled", defaults.communityNodesDisabled),
        customBootstrapNodes = map["customBootstrapNodes"] ?: defaults.customBootstrapNodes,
        batterySaver = bool("batterySaver", defaults.batterySaver),
        backgroundKeepAlive = bool("backgroundKeepAlive", defaults.backgroundKeepAlive),
        notificationSound = map["notificationSound"] ?: defaults.notificationSound,
        callRingtone = map["callRingtone"] ?: defaults.callRingtone,
        chatBackground = map["chatBackground"] ?: defaults.chatBackground,
        themeMode = map["themeMode"] ?: defaults.themeMode,
        recentsClearAllAt = map["recentsClearAllAt"]?.toLongOrNull() ?: defaults.recentsClearAllAt,
        recentsCallsSeenAt = map["recentsCallsSeenAt"]?.toLongOrNull() ?: defaults.recentsCallsSeenAt,
        recentsRequestsSeenAt = map["recentsRequestsSeenAt"]?.toLongOrNull() ?: defaults.recentsRequestsSeenAt,
        recentsChatSeen = map["recentsChatSeen"] ?: defaults.recentsChatSeen,
        chatDrafts = map["chatDrafts"] ?: defaults.chatDrafts,
        myPresence = Presence.normalize(map["myPresence"] ?: defaults.myPresence),
        autoAway = bool("autoAway", defaults.autoAway),
        myAvatarKey = map["myAvatarKey"] ?: defaults.myAvatarKey,
        profilesData = map["profilesData"] ?: defaults.profilesData,
        activeProfileId = map["activeProfileId"] ?: defaults.activeProfileId,
        quickCallReplies = map["quickCallReplies"] ?: defaults.quickCallReplies,
        groupSystemMessages = bool("groupSystemMessages", defaults.groupSystemMessages),
        persistGroupPeerlist = bool("persistGroupPeerlist", defaults.persistGroupPeerlist),
        hiddenHubAuthors = map["hiddenHubAuthors"] ?: defaults.hiddenHubAuthors,
        backupSocialHubSelf = bool("backupSocialHubSelf", defaults.backupSocialHubSelf),
        fetchedCommunityNodes = map["fetchedCommunityNodes"] ?: defaults.fetchedCommunityNodes,
        communityNodesRefreshedAt = map["communityNodesRefreshedAt"]?.toLongOrNull() ?: defaults.communityNodesRefreshedAt,
        proxyType = ProxyTypes.normalize(map["proxyType"] ?: defaults.proxyType),
        proxyHost = map["proxyHost"] ?: defaults.proxyHost,
        proxyPort = map["proxyPort"]?.toIntOrNull() ?: defaults.proxyPort,
        reconnectTimeout = ReconnectTimeouts.normalize(map["reconnectTimeout"] ?: defaults.reconnectTimeout),
        batteryTimeout = BatteryTimeouts.normalize(map["batteryTimeout"] ?: defaults.batteryTimeout),
        wifiOnly = bool("wifiOnly", defaults.wifiOnly),
        confirmCall = bool("confirmCall", defaults.confirmCall),
        confirmQuit = bool("confirmQuit", defaults.confirmQuit),
        fontSize = FontSizes.normalize(map["fontSize"] ?: defaults.fontSize),
        accentColor = AccentColorOptions.normalize(map["accentColor"] ?: defaults.accentColor),
        language = AppLanguages.normalize(map["language"] ?: defaults.language),
    )
}


/** Serialises per-chat Recents seen timestamps (`contactId=timestamp` lines). */
fun encodeChatSeenMarks(marks: Map<String, Long>): String =
    marks.entries.joinToString("\n") { "${it.key}=${it.value}" }

/** Parses the persisted per-chat Recents seen timestamps. */
fun decodeChatSeenMarks(text: String): Map<String, Long> =
    text.lineSequence().mapNotNull { line ->
        val idx = line.indexOf('=')
        if (idx <= 0) return@mapNotNull null
        val ts = line.substring(idx + 1).toLongOrNull() ?: return@mapNotNull null
        line.substring(0, idx) to ts
    }.toMap()


/** Serialises unsent chat drafts (`contactId=escaped text` lines). */
fun encodeChatDrafts(drafts: Map<String, String>): String =
    drafts.entries
        .filter { it.value.isNotEmpty() }
        .joinToString("\n") { "${it.key}=${escapeDraft(it.value)}" }

/** Parses persisted chat drafts. */
fun decodeChatDrafts(text: String): Map<String, String> =
    text.lineSequence().mapNotNull { line ->
        val idx = line.indexOf('=')
        if (idx <= 0) return@mapNotNull null
        line.substring(0, idx) to unescapeDraft(line.substring(idx + 1))
    }.toMap()

private fun escapeDraft(value: String): String {
    val sb = StringBuilder(value.length + 8)
    for (ch in value) {
        when (ch) {
            '\\' -> sb.append("\\\\")
            '\n' -> sb.append("\\n")
            else -> sb.append(ch)
        }
    }
    return sb.toString()
}

private fun unescapeDraft(value: String): String {
    val sb = StringBuilder(value.length)
    var i = 0
    while (i < value.length) {
        val ch = value[i]
        if (ch == '\\' && i + 1 < value.length) {
            when (value[i + 1]) {
                'n' -> sb.append('\n')
                '\\' -> sb.append('\\')
                else -> sb.append(value[i + 1])
            }
            i += 2
        } else {
            sb.append(ch)
            i++
        }
    }
    return sb.toString()
}
