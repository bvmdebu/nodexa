package com.bvmdebu.nodexa.core.tox

import com.bvmdebu.nodexa.core.crypto.NodexaCrypto
import com.bvmdebu.nodexa.core.model.AudioRoutes
import com.bvmdebu.nodexa.core.model.BACKUP_ARCHIVE_PREFIX
import com.bvmdebu.nodexa.core.model.CallInfo
import com.bvmdebu.nodexa.core.model.CallRecord
import com.bvmdebu.nodexa.core.model.CallState
import com.bvmdebu.nodexa.core.model.ChatMessage
import com.bvmdebu.nodexa.core.model.ConnectionStatus
import com.bvmdebu.nodexa.core.model.Contact
import com.bvmdebu.nodexa.core.model.DatabaseStats
import com.bvmdebu.nodexa.core.model.FileTransfer
import com.bvmdebu.nodexa.core.model.FileTransferState
import com.bvmdebu.nodexa.core.model.FriendRequest
import com.bvmdebu.nodexa.core.model.GroupInvite
import com.bvmdebu.nodexa.core.model.GroupMember
import com.bvmdebu.nodexa.core.model.GroupRoles
import com.bvmdebu.nodexa.core.model.HubMediaLabels
import com.bvmdebu.nodexa.core.model.HubPost
import com.bvmdebu.nodexa.core.model.MAX_COMMENT_LENGTH
import com.bvmdebu.nodexa.core.model.MAX_MEDIA_TRIM_MS
import com.bvmdebu.nodexa.core.model.MAX_POST_AUDIENCE
import com.bvmdebu.nodexa.core.model.MAX_POST_LENGTH
import com.bvmdebu.nodexa.core.model.MAX_POST_TRIM_MS
import com.bvmdebu.nodexa.core.model.MAX_STATUS_MEDIA_MS
import com.bvmdebu.nodexa.core.model.MAX_STORY_LENGTH
import com.bvmdebu.nodexa.core.model.MIN_MEDIA_TRIM_MS
import com.bvmdebu.nodexa.core.model.STATUS_TTL_MS
import com.bvmdebu.nodexa.core.model.StatusMediaLabels
import com.bvmdebu.nodexa.core.model.MessageKind
import com.bvmdebu.nodexa.core.model.MessageState
import com.bvmdebu.nodexa.core.model.NODES_JSON_URL
import com.bvmdebu.nodexa.core.model.NodexaSettings
import com.bvmdebu.nodexa.core.model.PeerHealth
import com.bvmdebu.nodexa.core.model.PostComment
import com.bvmdebu.nodexa.core.model.Presence
import com.bvmdebu.nodexa.core.model.RelayStatus
import com.bvmdebu.nodexa.core.model.Story
import com.bvmdebu.nodexa.core.model.ToxId
import com.bvmdebu.nodexa.core.model.ToxOptions
import com.bvmdebu.nodexa.core.model.ToxProfile
import com.bvmdebu.nodexa.core.model.ToxSavePayload
import com.bvmdebu.nodexa.core.model.activeBootstrapNodes
import com.bvmdebu.nodexa.core.model.decodeProfiles
import com.bvmdebu.nodexa.core.model.decodeToxSavePayload
import com.bvmdebu.nodexa.core.model.encodeCustomBootstrapNodes
import com.bvmdebu.nodexa.core.model.encodeProfiles
import com.bvmdebu.nodexa.core.model.encodeToxSavePayload
import com.bvmdebu.nodexa.core.model.fileTransferHash
import com.bvmdebu.nodexa.core.model.hubMediaHash
import com.bvmdebu.nodexa.core.model.hexDecode
import com.bvmdebu.nodexa.core.model.hexEncode
import com.bvmdebu.nodexa.core.model.parseNodesJson
import com.bvmdebu.nodexa.core.model.socialBackupContent
import com.bvmdebu.nodexa.core.model.uniqueFileName
import com.bvmdebu.nodexa.core.model.validateBackupPassword
import com.bvmdebu.nodexa.core.platform.httpGetText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import com.bvmdebu.nodexa.core.store.InMemorySecureStorage
import com.bvmdebu.nodexa.core.store.SecureStorage
import com.bvmdebu.nodexa.core.store.SnapshotCodec
import com.bvmdebu.nodexa.core.store.NodexaSnapshot
import com.bvmdebu.nodexa.core.store.NodexaStorage
import com.bvmdebu.nodexa.core.store.createNodexaStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock

/**
 * Full-featured simulation backend: implements the whole [ToxClient] surface
 * with realistic async behaviour (delivery states, transfer progress, call
 * lifecycle, p2p feed activity, backup runs) so the complete UI can be
 * exercised on every platform before the c-toxcore bindings land.
 */
