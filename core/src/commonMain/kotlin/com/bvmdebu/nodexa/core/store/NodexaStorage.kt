package com.bvmdebu.nodexa.core.store

import com.bvmdebu.nodexa.core.crypto.NodexaCrypto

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

/** A full in-memory view of persisted app state. */
data class NodexaSnapshot(
    val contacts: List<Contact>,
    val messages: Map<String, List<ChatMessage>>,
    val friendRequests: List<FriendRequest>,
    val hubPosts: List<HubPost>,
    val stories: List<Story>,
    val callLog: List<CallRecord>,
    val unread: Map<String, Int>,
    val myName: String,
    val myAbout: String,
    val groupMembers: Map<String, List<GroupMember>> = emptyMap(),
    val groupInvites: List<GroupInvite> = emptyList(),
    val settings: NodexaSettings = NodexaSettings(),
    val hubDataBytes: Long = 0L,
)

/** Persistence seam: SQL on Android/Desktop, in-memory on the render target. */
interface NodexaStorage {
    /** True when data survives app restarts. */
    val persistent: Boolean
    fun load(): NodexaSnapshot?
    fun save(snapshot: NodexaSnapshot)
}

/** Pure-Kotlin storage used where no database is available (wasm render target). */
class InMemoryNodexaStorage : NodexaStorage, SecureStorage by InMemorySecureStorage() {
    override val persistent: Boolean = false
    private var snapshot: NodexaSnapshot? = null

    override fun load(): NodexaSnapshot? = snapshot

    override fun save(snapshot: NodexaSnapshot) {
        this.snapshot = snapshot
    }
}

/** SQLDelight-backed storage; holds the whole app state and rewrites it on save. */
class SqlNodexaStorage(private val db: NodexaDb) : NodexaStorage, SecureStorage {

    override val persistent: Boolean = true

    /** Session data key; null while the database is encrypted and locked. */
    private var dek: ByteArray? = null

    override fun load(): NodexaSnapshot? {
        if (isEncrypted()) {
            val key = dek ?: return null
            val blob = readSecure(SecureKeys.SNAPSHOT) ?: return null
            return try {
                SnapshotCodec.decode(NodexaCrypto.decrypt(key, blob).decodeToString())
            } catch (_: IllegalArgumentException) {
                null
            }
        }
        return loadPlaintext()
    }