open class StubToxClient(
    private val storage: NodexaStorage = createNodexaStorage(),
    private val ringTimeoutMs: Long = RING_TIMEOUT_MS,
) : ToxClient {

    /** App lock + local database encryption, backed by the storage layer. */
    private val secure: SecureStorage = storage as? SecureStorage ?: InMemorySecureStorage()

    protected val scope = CoroutineScope(SupervisorJob())
    protected var seq = 100L
    protected fun nextId(prefix: String) = "$prefix-${seq++}"

    protected val _toxId = MutableStateFlow<ToxId?>(null)
    override val toxId: StateFlow<ToxId?> = _toxId.asStateFlow()

    protected val _myName = MutableStateFlow("")
    override val myName: StateFlow<String> = _myName.asStateFlow()

    protected val _connectionStatus = MutableStateFlow(ConnectionStatus.OFFLINE)
    override val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    protected val _contacts = MutableStateFlow<List<Contact>>(emptyList())
    override val contacts: StateFlow<List<Contact>> = _contacts.asStateFlow()

    protected val _messages = MutableStateFlow<Map<String, List<ChatMessage>>>(emptyMap())
    override val messages: StateFlow<Map<String, List<ChatMessage>>> = _messages.asStateFlow()

    protected val _typing = MutableStateFlow<Set<String>>(emptySet())
    override val typing: StateFlow<Set<String>> = _typing.asStateFlow()

    protected val _transfers = MutableStateFlow<Map<String, FileTransfer>>(emptyMap())
    override val transfers: StateFlow<Map<String, FileTransfer>> = _transfers.asStateFlow()

    protected val _friendRequests = MutableStateFlow<List<FriendRequest>>(emptyList())
    override val friendRequests: StateFlow<List<FriendRequest>> = _friendRequests.asStateFlow()

    protected val _calls = MutableStateFlow<CallInfo?>(null)
    override val calls: StateFlow<CallInfo?> = _calls.asStateFlow()

    protected val _muted = MutableStateFlow(false)
    override val muted: StateFlow<Boolean> = _muted.asStateFlow()

    protected val _speakerOn = MutableStateFlow(false)
    override val speakerOn: StateFlow<Boolean> = _speakerOn.asStateFlow()

    protected val _audioRoute = MutableStateFlow(AudioRoutes.EARPIECE)
    override val audioRoute: StateFlow<String> = _audioRoute.asStateFlow()

    protected val _cameraOn = MutableStateFlow(true)
    override val cameraOn: StateFlow<Boolean> = _cameraOn.asStateFlow()

    protected val _callLog = MutableStateFlow<List<CallRecord>>(emptyList())
    override val callLog: StateFlow<List<CallRecord>> = _callLog.asStateFlow()

    protected val _unread = MutableStateFlow<Map<String, Int>>(emptyMap())
    override val unreadCounts: StateFlow<Map<String, Int>> = _unread.asStateFlow()

    protected val _myAbout = MutableStateFlow("Available on Nodexa")
    override val myAbout: StateFlow<String> = _myAbout.asStateFlow()

    protected val _hubPosts = MutableStateFlow<List<HubPost>>(emptyList())
    override val hubPosts: StateFlow<List<HubPost>> = _hubPosts.asStateFlow()

    protected val _hubDataBytes = MutableStateFlow(0L)
    override val hubDataBytes: StateFlow<Long> = _hubDataBytes.asStateFlow()

    protected val _stories = MutableStateFlow<List<Story>>(emptyList())
    override val stories: StateFlow<List<Story>> = _stories.asStateFlow()

    protected val _groupMembers = MutableStateFlow<Map<String, List<GroupMember>>>(emptyMap())
    override val groupMembers: StateFlow<Map<String, List<GroupMember>>> = _groupMembers.asStateFlow()

    protected val _groupInvites = MutableStateFlow<List<GroupInvite>>(emptyList())
    override val groupInvites: StateFlow<List<GroupInvite>> = _groupInvites.asStateFlow()

    protected val _settings = MutableStateFlow(NodexaSettings())
    override val settings: StateFlow<NodexaSettings> = _settings.asStateFlow()

    protected val _peerHealth = MutableStateFlow<Map<String, PeerHealth>>(emptyMap())
    override val peerHealth: StateFlow<Map<String, PeerHealth>> = _peerHealth.asStateFlow()

    protected val _relays = MutableStateFlow<List<RelayStatus>>(emptyList())
    override val relays: StateFlow<List<RelayStatus>> = _relays.asStateFlow()

    protected val _profiles = MutableStateFlow<List<ToxProfile>>(emptyList())
    override val profiles: StateFlow<List<ToxProfile>> = _profiles.asStateFlow()

    private var activeProfileId: String = "primary"
    private var lastActivityAt: Long = 0L
    private var autoAwayApplied: Boolean = false
    private var awayTickerStarted: Boolean = false

    override val security: SecureStorage get() = secure

    protected val _events = MutableSharedFlow<ToxEvent>(extraBufferCapacity = 64)
    override val events: SharedFlow<ToxEvent> = _events.asSharedFlow()

    /** Outgoing work composed while a peer was offline; flushed on reconnect. */
    private val queuedMessages = mutableMapOf<String, QueuedMessage>()
    private val queuedTransfers = mutableSetOf<String>()

    private data class QueuedMessage(val contactId: String)

    init {
        // Write-through persistence: snapshot the in-memory state periodically.
        // The wasm render target uses an in-memory storage, so this is a no-op there.
        scope.launch {
            while (true) {
                delay(1500)
                runCatching { persist() }
            }
        }
    }

    protected fun snapshot(): NodexaSnapshot = NodexaSnapshot(
        contacts = _contacts.value,
        messages = _messages.value,
        friendRequests = _friendRequests.value,
        hubPosts = _hubPosts.value,
        stories = _stories.value,
        callLog = _callLog.value,
        unread = _unread.value,
        myName = _myName.value,
        myAbout = _myAbout.value,
        groupMembers = if (_settings.value.persistGroupPeerlist) _groupMembers.value else emptyMap(),
        groupInvites = _groupInvites.value,
        settings = _settings.value,
        hubDataBytes = _hubDataBytes.value,
    )

    private fun persist() = storage.save(snapshot())

    protected fun notifyChange() {
        runCatching { persist() }
    }

    override suspend fun start(options: ToxOptions) {
        val restored = storage.load()
        if (restored != null) {
            _contacts.value = restored.contacts
            _messages.value = restored.messages
            _friendRequests.value = restored.friendRequests
            _hubPosts.value = restored.hubPosts
            _stories.value = restored.stories
            _callLog.value = restored.callLog
            _unread.value = restored.unread
            _myName.value = restored.myName
            _myAbout.value = restored.myAbout
            _groupMembers.value = restored.groupMembers
            _groupInvites.value = restored.groupInvites
            _settings.value = restored.settings
            _hubDataBytes.value = restored.hubDataBytes
        }
        _toxId.value = ToxId.parse(STUB_TOX_ID).getOrNull()
        val storedProfiles = decodeProfiles(_settings.value.profilesData)
        if (storedProfiles.isNotEmpty()) {
            _profiles.value = storedProfiles
            val active = storedProfiles.firstOrNull { it.id == _settings.value.activeProfileId }
                ?: storedProfiles.first()
            activeProfileId = active.id
            _toxId.value = ToxId.parse(active.toxId).getOrNull() ?: _toxId.value
            _myName.value = active.name.ifBlank { _myName.value }
            _myAbout.value = active.about
            _settings.value = _settings.value.copy(
                myAvatarKey = active.avatarKey,
                myPresence = Presence.normalize(active.presence),
                profilesData = encodeProfiles(storedProfiles),
                activeProfileId = activeProfileId,
            )
        } else {
            val primary = ToxProfile(
                id = activeProfileId,
                name = _myName.value,
                about = _myAbout.value,
                toxId = _toxId.value?.value.orEmpty(),
                avatarKey = _settings.value.myAvatarKey,
                presence = Presence.normalize(_settings.value.myPresence),
            )
            _profiles.value = listOf(primary)
            _settings.value = _settings.value.copy(
                profilesData = encodeProfiles(_profiles.value),
                activeProfileId = activeProfileId,
            )
        }
        purgeExpiredStatuses()
        lastActivityAt = now()
        _relays.value = activeBootstrapNodes(_settings.value).take(8).mapIndexed { index, node ->
            RelayStatus(node.host, node.port, latencyMs = if (index < 4) 42 + index * 19 else 0, connected = index < 4)
        }
        if (!awayTickerStarted) {
            awayTickerStarted = true
            scope.launch {
                while (isActive) {
                    delay(AUTO_AWAY_TICK_MS)
                    maybeAutoAway()
                    purgeExpiredStatuses()
                }
            }
        }
        val wasConnected = _connectionStatus.value == ConnectionStatus.CONNECTED
        _connectionStatus.value = ConnectionStatus.CONNECTED
        if (!wasConnected) {
            // Re-arm anything that was queued while offline before the app restarted.
            _messages.value.forEach { (contactId, list) ->
                list.filter { it.sentByMe && it.state == MessageState.SENDING && it.kind != MessageKind.FILE }
                    .forEach { message ->
                        if (isReachable(contactId)) simulateDelivery(message)
                        else queuedMessages[message.id] = QueuedMessage(contactId)
                    }
            }
            _transfers.value.values
                .filter { it.state == FileTransferState.PENDING && !it.incoming }
                .forEach { transfer ->
                    if (isReachable(transfer.contactId)) simulateTransfer(transfer)
                    else queuedTransfers += transfer.id
                }
            flushQueued()
        }
        notifyChange()
    }

    override suspend fun stop() {
        _connectionStatus.value = ConnectionStatus.OFFLINE
        _calls.value = null
        _muted.value = false
        _speakerOn.value = false
    }

    override suspend fun setName(name: String) {
        if (name.isNotBlank()) {
            touchActivity()
            _myName.value = name.trim()
            updateActiveProfile { it.copy(name = name.trim()) }
            notifyChange()
        }
    }

    override suspend fun setAbout(about: String) {
        if (about.isNotBlank()) {
            touchActivity()
            _myAbout.value = about.trim()
            updateActiveProfile { it.copy(about = about.trim()) }
            notifyChange()
        }
    }

    override suspend fun saveSettings(settings: NodexaSettings) {
        _settings.value = settings
        notifyChange()
    }

    override suspend fun refreshCommunityNodes(): Result<Int> {
        if (_settings.value.communityNodesDisabled) {
            return Result.failure(IllegalStateException("Community nodes are disabled"))
        }
        val body = withContext(Dispatchers.Default) { httpGetText(NODES_JSON_URL) }
            ?: return Result.failure(IllegalStateException("Could not reach nodes.tox.chat — keeping the bundled list"))
        val parsed = parseNodesJson(body)
        if (parsed.isEmpty()) {
            return Result.failure(IllegalStateException("Node list was empty — keeping the bundled list"))
        }
        _settings.update {
            it.copy(
                fetchedCommunityNodes = encodeCustomBootstrapNodes(parsed),
                communityNodesRefreshedAt = now(),
            )
        }
        _relays.value = activeBootstrapNodes(_settings.value).take(8).mapIndexed { index, node ->
            RelayStatus(node.host, node.port, latencyMs = if (index < 4) 42 + index * 19 else 0, connected = index < 4)
        }
        notifyChange()
        return Result.success(parsed.size)
    }

    override suspend fun reconnect(): Result<Unit> {
        _connectionStatus.value = ConnectionStatus.CONNECTING
        notifyChange()
        scope.launch {
            delay(900)
            _connectionStatus.value = ConnectionStatus.CONNECTED
            lastActivityAt = now()
            flushQueued()
            notifyChange()
        }
        return Result.success(Unit)
    }

    override suspend fun setPresence(presence: String) {
        val normalized = Presence.normalize(presence)
        touchActivity()
        autoAwayApplied = false
        _settings.value = _settings.value.copy(myPresence = normalized)
        updateActiveProfile { it.copy(presence = normalized) }
        notifyChange()
    }

    override suspend fun setMyAvatar(avatarKey: String?) {
        touchActivity()
        val key = avatarKey?.trim().orEmpty()
        _settings.value = _settings.value.copy(myAvatarKey = key)
        updateActiveProfile { it.copy(avatarKey = key) }
        notifyChange()
    }

    override suspend fun regenerateNospam(): Result<String> {
        val current = _toxId.value ?: return Result.failure(IllegalStateException("Identity not ready"))
        val updated = ToxId.withNospam(current.publicKey, ToxId.randomNospam())
            .getOrElse { return Result.failure(it) }
        touchActivity()
        _toxId.value = updated
        updateActiveProfile { it.copy(toxId = updated.value) }
        notifyChange()
        return Result.success(updated.value)
    }

    override suspend fun exportToxSave(password: String): Result<String> {
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Use a password of at least 6 characters"))
        }
        val profile = _profiles.value.firstOrNull { it.id == activeProfileId }
            ?: ToxProfile(
                id = activeProfileId,
                name = _myName.value,
                about = _myAbout.value,
                toxId = _toxId.value?.value.orEmpty(),
                avatarKey = _settings.value.myAvatarKey,
                presence = Presence.normalize(_settings.value.myPresence),
            )
        val payload = encodeToxSavePayload(ToxSavePayload(profile, _contacts.value.filter { !it.isGroup }))
        return runCatching {
            val (key, salt) = NodexaCrypto.newKey(password)
            val blob = NodexaCrypto.encrypt(key, payload.encodeToByteArray())
            TOX_SAVE_PREFIX + hexEncode(salt) + hexEncode(blob)
        }
    }

    override suspend fun importToxSave(data: String, password: String): Result<Unit> {
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Use a password of at least 6 characters"))
        }
        val trimmed = data.trim()
        if (!trimmed.startsWith(TOX_SAVE_PREFIX)) {
            return Result.failure(IllegalArgumentException("Not a Nodexa .tox save"))
        }
        val body = trimmed.removePrefix(TOX_SAVE_PREFIX)
        if (body.length <= 32) return Result.failure(IllegalArgumentException("Corrupt .tox save"))
        val salt = hexDecode(body.substring(0, 32)) ?: return Result.failure(IllegalArgumentException("Corrupt .tox save"))
        val blob = hexDecode(body.substring(32)) ?: return Result.failure(IllegalArgumentException("Corrupt .tox save"))
        val plaintext = runCatching {
            val key = NodexaCrypto.deriveKey(password, salt)
            NodexaCrypto.decrypt(key, blob).decodeToString()
        }.getOrElse { return Result.failure(IllegalArgumentException("Wrong password or corrupt .tox save")) }
        val payload = decodeToxSavePayload(plaintext)
            ?: return Result.failure(IllegalArgumentException("Corrupt .tox save"))
        applyImportedPayload(payload)
        return Result.success(Unit)
    }

    override suspend fun createProfile(name: String): Result<String> {
        val clean = name.trim()
        if (clean.isBlank()) return Result.failure(IllegalArgumentException("Profile name is required"))
        if (_profiles.value.size >= MAX_PROFILES) {
            return Result.failure(IllegalStateException("Up to $MAX_PROFILES profiles are supported"))
        }
        val publicKey = hexEncode(NodexaCrypto.randomBytes(32)).uppercase()
        val toxId = ToxId.withNospam(publicKey, ToxId.randomNospam()).getOrElse { return Result.failure(it) }
        val profile = ToxProfile(
            id = nextId("profile"),
            name = clean,
            about = "",
            toxId = toxId.value,
            avatarKey = "",
            presence = Presence.ONLINE,
        )
        _profiles.update { it + profile }
        switchToProfile(profile)
        notifyChange()
        return Result.success(profile.id)
    }

    override suspend fun switchProfile(profileId: String): Result<Unit> {
        val target = _profiles.value.firstOrNull { it.id == profileId }
            ?: return Result.failure(IllegalArgumentException("Profile not found"))
        if (profileId == activeProfileId) return Result.success(Unit)
        switchToProfile(target)
        notifyChange()
        return Result.success(Unit)
    }

    override suspend fun deleteProfile(profileId: String): Result<Unit> {
        if (profileId == activeProfileId) {
            return Result.failure(IllegalStateException("Switch to another profile before deleting this one"))
        }
        if (_profiles.value.none { it.id == profileId }) {
            return Result.failure(IllegalArgumentException("Profile not found"))
        }
        _profiles.update { list -> list.filterNot { it.id == profileId } }
        _settings.update { it.copy(profilesData = encodeProfiles(_profiles.value)) }
        notifyChange()
        return Result.success(Unit)
    }

    // ---- Direct chats ----

    override suspend fun sendMessage(contactId: String, text: String, replyToId: String?) {
        if (text.isBlank()) return
        touchActivity()
        val replyToText = replyToId?.let { id ->
            _messages.value[contactId]?.firstOrNull { it.id == id }?.text
        }
        val message = ChatMessage(
            id = nextId("msg"),
            contactId = contactId,
            text = text,
            sentByMe = true,
            timestamp = now(),
            state = MessageState.SENDING,
            replyToText = replyToText,
        )
        appendMessage(message)
        if (isReachable(contactId)) {
            simulateDelivery(message)
        } else {
            queuedMessages[message.id] = QueuedMessage(contactId)
        }
    }

    override suspend fun clearUnread(contactId: String) {
        _unread.update { it - contactId }
    }

    override suspend fun markUnread(contactId: String) {
        _unread.update { it + (contactId to maxOf(1, it[contactId] ?: 0)) }
    }

    override suspend fun setPinned(contactId: String, pinned: Boolean) {
        mutateContact(contactId) { it.copy(pinned = pinned) }
        notifyChange()
    }

    override suspend fun setMuted(contactId: String, muted: Boolean) {
        mutateContact(contactId) { it.copy(muted = muted) }
        notifyChange()
    }

    override suspend fun clearChatHistory(contactId: String) {
        _messages.update { it - contactId }
        _typing.update { it - contactId }
        _unread.update { it - contactId }
        _transfers.update { map -> map.filterValues { it.contactId != contactId } }
        notifyChange()
    }

    override suspend fun sendImage(contactId: String, fileName: String) {
        touchActivity()
        val name = uniqueFileName(fileName, attachmentNames(contactId))
        val message = ChatMessage(
            id = nextId("msg"),
            contactId = contactId,
            text = name,
            sentByMe = true,
            timestamp = now(),
            state = if (isReachable(contactId)) MessageState.SENT else MessageState.SENDING,
            kind = MessageKind.IMAGE,
            attachmentName = name,
        )
        appendMessage(message)
        if (message.state == MessageState.SENDING) queuedMessages[message.id] = QueuedMessage(contactId)
    }

    override suspend fun sendVideo(contactId: String, fileName: String, durationMs: Long) {
        touchActivity()
        val name = uniqueFileName(fileName, attachmentNames(contactId))
        val message = ChatMessage(
            id = nextId("msg"),
            contactId = contactId,
            text = name,
            sentByMe = true,
            timestamp = now(),
            state = if (isReachable(contactId)) MessageState.SENT else MessageState.SENDING,
            kind = MessageKind.VIDEO,
            attachmentName = name,
            durationMs = durationMs,
        )
        appendMessage(message)
        if (message.state == MessageState.SENDING) queuedMessages[message.id] = QueuedMessage(contactId)
    }

    override suspend fun sendVoiceMessage(contactId: String, durationMs: Long, fileName: String?) {
        touchActivity()
        val name = fileName?.takeIf { it.isNotBlank() }?.let { uniqueFileName(it, attachmentNames(contactId)) }
        val message = ChatMessage(
            id = nextId("msg"),
            contactId = contactId,
            text = "Voice message",
            sentByMe = true,
            timestamp = now(),
            state = if (isReachable(contactId)) MessageState.SENT else MessageState.SENDING,
            kind = MessageKind.VOICE,
            attachmentName = name,
            durationMs = durationMs,
        )
        appendMessage(message)
        if (message.state == MessageState.SENDING) queuedMessages[message.id] = QueuedMessage(contactId)
    }

    override suspend fun sendFile(contactId: String, fileName: String, sizeBytes: Long) {
        touchActivity()
        val name = uniqueFileName(fileName, attachmentNames(contactId))
        val messageId = nextId("msg")
        val transfer = FileTransfer(
            id = nextId("ft"),
            contactId = contactId,
            messageId = messageId,
            fileName = name,
            sizeBytes = sizeBytes,
            progressBytes = 0,
            incoming = false,
            state = FileTransferState.PENDING,
            sha256 = fileTransferHash(name, sizeBytes),
        )
        val message = ChatMessage(
            id = messageId,
            contactId = contactId,
            text = name,
            sentByMe = true,
            timestamp = now(),
            state = MessageState.SENDING,
            kind = MessageKind.FILE,
            attachmentName = name,
        )
        appendMessage(message)
        _transfers.update { it + (transfer.id to transfer) }
        if (isReachable(contactId)) simulateTransfer(transfer) else queuedTransfers += transfer.id
    }

    override suspend fun deleteMessage(contactId: String, messageId: String) {
        _messages.update { map ->
            val list = map[contactId] ?: return@update map
            map + (contactId to list.filterNot { it.id == messageId })
        }
        _transfers.update { transfers -> transfers.filterValues { it.messageId != messageId } }
    }

    override suspend fun reactToMessage(contactId: String, messageId: String, reaction: String?) {
        _messages.update { map ->
            val list = map[contactId] ?: return@update map
            map + (contactId to list.map { message ->
                if (message.id == messageId) {
                    message.copy(reaction = if (message.reaction == reaction) null else reaction)
                } else {
                    message
                }
            })
        }
    }

    override suspend fun cancelTransfer(transferId: String) {
        _transfers.update { map ->
            map[transferId]?.let { map + (transferId to it.copy(state = FileTransferState.CANCELLED)) } ?: map
        }
    }

    override suspend fun pauseTransfer(transferId: String) {
        _transfers.update { map ->
            map[transferId]?.let { current ->
                if (current.state == FileTransferState.ACTIVE) {
                    map + (transferId to current.copy(state = FileTransferState.PAUSED))
                } else {
                    map
                }
            } ?: map
        }
    }

    override suspend fun resumeTransfer(transferId: String) {
        _transfers.update { map ->
            map[transferId]?.let { current ->
                if (current.state == FileTransferState.PAUSED) {
                    map + (transferId to current.copy(state = FileTransferState.ACTIVE))
                } else {
                    map
                }
            } ?: map
        }
    }

    // ---- Contacts ----

    override suspend fun addContact(toxId: String, message: String): Result<Unit> {
        if (message.length > MAX_REQUEST_MESSAGE) {
            return Result.failure(
                IllegalArgumentException("Request message must be $MAX_REQUEST_MESSAGE characters or fewer"),
            )
        }
        val parsed = ToxId.parse(toxId).fold(
            onSuccess = { it },
            onFailure = { return Result.failure(it) },
        )
        if (_friendRequests.value.size >= MAX_PENDING_REQUESTS) {
            return Result.failure(IllegalStateException("Too many pending friend requests — clear some first"))
        }
        val id = parsed.value.takeLast(12)
        if (_contacts.value.none { it.id == id }) {
            _contacts.update {
                it + Contact(
                    id = id,
                    name = "Friend ${parsed.value.takeLast(4)}",
                    lastSeen = null,
                    connectionStatus = ConnectionStatus.OFFLINE,
                )
            }
            if (message.isNotBlank()) {
                _messages.update { it + (id to listOf()) }
            }
            notifyChange()
        }
        return Result.success(Unit)
    }

    override suspend fun acceptRequest(requestId: String): Result<Unit> {
        val request = _friendRequests.value.firstOrNull { it.id == requestId }
            ?: return Result.failure(IllegalArgumentException("Unknown request"))
        _friendRequests.update { list -> list.filterNot { it.id == requestId } }
        val id = request.publicKey.takeLast(12)
        val existing = _contacts.value.any { it.id == id }
        if (!existing) {
            _contacts.update {
                it + Contact(
                    id = id,
                    name = "Friend ${request.publicKey.takeLast(4)}",
                    lastSeen = null,
                    connectionStatus = ConnectionStatus.CONNECTED,
                )
            }
        }
        // The request's greeting becomes the first message so the chat opens with context.
        val greeting = request.message.trim().ifBlank { "Hi, let's connect on Nodexa." }.take(MAX_REQUEST_MESSAGE)
        appendMessage(
            ChatMessage(
                id = nextId("msg"),
                contactId = id,
                text = greeting,
                sentByMe = false,
                timestamp = request.timestamp.coerceAtMost(now()),
                state = MessageState.READ,
            ),
        )
        _unread.update { it + (id to ((it[id] ?: 0) + 1)) }
        touchActivity()
        notifyChange()
        return Result.success(Unit)
    }

    override suspend fun declineRequest(requestId: String) {
        _friendRequests.update { list -> list.filterNot { it.id == requestId } }
        notifyChange()
    }

    override suspend fun blockContact(contactId: String) {
        mutateContact(contactId) { it.copy(blocked = true, connectionStatus = ConnectionStatus.OFFLINE) }
        notifyChange()
    }

    override suspend fun unblockContact(contactId: String) {
        mutateContact(contactId) {
            it.copy(
                blocked = false,
                connectionStatus = if (it.blocked) ConnectionStatus.CONNECTED else it.connectionStatus,
            )
        }
        flushQueued()
        notifyChange()
    }

    override suspend fun archiveContact(contactId: String) {
        mutateContact(contactId) { it.copy(archived = true) }
        notifyChange()
    }

    override suspend fun unarchiveContact(contactId: String) {
        mutateContact(contactId) { it.copy(archived = false) }
        notifyChange()
    }

    override suspend fun setContactAlias(contactId: String, alias: String?) {
        val clean = alias?.trim().orEmpty().take(MAX_ALIAS_LENGTH)
        mutateContact(contactId) { it.copy(alias = clean.ifEmpty { null }) }
        notifyChange()
    }

    override suspend fun setFavorite(contactId: String, favorite: Boolean) {
        mutateContact(contactId) { it.copy(favorite = favorite) }
        notifyChange()
    }

    override suspend fun removeContact(contactId: String, keepHistory: Boolean) {
        _contacts.update { list -> list.filterNot { it.id == contactId } }
        if (!keepHistory) {
            _messages.update { map -> map - contactId }
        }
        _unread.update { it - contactId }
        _typing.update { it - contactId }
        _transfers.update { map -> map.filterValues { it.contactId != contactId } }
        queuedMessages.entries.removeAll { it.value.contactId == contactId }
        _groupMembers.update { groups ->
            groups.mapValues { (_, members) -> members.filterNot { it.contactId == contactId } }
        }
        notifyChange()
    }

    // ---- Calls and conferences ----

    override suspend fun startCall(contactId: String, video: Boolean): Result<Unit> {
        if (_calls.value != null) {
            return Result.failure(IllegalStateException("Another call is active"))
        }
        val contact = _contacts.value.firstOrNull { it.id == contactId && !it.isGroup && !it.blocked }
            ?: return Result.failure(IllegalArgumentException("Unknown contact"))
        val ringing = CallInfo(
            contactId = contactId,
            video = video,
            state = CallState.RINGING,
            outgoing = true,
            conference = false,
            waiting = contact.connectionStatus == ConnectionStatus.OFFLINE,
        )
        _calls.value = ringing
        _cameraOn.value = video && !_settings.value.videoStartCameraOff
        _audioRoute.value = if (video) AudioRoutes.SPEAKER else AudioRoutes.EARPIECE
        _speakerOn.value = _audioRoute.value == AudioRoutes.SPEAKER
        startRingingTimeout(ringing)
        return Result.success(Unit)
    }

    override suspend fun startConference(participantIds: List<String>, video: Boolean): Result<Unit> {
        if (_calls.value != null) {
            return Result.failure(IllegalStateException("Another call is active"))
        }
        val valid = participantIds.distinct().filter { id ->
            _contacts.value.any { it.id == id && !it.isGroup && !it.blocked }
        }
        if (valid.isEmpty()) {
            return Result.failure(IllegalArgumentException("Pick at least one friend"))
        }
        val ringing = CallInfo(
            contactId = CONFERENCE_ID,
            video = video,
            state = CallState.RINGING,
            outgoing = true,
            conference = true,
            participants = valid.take(MAX_CONFERENCE_PARTICIPANTS),
        )
        _calls.value = ringing
        _cameraOn.value = video && !_settings.value.videoStartCameraOff
        _audioRoute.value = if (video) AudioRoutes.SPEAKER else AudioRoutes.EARPIECE
        _speakerOn.value = _audioRoute.value == AudioRoutes.SPEAKER
        startRingingTimeout(ringing)
        return Result.success(Unit)
    }

    override suspend fun startGroupCall(groupId: String, video: Boolean): Result<Unit> {
        if (_calls.value != null) {
            return Result.failure(IllegalStateException("Another call is active"))
        }
        val group = _contacts.value.firstOrNull { it.id == groupId && it.isGroup && !it.blocked }
            ?: return Result.failure(IllegalArgumentException("Unknown group"))
        val others = _groupMembers.value[groupId].orEmpty()
            .filter { it.contactId != ME_ID }
            .map { it.contactId }
            .take(MAX_CONFERENCE_PARTICIPANTS)
        if (others.isEmpty()) {
            return Result.failure(IllegalStateException("Invite friends before starting a group call"))
        }
        val ringing = CallInfo(
            contactId = groupId,
            video = video,
            state = CallState.RINGING,
            outgoing = true,
            conference = true,
            participants = others,
        )
        _calls.value = ringing
        _cameraOn.value = video && !_settings.value.videoStartCameraOff
        _audioRoute.value = if (video) AudioRoutes.SPEAKER else AudioRoutes.EARPIECE
        _speakerOn.value = _audioRoute.value == AudioRoutes.SPEAKER
        startRingingTimeout(ringing)
        return Result.success(Unit)
    }

    private fun startRingingTimeout(ringing: CallInfo) {
        scope.launch {
            if (ringing.waiting) {
                // Friend is offline: keep the waiting screen open for the timeout, then log a missed call.
                delay(ringTimeoutMs)
                if (_calls.value == ringing && _calls.value?.state == CallState.RINGING) missRing(ringing)
            } else {
                delay(1500)
                if (_calls.value == ringing) {
                    val active = ringing.copy(state = CallState.ACTIVE, startedAt = now())
                    _calls.value = active
                    _events.emit(ToxEvent.CallStateChanged(ringing.contactId, active))
                }
            }
        }
    }

    override suspend fun answerCall() {
        val ringing = _calls.value ?: return
        if (ringing.state != CallState.RINGING) return
        val active = ringing.copy(state = CallState.ACTIVE, startedAt = now())
        _calls.value = active
        _audioRoute.value = if (ringing.video) AudioRoutes.SPEAKER else AudioRoutes.EARPIECE
        _speakerOn.value = _audioRoute.value == AudioRoutes.SPEAKER
        _events.emit(ToxEvent.CallStateChanged(ringing.contactId, active))
    }

    private fun recordCall(current: CallInfo, answered: Boolean, duration: Int) {
        _callLog.update {
            listOf(
                CallRecord(
                    id = nextId("call"),
                    contactId = current.contactId,
                    video = current.video,
                    outgoing = current.outgoing,
                    answered = answered,
                    durationSeconds = duration,
                    timestamp = now(),
                    conference = current.conference,
                ),
            ) + it
        }
    }

    private fun resetCallState() {
        _calls.value = null
        _muted.value = false
        _speakerOn.value = false
        _audioRoute.value = AudioRoutes.EARPIECE
        _cameraOn.value = true
    }

    private fun missRing(current: CallInfo) {
        recordCall(current, answered = false, duration = 0)
        _events.tryEmit(ToxEvent.CallStateChanged(current.contactId, current.copy(state = CallState.ENDED)))
        resetCallState()
        notifyChange()
    }

    override suspend fun endCall() {
        _calls.value?.let { current ->
            val active = current.state == CallState.ACTIVE
            val duration = current.startedAt?.let { ((now() - it) / 1000).toInt().coerceAtLeast(0) } ?: 0
            recordCall(current, answered = active, duration = duration)
            _events.emit(ToxEvent.CallStateChanged(current.contactId, current.copy(state = CallState.ENDED)))
            notifyChange()
        }
        resetCallState()
    }

    override suspend fun declineCallWithMessage(text: String) {
        val current = _calls.value ?: return
        val reply = text.trim().take(240)
        val contactId = current.contactId
        endCall()
        if (reply.isNotEmpty()) sendMessage(contactId, reply)
    }

    override suspend fun toggleMute() {
        _muted.value = !_muted.value
    }

    override suspend fun toggleSpeaker() {
        val next = if (_audioRoute.value == AudioRoutes.SPEAKER) AudioRoutes.EARPIECE else AudioRoutes.SPEAKER
        setAudioRoute(next)
    }

    override suspend fun setAudioRoute(route: String) {
        val normalized = AudioRoutes.normalize(route)
        _audioRoute.value = normalized
        _speakerOn.value = normalized == AudioRoutes.SPEAKER
    }

    override suspend fun toggleCamera() {
        _cameraOn.value = !_cameraOn.value
    }

    override suspend fun deleteCallRecord(recordId: String) {
        _callLog.update { list -> list.filterNot { it.id == recordId } }
        notifyChange()
    }

    override suspend fun clearCallHistory() {
        _callLog.value = emptyList()
        notifyChange()
    }

    // ---- Private Tox groups ----

    override suspend fun createGroup(name: String): Result<Unit> {
        if (name.isBlank()) {
            return Result.failure(IllegalArgumentException("Group name is required"))
        }
        val id = nextId("grp")
        _contacts.update {
            it + Contact(
                id = id,
                name = name.trim(),
                lastSeen = null,
                connectionStatus = ConnectionStatus.CONNECTED,
                isGroup = true,
                memberCount = 1,
            )
        }
        _groupMembers.update { it + (id to listOf(GroupMember(ME_ID, "owner", ""))) }
        notifyChange()
        return Result.success(Unit)
    }

    override suspend fun renameGroup(groupId: String, name: String): Result<Unit> {
        if (name.isBlank()) return Result.failure(IllegalArgumentException("Group name is required"))
        val group = _contacts.value.firstOrNull { it.id == groupId && it.isGroup }
            ?: return Result.failure(IllegalArgumentException("Unknown group"))
        if (!isGroupOwner(groupId)) {
            return Result.failure(IllegalStateException("Only the owner can rename the group"))
        }
        mutateContact(groupId) { it.copy(name = name.trim()) }
        notifyChange()
        return Result.success(Unit)
    }

    override suspend fun updateGroupProfile(
        groupId: String,
        name: String,
        topic: String,
        description: String,
        greeting: String,
        avatarKey: String?,
    ): Result<Unit> {
        _contacts.value.firstOrNull { it.id == groupId && it.isGroup }
            ?: return Result.failure(IllegalArgumentException("Unknown group"))
        if (!isGroupOwner(groupId)) {
            return Result.failure(IllegalStateException("Only the owner can edit group details"))
        }
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Group name is required"))
        mutateContact(groupId) {
            it.copy(
                name = cleanName,
                topic = topic.trim().take(120),
                about = description.trim().take(500),
                greeting = greeting.trim().take(300),
                avatarKey = avatarKey?.trim()?.ifEmpty { null },
            )
        }
        notifyChange()
        return Result.success(Unit)
    }

    override suspend fun inviteToGroup(groupId: String, contactId: String): Result<Unit> {
        val group = _contacts.value.firstOrNull { it.id == groupId && it.isGroup }
            ?: return Result.failure(IllegalArgumentException("Unknown group"))
        val contact = _contacts.value.firstOrNull { it.id == contactId && !it.isGroup }
            ?: return Result.failure(IllegalArgumentException("Unknown contact"))
        val members = _groupMembers.value[groupId].orEmpty()
        if (!isGroupOwner(groupId)) {
            return Result.failure(IllegalStateException("Only the owner can invite people"))
        }
        if (members.any { it.contactId == contactId }) {
            return Result.failure(IllegalStateException("$contact.name is already in this group"))
        }
        if (members.size >= MAX_GROUP_MEMBERS) {
            return Result.failure(IllegalStateException("Group is full ($MAX_GROUP_MEMBERS members max)"))
        }
        val updated = members + GroupMember(contactId, GroupRoles.MEMBER, contact.name)
        _groupMembers.update { it + (groupId to updated) }
        mutateContact(groupId) { it.copy(memberCount = updated.size) }
        appendSystemMessage(groupId, "You added ${contact.name} to the group")
        val welcome = group.greeting.trim()
        if (welcome.isNotEmpty()) {
            appendMessage(
                ChatMessage(
                    id = nextId("msg"),
                    contactId = groupId,
                    text = welcome,
                    sentByMe = true,
                    timestamp = now(),
                    state = MessageState.SENT,
                ),
            )
        }
        notifyChange()
        return Result.success(Unit)
    }

    override suspend fun removeGroupMember(groupId: String, contactId: String): Result<Unit> {
        _contacts.value.firstOrNull { it.id == groupId && it.isGroup }
            ?: return Result.failure(IllegalArgumentException("Unknown group"))
        val members = _groupMembers.value[groupId].orEmpty()
        val actorRole = members.firstOrNull { it.contactId == ME_ID }?.role
        val target = members.firstOrNull { it.contactId == contactId }
            ?: return Result.failure(IllegalArgumentException("Not a member"))
        if (target.role == GroupRoles.OWNER) {
            return Result.failure(IllegalStateException("The owner cannot be removed"))
        }
        if (!GroupRoles.canManage(actorRole, target.role)) {
            return Result.failure(IllegalStateException("Only the owner or a moderator can remove this member"))
        }
        val updated = members.filterNot { it.contactId == contactId }
        _groupMembers.update { it + (groupId to updated) }
        mutateContact(groupId) { it.copy(memberCount = updated.size) }
        appendSystemMessage(groupId, "You removed ${target.name.ifBlank { contactId }}")
        notifyChange()
        return Result.success(Unit)
    }

    override suspend fun setGroupMemberRole(groupId: String, contactId: String, role: String): Result<Unit> {
        _contacts.value.firstOrNull { it.id == groupId && it.isGroup }
            ?: return Result.failure(IllegalArgumentException("Unknown group"))
        if (!isGroupOwner(groupId)) {
            return Result.failure(IllegalStateException("Only the owner can change roles"))
        }
        val normalized = GroupRoles.normalize(role)
        if (normalized !in GroupRoles.assignable) {
            return Result.failure(IllegalArgumentException("That role cannot be assigned"))
        }
        val members = _groupMembers.value[groupId].orEmpty()
        val target = members.firstOrNull { it.contactId == contactId }
            ?: return Result.failure(IllegalArgumentException("Not a member"))
        if (target.role == GroupRoles.OWNER || contactId == ME_ID) {
            return Result.failure(IllegalStateException("The owner's role cannot be changed"))
        }
        if (target.role == normalized) return Result.success(Unit)
        val updated = members.map { if (it.contactId == contactId) it.copy(role = normalized) else it }
        _groupMembers.update { it + (groupId to updated) }
        val who = target.name.ifBlank { contactId }
        val title = when (normalized) {
            GroupRoles.MODERATOR -> "a moderator"
            GroupRoles.OBSERVER -> "an observer"
            else -> "a member"
        }
        appendSystemMessage(groupId, "$who is now $title")
        notifyChange()
        return Result.success(Unit)
    }

    override suspend fun openPrivateChat(groupId: String, memberId: String): Result<String> {
        val group = _contacts.value.firstOrNull { it.id == groupId && it.isGroup }
            ?: return Result.failure(IllegalArgumentException("Unknown group"))
        if (memberId == ME_ID) return Result.failure(IllegalArgumentException("You can't message yourself"))
        val member = _groupMembers.value[groupId].orEmpty().firstOrNull { it.contactId == memberId }
            ?: return Result.failure(IllegalArgumentException("Not a member of this group"))
        val existing = _contacts.value.firstOrNull { it.id == memberId && !it.isGroup }
        if (existing != null) return Result.success(existing.id)
        _contacts.update {
            it + Contact(
                id = memberId,
                name = member.contactId.let { id -> member.name.ifBlank { id } },
                lastSeen = now(),
                connectionStatus = ConnectionStatus.CONNECTED,
                about = "From ${group.name}",
            )
        }
        touchActivity()
        notifyChange()
        return Result.success(memberId)
    }

    override suspend fun leaveGroup(groupId: String) {
        _contacts.update { list -> list.filterNot { it.id == groupId && it.isGroup } }
        _messages.update { map -> map - groupId }
        _unread.update { it - groupId }
        _groupMembers.update { it - groupId }
        _groupInvites.update { list -> list.filterNot { it.groupId == groupId } }
        if (_calls.value?.contactId == groupId) {
            resetCallState()
        }
        notifyChange()
    }

    override suspend fun acceptGroupInvite(inviteId: String): Result<Unit> {
        val invite = _groupInvites.value.firstOrNull { it.id == inviteId }
            ?: return Result.failure(IllegalArgumentException("Unknown invitation"))
        _groupInvites.update { list -> list.filterNot { it.id == inviteId } }
        if (_contacts.value.none { it.id == invite.groupId }) {
            _contacts.update {
                it + Contact(
                    id = invite.groupId,
                    name = invite.groupName,
                    lastSeen = null,
                    connectionStatus = ConnectionStatus.CONNECTED,
                    isGroup = true,
                    memberCount = 2,
                    about = "Private group invited by ${invite.inviterName}",
                )
            }
            _groupMembers.update {
                it + (invite.groupId to listOf(
                    GroupMember(invite.inviterId, GroupRoles.OWNER, invite.inviterName),
                    GroupMember(ME_ID, GroupRoles.MEMBER, ""),
                ))
            }
        }
        appendSystemMessage(invite.groupId, "You joined ${invite.groupName}")
        notifyChange()
        return Result.success(Unit)
    }

    override suspend fun declineGroupInvite(inviteId: String) {
        _groupInvites.update { list -> list.filterNot { it.id == inviteId } }
        notifyChange()
    }

    private fun isGroupOwner(groupId: String): Boolean =
        _groupMembers.value[groupId].orEmpty().any { it.contactId == ME_ID && it.role == GroupRoles.OWNER }

    private fun appendSystemMessage(contactId: String, text: String) {
        appendMessage(
            ChatMessage(
                id = nextId("msg"),
                contactId = contactId,
                text = text,
                sentByMe = false,
                timestamp = now(),
                state = MessageState.READ,
                kind = MessageKind.SYSTEM,
            ),
        )
    }

    // ---- Social Hub and stories ----

    override suspend fun addHubPost(
        text: String,
        audience: List<String>,
        mediaLabel: String?,
        attachmentName: String?,
        trimMs: Long?,
        markup: String?,
    ): Result<Unit> {
        if (_settings.value.disableSocialHub) {
            return Result.failure(IllegalStateException("Social Hub is turned off in Settings"))
        }
        if (text.length > MAX_POST_LENGTH) {
            return Result.failure(IllegalArgumentException("Posts can be up to $MAX_POST_LENGTH characters"))
        }
        val cleanAudience = audience.distinct()
        if (cleanAudience.size > MAX_POST_AUDIENCE) {
            return Result.failure(IllegalArgumentException("Posts can be shared with up to $MAX_POST_AUDIENCE friends"))
        }
        if (cleanAudience.any { id -> _contacts.value.none { it.id == id && !it.isGroup && !it.blocked } }) {
            return Result.failure(IllegalArgumentException("Audience includes an unknown or blocked friend"))
        }
        val label = mediaLabel?.let { raw ->
            HubMediaLabels.firstOrNull { it.equals(raw, ignoreCase = true) }
                ?: return Result.failure(IllegalArgumentException("Unsupported media type: $raw"))
        }
        if (text.isBlank() && label == null) {
            return Result.failure(IllegalArgumentException("Post text is required"))
        }
        val trim = trimMs?.coerceIn(MIN_MEDIA_TRIM_MS, MAX_POST_TRIM_MS)
        val cleanName = attachmentName?.trim()?.take(80)?.ifEmpty { null }
        val cleanMarkup = markup?.trim()?.take(80)?.ifEmpty { null }
        val post = HubPost(
            id = nextId("post"),
            author = _myName.value,
            text = text.trim(),
            timestamp = now(),
            audience = cleanAudience,
            mediaLabel = label,
            attachmentName = cleanName,
            trimMs = trim,
            markup = cleanMarkup,
            mediaSha256 = hubMediaHash(label, cleanName, trim, cleanMarkup),
        )
        _hubPosts.update { listOf(post) + it }
        _hubDataBytes.update {
            it + text.encodeToByteArray().size +
                (if (label != null) 64L + text.encodeToByteArray().size + (trim ?: 0L) / 1000 else 0L)
        }
        notifyChange()
        return Result.success(Unit)
    }

    override suspend fun repostHubPost(postId: String): Result<Unit> {
        if (_settings.value.disableSocialHub) {
            return Result.failure(IllegalStateException("Social Hub is turned off in Settings"))
        }
        val original = _hubPosts.value.firstOrNull { it.id == postId }
            ?: return Result.failure(IllegalArgumentException("Post not found"))
        if (original.author == _myName.value) {
            return Result.failure(IllegalStateException("You can't repost your own post"))
        }
        val repost = HubPost(
            id = nextId("post"),
            author = _myName.value,
            text = original.text,
            timestamp = now(),
            mediaLabel = original.mediaLabel,
            attachmentName = original.attachmentName,
            trimMs = original.trimMs,
            markup = original.markup,
            mediaSha256 = original.mediaSha256,
            repostOfAuthor = original.author,
        )
        _hubPosts.update { listOf(repost) + it }
        _hubDataBytes.update { it + original.text.encodeToByteArray().size + 48 }
        notifyChange()
        return Result.success(Unit)
    }

    override suspend fun deleteHubPost(postId: String): Result<Unit> {
        val post = _hubPosts.value.firstOrNull { it.id == postId }
            ?: return Result.failure(IllegalArgumentException("Post not found"))
        if (post.author != _myName.value) {
            return Result.failure(IllegalStateException("You can only delete your own posts"))
        }
        _hubPosts.update { list -> list.filterNot { it.id == postId } }
        notifyChange()
        return Result.success(Unit)
    }

    override suspend fun likeHubPost(postId: String) {
        _hubPosts.update { list ->
            list.map {
                if (it.id == postId) {
                    it.copy(likedByMe = !it.likedByMe, likes = it.likes + if (it.likedByMe) -1 else 1)
                } else {
                    it
                }
            }
        }
        _hubDataBytes.update { it + 32 }
    }

    override suspend fun viewHubPost(postId: String) {
        _hubPosts.update { list ->
            list.map {
                if (it.id == postId && !it.viewedByMe) {
                    it.copy(views = it.views + 1, viewedByMe = true)
                } else {
                    it
                }
            }
        }
    }

    override suspend fun addComment(postId: String, text: String): Result<Unit> {
        if (text.isBlank()) return Result.failure(IllegalArgumentException("Comment text is required"))
        if (text.length > MAX_COMMENT_LENGTH) {
            return Result.failure(IllegalArgumentException("Comments can be up to $MAX_COMMENT_LENGTH characters"))
        }
        val post = _hubPosts.value.firstOrNull { it.id == postId }
            ?: return Result.failure(IllegalArgumentException("Post not found"))
        val comment = PostComment(
            id = nextId("cmt"),
            postId = postId,
            author = _myName.value,
            text = text.trim(),
            timestamp = now(),
        )
        _hubPosts.update { list ->
            list.map { if (it.id == postId) it.copy(comments = it.comments + comment) else it }
        }
        _hubDataBytes.update { it + text.encodeToByteArray().size }
        notifyChange()
        return Result.success(Unit)
    }

    override suspend fun deleteComment(postId: String, commentId: String): Result<Unit> {
        val post = _hubPosts.value.firstOrNull { it.id == postId }
            ?: return Result.failure(IllegalArgumentException("Post not found"))
        val comment = post.comments.firstOrNull { it.id == commentId }
            ?: return Result.failure(IllegalArgumentException("Comment not found"))
        if (comment.author != _myName.value) {
            return Result.failure(IllegalStateException("You can only delete your own comments"))
        }
        _hubPosts.update { list ->
            list.map {
                if (it.id == postId) it.copy(comments = it.comments.filterNot { c -> c.id == commentId }) else it
            }
        }
        notifyChange()
        return Result.success(Unit)
    }

    override suspend fun addStory(
        text: String,
        mediaLabel: String?,
        attachmentName: String?,
        trimMs: Long?,
        markup: String?,
    ): Result<Unit> {
        if (_settings.value.disableSocialHub) {
            return Result.failure(IllegalStateException("Social Hub is turned off in Settings"))
        }
        if (text.length > MAX_STORY_LENGTH) {
            return Result.failure(IllegalArgumentException("Stories can be up to $MAX_STORY_LENGTH characters"))
        }
        val label = mediaLabel?.let { raw ->
            StatusMediaLabels.firstOrNull { it.equals(raw, ignoreCase = true) }
                ?: return Result.failure(IllegalArgumentException("Statuses support photo, video, voice or text only"))
        }
        if (text.isBlank() && label == null) {
            return Result.failure(IllegalArgumentException("Status text is required"))
        }
        if (trimMs != null && trimMs > MAX_STATUS_MEDIA_MS) {
            return Result.failure(IllegalArgumentException("Status video and voice are limited to 3 minutes"))
        }
        val trim = trimMs?.coerceIn(MIN_MEDIA_TRIM_MS, MAX_STATUS_MEDIA_MS)
        val cleanName = attachmentName?.trim()?.take(80)?.ifEmpty { null }
        val cleanMarkup = markup?.trim()?.take(80)?.ifEmpty { null }
        _stories.update {
            it + Story(
                id = nextId("story"),
                author = _myName.value,
                text = text.trim(),
                timestamp = now(),
                mediaLabel = label,
                attachmentName = cleanName,
                trimMs = trim,
                markup = cleanMarkup,
                mediaSha256 = hubMediaHash(label, cleanName, trim, cleanMarkup),
                saved = false,
            )
        }
        _hubDataBytes.update {
            it + text.encodeToByteArray().size +
                (if (label != null) 64L + text.encodeToByteArray().size + (trim ?: 0L) / 1000 else 0L)
        }
        notifyChange()
        return Result.success(Unit)
    }

    override suspend fun deleteStory(storyId: String): Result<Unit> {
        val story = _stories.value.firstOrNull { it.id == storyId }
            ?: return Result.failure(IllegalArgumentException("Story not found"))
        if (story.author != _myName.value) {
            return Result.failure(IllegalStateException("You can only delete your own stories"))
        }
        _stories.update { list -> list.filterNot { it.id == storyId } }
        notifyChange()
        return Result.success(Unit)
    }

    override suspend fun setStorySaved(storyId: String, saved: Boolean): Result<Unit> {
        val exists = _stories.value.any { it.id == storyId }
        if (!exists) return Result.failure(IllegalArgumentException("Status not found"))
        _stories.update { list ->
            list.map { if (it.id == storyId) it.copy(saved = saved) else it }
        }
        notifyChange()
        return Result.success(Unit)
    }

    /** Drops unsaved statuses after 24 hours for both sender and receivers. */
    protected fun purgeExpiredStatuses() {
        val cutoff = now() - STATUS_TTL_MS
        _stories.update { list ->
            if (list.any { !it.saved && it.timestamp <= cutoff }) {
                list.filter { it.saved || it.timestamp > cutoff }
            } else {
                list
            }
        }
    }

    // ---- Local encrypted backup ----

    /** Extra payload appended after the snapshot (native backend stores toxcore savedata here). */
    protected open fun backupPayloadExtra(): String = ""

    /** Applies the extra payload during restore; false aborts the restore. */
    protected open fun restorePayloadExtra(extra: String): Boolean = true

    private fun applySnapshot(restored: NodexaSnapshot) {
        _contacts.value = restored.contacts
        _messages.value = restored.messages
        _friendRequests.value = restored.friendRequests
        _hubPosts.value = restored.hubPosts
        _stories.value = restored.stories
        _callLog.value = restored.callLog
        _unread.value = restored.unread
        _myName.value = restored.myName
        _myAbout.value = restored.myAbout
        _groupMembers.value = restored.groupMembers
        _groupInvites.value = restored.groupInvites
        _settings.value = restored.settings
        _hubDataBytes.value = restored.hubDataBytes
        _transfers.value = emptyMap()
        _typing.value = emptySet()
        val profiles = decodeProfiles(restored.settings.profilesData)
        if (profiles.isNotEmpty()) {
            _profiles.value = profiles
            val active = profiles.firstOrNull { it.id == restored.settings.activeProfileId } ?: profiles.first()
            activeProfileId = active.id
            _toxId.value = ToxId.parse(active.toxId).getOrNull() ?: _toxId.value
        }
    }

    override suspend fun exportBackup(password: String): Result<String> {
        validateBackupPassword(password).onFailure { return Result.failure(it) }
        return runCatching {
            val base = snapshot()
            val (ownPosts, ownStatuses) = socialBackupContent(
                posts = base.hubPosts,
                stories = base.stories,
                myName = _myName.value,
                includeSelf = _settings.value.backupSocialHubSelf,
            )
            val backupSnapshot = base.copy(
                hubPosts = ownPosts,
                stories = ownStatuses,
                hubDataBytes = 0L,
            )
            val snap = SnapshotCodec.encode(backupSnapshot)
            val payload = "${snap.length}:$snap${backupPayloadExtra()}"
            val (key, salt) = NodexaCrypto.newKey(password)
            val blob = NodexaCrypto.encrypt(key, payload.encodeToByteArray())
            BACKUP_ARCHIVE_PREFIX + hexEncode(salt) + hexEncode(blob)
        }
    }

    override suspend fun restoreBackup(password: String, archive: String): Result<Unit> {
        validateBackupPassword(password).onFailure { return Result.failure(it) }
        val trimmed = archive.trim()
        if (!trimmed.startsWith(BACKUP_ARCHIVE_PREFIX)) {
            return Result.failure(IllegalArgumentException("Not a Nodexa backup archive"))
        }
        val body = trimmed.removePrefix(BACKUP_ARCHIVE_PREFIX)
        if (body.length <= 32) return Result.failure(IllegalArgumentException("Corrupt backup archive"))
        val salt = hexDecode(body.substring(0, 32))
            ?: return Result.failure(IllegalArgumentException("Corrupt backup archive"))
        val blob = hexDecode(body.substring(32))
            ?: return Result.failure(IllegalArgumentException("Corrupt backup archive"))
        val plaintext = runCatching {
            val key = NodexaCrypto.deriveKey(password, salt)
            NodexaCrypto.decrypt(key, blob).decodeToString()
        }.getOrElse { return Result.failure(IllegalArgumentException("Wrong password or corrupt backup")) }
        val separator = plaintext.indexOf(':')
        if (separator <= 0) return Result.failure(IllegalArgumentException("Corrupt backup contents"))
        val snapLength = plaintext.substring(0, separator).toIntOrNull()
            ?: return Result.failure(IllegalArgumentException("Corrupt backup contents"))
        val start = separator + 1
        val end = start + snapLength
        if (snapLength <= 0 || end > plaintext.length) {
            return Result.failure(IllegalArgumentException("Corrupt backup contents"))
        }
        val snapshotText = plaintext.substring(start, end)
        val extra = plaintext.substring(end)
        val restored = runCatching { SnapshotCodec.decode(snapshotText) }.getOrElse {
            return Result.failure(IllegalArgumentException("Corrupt backup contents"))
        }
        val previous = runCatching { snapshot() }.getOrNull()
        applySnapshot(restored)
        if (!restorePayloadExtra(extra)) {
            if (previous != null) applySnapshot(previous)
            return Result.failure(IllegalStateException("Could not restore the encrypted identity payload"))
        }
        notifyChange()
        return Result.success(Unit)
    }

    override suspend fun clearAppCache(): Result<Unit> {
        _hubDataBytes.value = 0L
        _transfers.update { map ->
            map.filterValues { it.state != FileTransferState.DONE && it.state != FileTransferState.CANCELLED }
        }
        _typing.value = emptySet()
        notifyChange()
        return Result.success(Unit)
    }

    override suspend fun databaseStats(): DatabaseStats = DatabaseStats(
        contacts = _contacts.value.size,
        messages = _messages.value.values.sumOf { it.size },
        posts = _hubPosts.value.size,
        stories = _stories.value.size,
        callRecords = _callLog.value.size,
        cacheBytes = _hubDataBytes.value,
    )

    override suspend fun vacuumDatabase(): Result<DatabaseStats> {
        val ids = _contacts.value.map { it.id }.toSet()
        _messages.update { map -> map.filterKeys { it in ids } }
        _callLog.update { list -> list.filter { it.contactId in ids || it.conference || it.contactId == CONFERENCE_ID } }
        notifyChange()
        return Result.success(databaseStats())
    }

    // ---- Internal helpers ----

    protected fun appendMessage(message: ChatMessage) {
        _messages.update { it + (message.contactId to (it[message.contactId].orEmpty() + message)) }
    }

    private fun attachmentNames(contactId: String): List<String?> =
        _messages.value[contactId].orEmpty().map { it.attachmentName }

    /** Any local action resets the auto-away timer and revives an auto-away presence. */
    private fun touchActivity() {
        lastActivityAt = now()
        if (autoAwayApplied && _settings.value.myPresence == Presence.AWAY) {
            autoAwayApplied = false
            _settings.value = _settings.value.copy(myPresence = Presence.ONLINE)
            updateActiveProfile { it.copy(presence = Presence.ONLINE) }
        }
    }

    private fun maybeAutoAway() {
        val s = _settings.value
        if (!s.autoAway || s.myPresence != Presence.ONLINE) return
        if (!Presence.shouldAutoAway(now(), lastActivityAt)) return
        autoAwayApplied = true
        _settings.value = s.copy(myPresence = Presence.AWAY)
        updateActiveProfile { it.copy(presence = Presence.AWAY) }
    }

    private fun updateActiveProfile(transform: (ToxProfile) -> ToxProfile) {
        val updated = _profiles.value.map { if (it.id == activeProfileId) transform(it) else it }
        _profiles.value = updated
        _settings.update { it.copy(profilesData = encodeProfiles(updated), activeProfileId = activeProfileId) }
    }

    private fun switchToProfile(target: ToxProfile) {
        activeProfileId = target.id
        _myName.value = target.name
        _myAbout.value = target.about
        _toxId.value = ToxId.parse(target.toxId).getOrNull()
        _settings.update {
            it.copy(
                myAvatarKey = target.avatarKey,
                myPresence = Presence.normalize(target.presence),
                profilesData = encodeProfiles(_profiles.value),
                activeProfileId = activeProfileId,
            )
        }
        lastActivityAt = now()
        autoAwayApplied = false
    }

    private fun applyImportedPayload(payload: ToxSavePayload) {
        val profile = payload.profile.copy(
            id = activeProfileId.ifBlank { "primary" },
            presence = Presence.normalize(payload.profile.presence),
        )
        _myName.value = profile.name
        _myAbout.value = profile.about
        _toxId.value = ToxId.parse(profile.toxId).getOrNull()
        _contacts.value = payload.contacts
        _profiles.value = _profiles.value.map { if (it.id == activeProfileId) profile else it }
            .ifEmpty { listOf(profile) }
        _settings.update {
            it.copy(
                myAvatarKey = profile.avatarKey,
                myPresence = profile.presence,
                profilesData = encodeProfiles(_profiles.value),
                activeProfileId = activeProfileId,
            )
        }
        touchActivity()
        notifyChange()
    }

    /** True when the peer (and the local network) can accept messages right now. */
    private fun isReachable(contactId: String): Boolean {
        if (_connectionStatus.value != ConnectionStatus.CONNECTED) return false
        val contact = _contacts.value.firstOrNull { it.id == contactId }
        if (contact != null && contact.blocked) return false
        return contact == null || contact.isGroup || contact.connectionStatus == ConnectionStatus.CONNECTED
    }

    /** Delivers whatever was composed while a peer was offline. */
    private fun flushQueued() {
        if (queuedMessages.isNotEmpty()) {
            queuedMessages.entries
                .filter { isReachable(it.value.contactId) }
                .map { it.key to it.value }
                .forEach { (messageId, queued) ->
                    queuedMessages.remove(messageId)
                    val message = _messages.value[queued.contactId]?.firstOrNull { it.id == messageId } ?: return@forEach
                    simulateDelivery(message)
                }
        }
        if (queuedTransfers.isNotEmpty()) {
            queuedTransfers.toList().forEach { transferId ->
                val transfer = _transfers.value[transferId]
                if (transfer == null) {
                    queuedTransfers.remove(transferId)
                    return@forEach
                }
                if (transfer.state != FileTransferState.PENDING || !isReachable(transfer.contactId)) return@forEach
                queuedTransfers.remove(transferId)
                simulateTransfer(transfer)
            }
        }
    }

    protected fun mutateContact(contactId: String, transform: (Contact) -> Contact) {
        _contacts.update { list -> list.map { if (it.id == contactId) transform(it) else it } }
    }

    private fun patchMessage(contactId: String, messageId: String, transform: (ChatMessage) -> ChatMessage) {
        _messages.update { map ->
            val list = map[contactId] ?: return@update map
            map + (contactId to list.map { if (it.id == messageId) transform(it) else it })
        }
    }

    private fun simulateDelivery(message: ChatMessage) {
        scope.launch {
            delay(500)
            patchMessage(message.contactId, message.id) { it.copy(state = MessageState.SENT) }
            delay(900)
            patchMessage(message.contactId, message.id) { it.copy(state = MessageState.DELIVERED) }
            delay(1400)
            patchMessage(message.contactId, message.id) { it.copy(state = MessageState.READ) }
        }
    }

    private fun simulateTransfer(transfer: FileTransfer) {
        scope.launch {
            _transfers.update {
                it + (transfer.id to transfer.copy(state = FileTransferState.ACTIVE))
            }
            while (true) {
                delay(250)
                val current = _transfers.value[transfer.id] ?: return@launch
                when (current.state) {
                    FileTransferState.CANCELLED, FileTransferState.FAILED -> return@launch
                    FileTransferState.PAUSED, FileTransferState.PENDING -> continue
                    else -> Unit
                }
                if (current.progressBytes >= transfer.sizeBytes) break
                val step = (transfer.sizeBytes / 8).coerceAtLeast(1L)
                val progress = (current.progressBytes + step).coerceAtMost(transfer.sizeBytes)
                val updated = current.copy(progressBytes = progress)
                _transfers.update { map -> map + (transfer.id to updated) }
                _events.emit(ToxEvent.FileTransferUpdate(updated))
            }
            _transfers.update { map ->
                map[transfer.id]?.let { current ->
                    if (current.state == FileTransferState.CANCELLED) map
                    else map + (transfer.id to current.copy(state = FileTransferState.DONE, verified = current.sha256.isNotEmpty()))
                } ?: map
            }
            patchMessage(transfer.contactId, transfer.messageId) { it.copy(state = MessageState.SENT) }
        }
    }

    protected fun now(): Long = Clock.System.now().toEpochMilliseconds()

    protected companion object {
        const val STUB_TOX_ID =
            "4E6F6465786144656D6F546F784964466F7253747562436C69656E7430313233343536373839"
        const val CONFERENCE_ID = "conference"
        const val ME_ID = "me"
        const val TOX_SAVE_PREFIX = "NODEXA-TOX-SAVE-1:"
        const val MAX_PROFILES = 5
        const val MAX_REQUEST_MESSAGE = 300
        const val MAX_PENDING_REQUESTS = 50
        const val MAX_ALIAS_LENGTH = 60
        const val AUTO_AWAY_TICK_MS = 30_000L
        const val RING_TIMEOUT_MS = 30_000L
        const val MAX_GROUP_MEMBERS = 7
        const val MAX_CONFERENCE_PARTICIPANTS = 20
    }
}