    private fun loadPlaintext(): NodexaSnapshot? {
        val q = db.nodexaDbQueries
        val rows = q.selectAllContacts().executeAsList()
        val contacts = rows.map { row ->
            Contact(
                id = row.id,
                name = row.name,
                lastSeen = row.lastSeen,
                connectionStatus = enumOrDefault(row.connectionStatus, ConnectionStatus.OFFLINE),
                isGroup = row.isGroup == 1L,
                memberCount = row.memberCount.toInt(),
                blocked = row.blocked == 1L,
                archived = row.archived == 1L,
                pinned = row.pinned == 1L,
                muted = row.muted == 1L,
                about = row.about,
                alias = row.alias,
                favorite = row.favorite == 1L,
                avatarKey = row.avatarKey,
                topic = row.topic,
                greeting = row.greeting,
            )
        }
        if (contacts.isEmpty()) return null
        val messages = contacts.associate { contact ->
            contact.id to q.selectMessagesForContact(contact.id).executeAsList().map { row ->
                ChatMessage(
                    id = row.id,
                    contactId = row.contactId,
                    text = row.text,
                    sentByMe = row.sentByMe == 1L,
                    timestamp = row.timestamp,
                    state = enumOrDefault(row.state, MessageState.SENT),
                    kind = enumOrDefault(row.kind, MessageKind.TEXT),
                    attachmentName = row.attachmentName,
                    durationMs = row.durationMs,
                    replyToText = row.replyToText,
                    reaction = row.reaction,
                    senderId = row.senderId,
                    senderName = row.senderName,
                )
            }
        }
        val settingRows = q.selectSettings().executeAsList()
        val settingMap = settingRows.associate { it.key to it.value_ }
        val groupMembers = q.selectGroupMembers().executeAsList()
            .groupBy { it.groupId }
            .mapValues { (_, members) ->
                members.map { GroupMember(contactId = it.contactId, role = it.role, name = it.name) }
            }
        return NodexaSnapshot(
            contacts = contacts,
            messages = messages,
            friendRequests = q.selectFriendRequests().executeAsList().map { row ->
                FriendRequest(row.id, row.publicKey, row.message, row.timestamp)
            },
            hubPosts = q.selectHubPosts().executeAsList().map { row ->
                HubPost(
                    id = row.id,
                    author = row.author,
                    text = row.text,
                    timestamp = row.timestamp,
                    likes = row.likes.toInt(),
                    likedByMe = row.likedByMe == 1L,
                    audience = row.audience.split(",").filter { it.isNotBlank() },
                    mediaLabel = row.mediaLabel,
                    views = row.views.toInt(),
                    viewedByMe = row.viewedByMe == 1L,
                    attachmentName = row.attachmentName,
                    trimMs = row.trimMs,
                    markup = row.markup,
                    mediaSha256 = row.mediaSha256,
                    repostOfAuthor = row.repostOfAuthor,
                    comments = q.selectCommentsForPost(row.id).executeAsList().map { comment ->
                        PostComment(comment.id, comment.postId, comment.author, comment.text, comment.timestamp)
                    },
                )
            },
            stories = q.selectStories().executeAsList().map { row ->
                Story(
                    id = row.id,
                    author = row.author,
                    text = row.text,
                    timestamp = row.timestamp,
                    mediaLabel = row.mediaLabel,
                    attachmentName = row.attachmentName,
                    trimMs = row.trimMs,
                    markup = row.markup,
                    mediaSha256 = row.mediaSha256,
                    saved = row.saved == 1L,
                )
            },
            callLog = q.selectCallRecords().executeAsList().map { row ->
                CallRecord(
                    id = row.id,
                    contactId = row.contactId,
                    video = row.video == 1L,
                    outgoing = row.outgoing == 1L,
                    answered = row.answered == 1L,
                    durationSeconds = row.durationSeconds.toInt(),
                    timestamp = row.timestamp,
                    conference = row.conference == 1L,
                )
            },
            unread = rows.associate { it.id to it.unreadCount.toInt() }.filterValues { it > 0 },
            myName = settingMap["myName"] ?: "",
            myAbout = settingMap["myAbout"] ?: "Available on Nodexa",
            groupMembers = groupMembers,
            groupInvites = q.selectGroupInvites().executeAsList().map { row ->
                GroupInvite(row.id, row.groupId, row.groupName, row.inviterId, row.inviterName, row.timestamp)
            },
            settings = settingsFromMap(settingMap),
            hubDataBytes = settingMap["hubDataBytes"]?.toLongOrNull() ?: 0L,
        )
    }

    override fun save(snapshot: NodexaSnapshot) {
        if (isEncrypted()) {
            val key = dek ?: return
            val bytes = SnapshotCodec.encode(snapshot).encodeToByteArray()
            writeSecure(SecureKeys.SNAPSHOT, NodexaCrypto.encrypt(key, bytes))
            return
        }
        savePlaintext(snapshot)
    }

    private fun savePlaintext(snapshot: NodexaSnapshot) {
        val q = db.nodexaDbQueries
        q.transaction {
            q.deleteAllMessages()
            q.deleteAllContacts()
            q.deleteAllFriendRequests()
            q.deleteAllComments()
            q.deleteAllHubPosts()
            q.deleteAllStories()
            q.deleteAllCallRecords()
            q.deleteAllGroupMembers()
            q.deleteAllGroupInvites()
            q.deleteAllSettings()

            snapshot.contacts.forEach { contact ->
                q.upsertContact(
                    id = contact.id,
                    name = contact.name,
                    lastSeen = contact.lastSeen,
                    connectionStatus = contact.connectionStatus.name,
                    isGroup = if (contact.isGroup) 1L else 0L,
                    memberCount = contact.memberCount.toLong(),
                    blocked = if (contact.blocked) 1L else 0L,
                    archived = if (contact.archived) 1L else 0L,
                    unreadCount = (snapshot.unread[contact.id] ?: 0).toLong(),
                    pinned = if (contact.pinned) 1L else 0L,
                    muted = if (contact.muted) 1L else 0L,
                    about = contact.about,
                    alias = contact.alias,
                    favorite = if (contact.favorite) 1L else 0L,
                    avatarKey = contact.avatarKey,
                    topic = contact.topic,
                    greeting = contact.greeting,
                )
                snapshot.messages[contact.id].orEmpty().forEach { message ->
                    q.insertMessage(
                        id = message.id,
                        contactId = message.contactId,
                        text = message.text,
                        sentByMe = if (message.sentByMe) 1L else 0L,
                        timestamp = message.timestamp,
                        state = message.state.name,
                        kind = message.kind.name,
                        attachmentName = message.attachmentName,
                        durationMs = message.durationMs,
                        replyToText = message.replyToText,
                        reaction = message.reaction,
                        senderId = message.senderId,
                        senderName = message.senderName,
                    )
                }
            }
            snapshot.friendRequests.forEach { request ->
                q.insertFriendRequest(request.id, request.publicKey, request.message, request.timestamp)
            }
            snapshot.hubPosts.forEach { post ->
                q.insertHubPost(
                    id = post.id,
                    author = post.author,
                    text = post.text,
                    timestamp = post.timestamp,
                    likes = post.likes.toLong(),
                    likedByMe = if (post.likedByMe) 1L else 0L,
                    audience = post.audience.joinToString(","),
                    mediaLabel = post.mediaLabel,
                    views = post.views.toLong(),
                    viewedByMe = if (post.viewedByMe) 1L else 0L,
                    attachmentName = post.attachmentName,
                    trimMs = post.trimMs,
                    markup = post.markup,
                    mediaSha256 = post.mediaSha256,
                    repostOfAuthor = post.repostOfAuthor,
                )
                post.comments.forEach { comment ->
                    q.insertComment(comment.id, comment.postId, comment.author, comment.text, comment.timestamp)
                }
            }
            snapshot.stories.forEach { story ->
                q.insertStory(
                    story.id,
                    story.author,
                    story.text,
                    story.timestamp,
                    story.mediaLabel,
                    story.attachmentName,
                    story.trimMs,
                    story.markup,
                    story.mediaSha256,
                    if (story.saved) 1L else 0L,
                )
            }
            snapshot.callLog.forEach { record ->
                q.insertCallRecord(
                    id = record.id,
                    contactId = record.contactId,
                    video = if (record.video) 1L else 0L,
                    outgoing = if (record.outgoing) 1L else 0L,
                    answered = if (record.answered) 1L else 0L,
                    durationSeconds = record.durationSeconds.toLong(),
                    timestamp = record.timestamp,
                    conference = if (record.conference) 1L else 0L,
                )
            }
            snapshot.groupMembers.forEach { (groupId, members) ->
                members.forEach { member ->
                    q.insertGroupMember(groupId, member.contactId, member.role, member.name)
                }
            }
            snapshot.groupInvites.forEach { invite ->
                q.insertGroupInvite(invite.id, invite.groupId, invite.groupName, invite.inviterId, invite.inviterName, invite.timestamp)
            }
            val settingMap = snapshot.settings.toMap().toMutableMap()
            settingMap["myName"] = snapshot.myName
            settingMap["myAbout"] = snapshot.myAbout
            settingMap["hubDataBytes"] = snapshot.hubDataBytes.toString()
            settingMap.forEach { (key, value) -> q.insertSetting(key, value) }
        }
    }

    // ---- SecureStorage: PIN app lock + encrypted local database ----

    private fun readSecure(key: String): ByteArray? =
        db.nodexaDbQueries.selectSecureValues().executeAsList()
            .firstOrNull { it.key == key }?.value_

    private fun writeSecure(key: String, value: ByteArray) {
        db.nodexaDbQueries.insertSecureValue(key, value)
    }

    private fun deleteSecure(key: String) {
        db.nodexaDbQueries.deleteSecureValue(key)
    }

    private fun wipePlaintext() {
        val q = db.nodexaDbQueries
        q.transaction {
            q.deleteAllMessages()
            q.deleteAllContacts()
            q.deleteAllFriendRequests()
            q.deleteAllComments()
            q.deleteAllHubPosts()
            q.deleteAllStories()
            q.deleteAllCallRecords()
            q.deleteAllGroupMembers()
            q.deleteAllGroupInvites()
            q.deleteAllSettings()
        }
    }

    override fun isEncrypted(): Boolean = readSecure(SecureKeys.WRAPPED_DEK) != null

    override fun isUnlocked(): Boolean = dek != null

    override fun hasPin(): Boolean =
        readSecure(SecureKeys.PIN_SALT) != null && readSecure(SecureKeys.PIN_VERIFIER) != null

    override fun setPin(pin: String): Boolean {
        val salt = NodexaCrypto.randomBytes(NodexaCrypto.SALT_LENGTH)
        writeSecure(SecureKeys.PIN_SALT, salt)
        writeSecure(SecureKeys.PIN_VERIFIER, NodexaCrypto.deriveKey(pin, salt))
        return true
    }

    override fun clearPin() {
        deleteSecure(SecureKeys.PIN_SALT)
        deleteSecure(SecureKeys.PIN_VERIFIER)
    }

    override fun verifyPin(pin: String): Boolean {
        val salt = readSecure(SecureKeys.PIN_SALT) ?: return false
        val verifier = readSecure(SecureKeys.PIN_VERIFIER) ?: return false
        return constantTimeEquals(NodexaCrypto.deriveKey(pin, salt), verifier)
    }

    override fun encryptWithPin(pin: String): Boolean {
        if (!verifyPin(pin)) return false
        // A fresh install has no plaintext rows yet (the profile is seeded on
        // first start); encrypt the default snapshot so the database is always
        // created in its encrypted form.
        val plaintext = loadPlaintext() ?: NodexaSnapshot(
            contacts = emptyList(),
            messages = emptyMap(),
            friendRequests = emptyList(),
            hubPosts = emptyList(),
            stories = emptyList(),
            callLog = emptyList(),
            unread = emptyMap(),
            myName = "",
            myAbout = "Hi, Chat me On Nodexa",
        )
        val encoded = SnapshotCodec.encode(plaintext).encodeToByteArray()
        val salt = NodexaCrypto.randomBytes(NodexaCrypto.SALT_LENGTH)
        val kek = NodexaCrypto.deriveKey(pin, salt)
        val dataKey = NodexaCrypto.randomBytes(NodexaCrypto.KEY_LENGTH)
        try {
            writeSecure(SecureKeys.KEK_SALT, salt)
            writeSecure(SecureKeys.WRAPPED_DEK, NodexaCrypto.encrypt(kek, dataKey))
            writeSecure(SecureKeys.SNAPSHOT, NodexaCrypto.encrypt(dataKey, encoded))
        } catch (_: IllegalArgumentException) {
            return false
        }
        wipePlaintext()
        dek = dataKey
        return true
    }

    override fun unlockWithPin(pin: String): Boolean {
        val salt = readSecure(SecureKeys.KEK_SALT) ?: return false
        val wrapped = readSecure(SecureKeys.WRAPPED_DEK) ?: return false
        val kek = NodexaCrypto.deriveKey(pin, salt)
        val dataKey = try {
            NodexaCrypto.decrypt(kek, wrapped)
        } catch (_: IllegalArgumentException) {
            return false // wrong PIN: GCM tag rejects the wrap
        }
        val blob = readSecure(SecureKeys.SNAPSHOT) ?: return false
        try {
            NodexaCrypto.decrypt(dataKey, blob) // authenticate before trusting
        } catch (_: IllegalArgumentException) {
            return false
        }
        dek = dataKey
        return true
    }

    override fun disableEncryption(pin: String): Boolean {
        if (!unlockWithPin(pin)) return false
        val dataKey = dek ?: return false
        val blob = readSecure(SecureKeys.SNAPSHOT) ?: return false
        val snapshot = try {
            SnapshotCodec.decode(NodexaCrypto.decrypt(dataKey, blob).decodeToString())
        } catch (_: IllegalArgumentException) {
            return false
        }
        savePlaintext(snapshot)
        deleteSecure(SecureKeys.KEK_SALT)
        deleteSecure(SecureKeys.WRAPPED_DEK)
        deleteSecure(SecureKeys.SNAPSHOT)
        dek = null
        return true
    }

    override fun changePin(oldPin: String, newPin: String): Boolean {
        if (!unlockWithPin(oldPin)) return false
        val dataKey = dek ?: return false
        val salt = NodexaCrypto.randomBytes(NodexaCrypto.SALT_LENGTH)
        val newKek = NodexaCrypto.deriveKey(newPin, salt)
        try {
            writeSecure(SecureKeys.KEK_SALT, salt)
            writeSecure(SecureKeys.WRAPPED_DEK, NodexaCrypto.encrypt(newKek, dataKey))
        } catch (_: IllegalArgumentException) {
            return false
        }
        setPin(newPin) // refresh the app-lock verifier under the new PIN
        return true
    }

    // ---- Keystore-bound biometric unlock ----
    // A random device token wraps the DEK; the token itself is protected by
    // the platform (Android Keystore auth-bound AES-GCM key). `protect` and
    // `unprotect` are supplied by the app layer after BiometricPrompt succeeds.

    override fun enableBiometricUnlock(protect: (ByteArray) -> ByteArray?): Boolean {
        val dataKey = dek ?: return false
        val token = NodexaCrypto.randomBytes(NodexaCrypto.KEY_LENGTH)
        val protectedToken = protect(token) ?: return false
        return try {
            writeSecure(SecureKeys.BIO_WRAP_KEY, protectedToken)
            writeSecure(SecureKeys.BIO_WRAPPED_DEK, NodexaCrypto.encrypt(token, dataKey))
            true
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    override fun disableBiometricUnlock() {
        deleteSecure(SecureKeys.BIO_WRAP_KEY)
        deleteSecure(SecureKeys.BIO_WRAPPED_DEK)
    }

    override fun unlockWithBiometric(unprotect: (ByteArray) -> ByteArray?): Boolean {
        val protectedToken = readSecure(SecureKeys.BIO_WRAP_KEY) ?: return false
        val wrapped = readSecure(SecureKeys.BIO_WRAPPED_DEK) ?: return false
        val token = unprotect(protectedToken) ?: return false
        val dataKey = try {
            NodexaCrypto.decrypt(token, wrapped)
        } catch (_: IllegalArgumentException) {
            return false
        }
        val blob = readSecure(SecureKeys.SNAPSHOT) ?: return false
        try {
            NodexaCrypto.decrypt(dataKey, blob)
        } catch (_: IllegalArgumentException) {
            return false
        }
        dek = dataKey
        return true
    }

    // ---- 12-digit recovery passphrase (PIN reset) ----

    private fun freshRecoveryCode(): String {
        val bytes = NodexaCrypto.randomBytes(16)
        return buildString {
            for (i in 0 until 12) append(((bytes[i % bytes.size].toInt() and 0xFF) % 10).toString())
        }
    }

    override fun generateRecoveryPassphrase(): String? {
        val dataKey = dek ?: return null
        val code = freshRecoveryCode()
        val salt = NodexaCrypto.randomBytes(NodexaCrypto.SALT_LENGTH)
        val kek = NodexaCrypto.deriveKey(code, salt)
        return try {
            writeSecure(SecureKeys.RECOVERY_SALT, salt)
            writeSecure(SecureKeys.RECOVERY_WRAPPED_DEK, NodexaCrypto.encrypt(kek, dataKey))
            code
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    override fun hasRecoveryPassphrase(): Boolean = readSecure(SecureKeys.RECOVERY_WRAPPED_DEK) != null

    override fun resetPinWithRecovery(passphrase: String, newPin: String): Boolean {
        val code = passphrase.filter { it.isDigit() }
        if (code.length != 12 || newPin.length != 4 || newPin.any { !it.isDigit() }) return false
        val salt = readSecure(SecureKeys.RECOVERY_SALT) ?: return false
        val wrapped = readSecure(SecureKeys.RECOVERY_WRAPPED_DEK) ?: return false
        val kek = NodexaCrypto.deriveKey(code, salt)
        val dataKey = try {
            NodexaCrypto.decrypt(kek, wrapped)
        } catch (_: IllegalArgumentException) {
            return false
        }
        val blob = readSecure(SecureKeys.SNAPSHOT) ?: return false
        try {
            NodexaCrypto.decrypt(dataKey, blob)
        } catch (_: IllegalArgumentException) {
            return false
        }
        val pinSalt = NodexaCrypto.randomBytes(NodexaCrypto.SALT_LENGTH)
        val newKek = NodexaCrypto.deriveKey(newPin, pinSalt)
        return try {
            writeSecure(SecureKeys.KEK_SALT, pinSalt)
            writeSecure(SecureKeys.WRAPPED_DEK, NodexaCrypto.encrypt(newKek, dataKey))
            setPin(newPin)
            dek = dataKey
            true
        } catch (_: IllegalArgumentException) {
            false
        }
    }
}

private fun NodexaSettings.toMap(): Map<String, String> = mapOf(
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

private fun settingsFromMap(map: Map<String, String>): NodexaSettings {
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

private inline fun <reified T : Enum<T>> enumOrDefault(raw: String, fallback: T): T =
    enumValues<T>().firstOrNull { it.name == raw } ?: fallback
