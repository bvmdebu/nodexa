package com.bvmdebu.nodexa.core.tox

import com.bvmdebu.nodexa.core.model.AudioRoutes
import com.bvmdebu.nodexa.core.model.CallInfo
import com.bvmdebu.nodexa.core.model.CallRecord
import com.bvmdebu.nodexa.core.model.CallState
import com.bvmdebu.nodexa.core.model.ChatMessage
import com.bvmdebu.nodexa.core.model.ConnectionStatus
import com.bvmdebu.nodexa.core.model.Contact
import com.bvmdebu.nodexa.core.model.FileTransfer
import com.bvmdebu.nodexa.core.model.FileTransferState
import com.bvmdebu.nodexa.core.model.FriendRequest
import com.bvmdebu.nodexa.core.model.HubMediaLabels
import com.bvmdebu.nodexa.core.model.GroupInvite
import com.bvmdebu.nodexa.core.model.GroupMember
import com.bvmdebu.nodexa.core.model.GroupRoles
import com.bvmdebu.nodexa.core.model.HubPost
import com.bvmdebu.nodexa.core.model.MessageKind
import com.bvmdebu.nodexa.core.model.MessageState
import com.bvmdebu.nodexa.core.model.Story
import com.bvmdebu.nodexa.core.model.PeerHealth
import com.bvmdebu.nodexa.core.model.ProxyTypes
import com.bvmdebu.nodexa.core.model.ToxId
import com.bvmdebu.nodexa.core.model.ToxOptions
import com.bvmdebu.nodexa.core.model.activeBootstrapNodes
import com.bvmdebu.nodexa.core.model.callQualityProfile
import com.bvmdebu.nodexa.core.model.effectiveUdpEnabled
import com.bvmdebu.nodexa.core.model.fileTransferHash
import com.bvmdebu.nodexa.core.model.hubMediaHash
import com.bvmdebu.nodexa.core.model.hexDecode
import com.bvmdebu.nodexa.core.model.hexEncode
import com.bvmdebu.nodexa.core.model.mediaStorageFileName
import com.bvmdebu.nodexa.core.model.uniqueFileName
import com.bvmdebu.nodexa.core.store.NodexaStorage
import com.bvmdebu.nodexa.core.store.createNodexaStorage
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.update
import java.io.File

/**
 * Real desktop backend: c-toxcore drives the protocol (DHT bootstrap, friend
 * requests, connection state, messages, files, ToxAV call signalling) through
 * [ToxCoreBridge], while the app-facing state flows and persistence reuse the
 * shared state machinery from [StubToxClient]. Operations the native backend
 * does not cover yet (NGC groups, hub sync, unkeyed demo contacts) fall back
 * to the existing behaviour.
 */
class NativeToxClient(
    storage: NodexaStorage = createNodexaStorage(),
    private val dataDir: File? = null,
    private val bootstrapNetwork: Boolean = true,
) : StubToxClient(storage) {

    private var bridge: ToxCoreBridge? = null
    private var iterateThread: Thread? = null
    private var savedataFile: File? = null
    private var realStarted: Boolean = false
    private val realFriends = mutableMapOf<String, Int>()
    private val friendNumbers = mutableMapOf<Int, String>()
    private val pendingReceipts = mutableMapOf<Int, ArrayDeque<String>>()
    private val transferFiles = mutableMapOf<String, Pair<Int, Int>>()
    private val outgoingFiles = mutableMapOf<Pair<Int, Int>, String>()
    private val incomingTransfers = mutableMapOf<Pair<Int, Int>, String>()
    private val incomingBuffers = mutableMapOf<Pair<Int, Int>, java.io.ByteArrayOutputStream>()
    private val incomingNames = mutableMapOf<Pair<Int, Int>, String>()
    private val groupNumbers = mutableMapOf<String, Int>()
    private val groupIdsByNumber = mutableMapOf<Int, String>()
    private val pendingGroupInvites = mutableMapOf<String, Pair<Int, ByteArray>>()
    private val audioFrameFlow = MutableSharedFlow<ToxEvent.CallAudioFrame>(extraBufferCapacity = 16)
    private val videoFrameFlow = MutableSharedFlow<ToxEvent.CallVideoFrame>(extraBufferCapacity = 8)
    private val groupIncomingMeta = mutableMapOf<String, Pair<String, Int>>()
    private val groupIncomingParts = mutableMapOf<String, MutableMap<Int, ByteArray>>()
    private var groupVideoFrameId = 0
    private val groupVideoReassembly = mutableMapOf<String, GroupVideoReassembly>()
    override val callAudioFrames = audioFrameFlow.asSharedFlow()
    override val callVideoFrames = videoFrameFlow.asSharedFlow()

    override suspend fun start(options: ToxOptions) {
        super.start(options)
        if (realStarted) return
        val dir = options.dataDir?.let { File(it) } ?: dataDir ?: File(System.getProperty("user.home"), ".local/share/nodexa")
        dir.mkdirs()
        val saveFile = File(dir, "tox_savedata.bin")
        savedataFile = saveFile
        val existing = if (saveFile.exists()) runCatching { saveFile.readBytes() }.getOrNull() else null
        val s = _settings.value
        val proxyType = when (ProxyTypes.normalize(s.proxyType)) {
            ProxyTypes.SOCKS5 -> 1
            ProxyTypes.HTTP -> 2
            else -> 0
        }
        val opened = ToxCoreBridge.open(
            dataDir = dir.absolutePath,
            savedata = existing,
            udp = effectiveUdpEnabled(s),
            localDiscovery = s.localDiscovery,
            proxyHost = s.proxyHost.ifBlank { null },
            proxyPort = s.proxyPort,
            proxyType = proxyType,
        ) ?: return
        bridge = opened
        realStarted = true

        if (existing == null) {
            // Fresh real identity: drop the stub's demo fixtures.
            val demoIds = setOf("c1", "c2", "c3", "c4", "g1", "g2", "g3", "u1", "u2", "u3", "u4", "conference")
            _contacts.update { list -> list.filterNot { it.id in demoIds } }
            _messages.update { map -> map.filterKeys { it !in demoIds } }
            _unread.update { map -> map.filterKeys { it !in demoIds } }
            _friendRequests.value = emptyList()
            _callLog.value = emptyList()
            _hubPosts.value = emptyList()
            _stories.value = emptyList()
            _groupMembers.value = emptyMap()
            _groupInvites.value = emptyList()
            _transfers.value = emptyMap()
        }

        val nativeName = opened.selfName()
        if (nativeName.isNotBlank()) {
            _myName.value = nativeName
        } else {
            if (_myName.value.isNotBlank()) opened.setSelfName(_myName.value.take(128))
        }
        val nativeAbout = opened.selfStatusMessage()
        if (nativeAbout.isNotBlank()) {
            _myAbout.value = nativeAbout
        } else {
            opened.setSelfStatusMessage(_myAbout.value.take(1000))
        }
        opened.selfAddress()?.let { address -> ToxId.parse(address).getOrNull()?.let { _toxId.value = it } }
        syncFriendMaps(opened)
        if (bootstrapNetwork) bootstrap(opened)
        _connectionStatus.value = ConnectionStatus.CONNECTING
        notifyChange()
        startIterateLoop(opened)
        persistSavedata()
    }

    private fun stopIterateLoop() {
        realStarted = false
        val thread = iterateThread
        iterateThread = null
        thread?.interrupt()
        runCatching { thread?.join(3000) }
    }

    override suspend fun stop() {
        persistSavedata()
        stopIterateLoop()
        clearGroupVideoReassembly()
        bridge?.close()
        bridge = null
        super.stop()
    }

    override suspend fun setName(name: String) {
        super.setName(name)
        if (name.isNotBlank()) {
            bridge?.setSelfName(_myName.value.take(128))
            persistSavedata()
        }
    }

    override suspend fun setAbout(about: String) {
        super.setAbout(about)
        if (about.isNotBlank()) {
            bridge?.setSelfStatusMessage(_myAbout.value.take(1000))
            persistSavedata()
        }
    }

    override suspend fun regenerateNospam(): Result<String> {
        val b = bridge ?: return super.regenerateNospam()
        val result = super.regenerateNospam()
        result.onSuccess { newId ->
            b.setNospam(newId.substring(64, 72))
            persistSavedata()
        }
        return result
    }

    override suspend fun sendMessage(contactId: String, text: String, replyToId: String?) {
        val b = bridge
        val groupNum = groupNumbers[contactId]
        if (b != null && groupNum != null) {
            super.sendMessage(contactId, text, replyToId)
            if (text.isNotBlank()) {
                b.groupSendMessage(groupNum, text)
            }
            return
        }
        val fn = realFriends[contactId]
        if (b == null || fn == null) {
            super.sendMessage(contactId, text, replyToId)
            return
        }
        if (text.isBlank()) return
        val replyText = replyToId?.let { id -> _messages.value[contactId]?.firstOrNull { it.id == id }?.text }
        val message = ChatMessage(
            id = nextId("msg"),
            contactId = contactId,
            text = text,
            sentByMe = true,
            timestamp = now(),
            state = MessageState.SENDING,
            replyToText = replyText,
        )
        appendMessage(message)
        val result = b.sendMessage(fn, text)
        if (result >= 0) {
            pendingReceipts.getOrPut(fn) { ArrayDeque() }.addLast(message.id)
            _messages.update { map ->
                map + (contactId to map[contactId].orEmpty().map { if (it.id == message.id) it.copy(state = MessageState.SENT) else it })
            }
        }
        notifyChange()
    }

    override suspend fun addContact(toxId: String, message: String): Result<Unit> {
        val b = bridge ?: return super.addContact(toxId, message)
        if (message.length > MAX_REQUEST_MESSAGE) {
            return Result.failure(IllegalArgumentException("Request message must be $MAX_REQUEST_MESSAGE characters or fewer"))
        }
        if (_friendRequests.value.size >= MAX_PENDING_REQUESTS) {
            return Result.failure(IllegalStateException("Too many pending friend requests — clear some first"))
        }
        val parsed = ToxId.parse(toxId).fold(onSuccess = { it }, onFailure = { return Result.failure(it) })
        val greeting = message.trim().ifBlank { "Hi, let's connect on Nodexa." }
        val fn = b.addFriend(parsed.value, greeting)
        if (fn < 0) {
            val code = -fn - 1000
            return Result.failure(IllegalArgumentException("Tox could not send the friend request (error $code)"))
        }
        val id = parsed.publicKey
        realFriends[id] = fn
        friendNumbers[fn] = id
        if (_contacts.value.none { it.id == id }) {
            _contacts.update {
                it + Contact(
                    id = id,
                    name = "Friend ${id.takeLast(4)}",
                    lastSeen = null,
                    connectionStatus = ConnectionStatus.CONNECTING,
                )
            }
        }
        notifyChange()
        return Result.success(Unit)
    }

    override suspend fun acceptRequest(requestId: String): Result<Unit> {
        val b = bridge ?: return super.acceptRequest(requestId)
        val request = _friendRequests.value.firstOrNull { it.id == requestId }
            ?: return Result.failure(IllegalArgumentException("Request not found"))
        val fn = b.addFriendNoRequest(request.publicKey)
        if (fn < 0) {
            return Result.failure(IllegalStateException("Could not accept the request (error ${-fn - 1000})"))
        }
        _friendRequests.update { list -> list.filterNot { it.id == requestId } }
        val id = request.publicKey
        realFriends[id] = fn
        friendNumbers[fn] = id
        if (_contacts.value.none { it.id == id }) {
            _contacts.update {
                it + Contact(
                    id = id,
                    name = "Friend ${request.publicKey.takeLast(4)}",
                    lastSeen = null,
                    connectionStatus = ConnectionStatus.CONNECTING,
                )
            }
        }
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
        notifyChange()
        return Result.success(Unit)
    }

    override suspend fun removeContact(contactId: String, keepHistory: Boolean) {
        val b = bridge
        val fn = realFriends.remove(contactId)
        if (b != null && fn != null) {
            b.deleteFriend(fn)
            friendNumbers.remove(fn)
            pendingReceipts.remove(fn)
            persistSavedata()
        }
        super.removeContact(contactId, keepHistory)
    }

    override suspend fun sendFile(contactId: String, fileName: String, sizeBytes: Long) {
        sendNativeFile(contactId, fileName, sizeBytes, null)
    }

    override suspend fun sendFileWithData(contactId: String, fileName: String, data: ByteArray) {
        sendNativeFile(contactId, fileName, data.size.toLong(), data)
    }

    private suspend fun sendNativeFile(contactId: String, fileName: String, sizeBytes: Long, data: ByteArray?) {
        val b = bridge
        val groupNum = groupNumbers[contactId]
        if (b != null && groupNum != null && data != null) {
            sendGroupFile(contactId, groupNum, fileName, data)
            return
        }
        val fn = realFriends[contactId]
        if (b == null || fn == null) {
            super.sendFile(contactId, fileName, sizeBytes)
            return
        }
        val name = uniqueFileName(fileName, _messages.value[contactId].orEmpty().map { it.attachmentName })
        val messageId = nextId("msg")
        val transferId = nextId("ft")
        val transfer = FileTransfer(
            id = transferId,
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
        _transfers.update { it + (transferId to transfer) }
        val fileNo = if (data != null) b.sendFileData(fn, 0, data, name) else b.sendFile(fn, 0, sizeBytes, name)
        if (fileNo >= 0) {
            transferFiles[transferId] = fn to fileNo
            outgoingFiles[fn to fileNo] = transferId
            _transfers.update { map ->
                map[transferId]?.let { map + (transferId to it.copy(state = FileTransferState.ACTIVE)) } ?: map
            }
        } else {
            _transfers.update { map ->
                map[transferId]?.let { map + (transferId to it.copy(state = FileTransferState.CANCELLED)) } ?: map
            }
        }
        notifyChange()
    }

    override suspend fun cancelTransfer(transferId: String) {
        super.cancelTransfer(transferId)
        nativeFileControl(transferId, 2)
    }

    override suspend fun pauseTransfer(transferId: String) {
        super.pauseTransfer(transferId)
        nativeFileControl(transferId, 1)
    }

    override suspend fun resumeTransfer(transferId: String) {
        super.resumeTransfer(transferId)
        nativeFileControl(transferId, 0)
    }

    private fun nativeFileControl(transferId: String, control: Int) {
        val b = bridge ?: return
        val pair = transferFiles[transferId] ?: return
        b.fileControl(pair.first, pair.second, control)
    }

    override suspend fun startCall(contactId: String, video: Boolean): Result<Unit> {
        val b = bridge
        val fn = realFriends[contactId]
        if (b == null || fn == null) return super.startCall(contactId, video)
        val profile = callQualityProfile(_settings.value.callAudioQuality, _settings.value.callVideoQuality, video)
        val error = b.avCall(fn, profile.audioBitrateKbps, profile.videoBitrateKbps ?: 0)
        if (error != 0) return Result.failure(IllegalStateException("Could not start call (code $error)"))
        _calls.value = CallInfo(contactId = contactId, video = video, state = CallState.RINGING, outgoing = true)
        _cameraOn.value = video && !_settings.value.videoStartCameraOff
        _audioRoute.value = if (video) AudioRoutes.SPEAKER else AudioRoutes.EARPIECE
        _speakerOn.value = _audioRoute.value == AudioRoutes.SPEAKER
        return Result.success(Unit)
    }

    override suspend fun answerCall() {
        val current = _calls.value ?: return
        val b = bridge
        val fn = realFriends[current.contactId]
        if (b != null && fn != null && current.state == CallState.RINGING) {
            val profile = callQualityProfile(_settings.value.callAudioQuality, _settings.value.callVideoQuality, current.video)
            b.avAnswer(fn, profile.audioBitrateKbps, profile.videoBitrateKbps ?: 0)
            val active = current.copy(state = CallState.ACTIVE, startedAt = now())
            _calls.value = active
            _audioRoute.value = if (current.video) AudioRoutes.SPEAKER else AudioRoutes.EARPIECE
            _speakerOn.value = _audioRoute.value == AudioRoutes.SPEAKER
            _events.tryEmit(ToxEvent.CallStateChanged(current.contactId, active))
        } else {
            super.answerCall()
        }
    }

    override suspend fun endCall() {
        val current = _calls.value
        val b = bridge
        val fn = current?.let { realFriends[it.contactId] }
        if (b != null && current != null && fn != null) {
            b.avCallControl(fn, 2)
            val answered = current.state == CallState.ACTIVE
            val duration = current.startedAt?.let { ((now() - it) / 1000).toInt().coerceAtLeast(0) } ?: 0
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
                    ),
                ) + it
            }
            _calls.value = null
            _muted.value = false
            _speakerOn.value = false
            _audioRoute.value = AudioRoutes.EARPIECE
            _cameraOn.value = true
            notifyChange()
        } else {
            super.endCall()
        }
    }

    // ---- Social Hub / status sync over the real toxcore transport ----

    override suspend fun addHubPost(
        text: String,
        audience: List<String>,
        mediaLabel: String?,
        attachmentName: String?,
        trimMs: Long?,
        markup: String?,
    ): Result<Unit> {
        val result = super.addHubPost(text, audience, mediaLabel, attachmentName, trimMs, markup)
        result.onSuccess {
            val post = _hubPosts.value.firstOrNull() ?: return@onSuccess
            broadcastHub(
                encodeHubWire(
                    "P",
                    listOf(
                        _myName.value,
                        post.text,
                        post.mediaLabel.orEmpty(),
                        post.attachmentName.orEmpty(),
                        post.trimMs?.toString().orEmpty(),
                        post.markup.orEmpty(),
                        post.repostOfAuthor.orEmpty(),
                    ),
                ),
            )
        }
        return result
    }

    override suspend fun repostHubPost(postId: String): Result<Unit> {
        val result = super.repostHubPost(postId)
        result.onSuccess {
            val post = _hubPosts.value.firstOrNull() ?: return@onSuccess
            broadcastHub(
                encodeHubWire(
                    "P",
                    listOf(
                        _myName.value,
                        post.text,
                        post.mediaLabel.orEmpty(),
                        post.attachmentName.orEmpty(),
                        post.trimMs?.toString().orEmpty(),
                        post.markup.orEmpty(),
                        post.repostOfAuthor.orEmpty(),
                    ),
                ),
            )
        }
        return result
    }

    override suspend fun addStory(
        text: String,
        mediaLabel: String?,
        attachmentName: String?,
        trimMs: Long?,
        markup: String?,
    ): Result<Unit> {
        val result = super.addStory(text, mediaLabel, attachmentName, trimMs, markup)
        result.onSuccess {
            val story = _stories.value.lastOrNull() ?: return@onSuccess
            broadcastHub(
                encodeHubWire(
                    "S",
                    listOf(
                        _myName.value,
                        story.text,
                        story.mediaLabel.orEmpty(),
                        story.attachmentName.orEmpty(),
                        story.trimMs?.toString().orEmpty(),
                        story.markup.orEmpty(),
                    ),
                ),
            )
        }
        return result
    }

    private fun encodeHubWire(kind: String, fields: List<String>): String =
        HUB_WIRE_PREFIX + (listOf(kind) + fields.map { it.replace('\u001F', ' ') }).joinToString("\u001F")

    private fun broadcastHub(payload: String) {
        val b = bridge ?: return
        realFriends.values.forEach { fn -> runCatching { b.sendMessage(fn, payload) } }
    }

    private fun handleHubWire(senderName: String, raw: String) {
        val fields = raw.removePrefix(HUB_WIRE_PREFIX).split('\u001F')
        if (fields.size < 3) return
        val kind = fields[0]
        val author = fields.getOrNull(1)?.takeIf { it.isNotBlank() } ?: senderName
        val text = fields.getOrNull(2).orEmpty()
        val mediaLabel = fields.getOrNull(3)?.ifBlank { null }
        val attachmentName = fields.getOrNull(4)?.ifBlank { null }
        val trimMs = fields.getOrNull(5)?.toLongOrNull()
        val markup = fields.getOrNull(6)?.ifBlank { null }
        val repostOf = fields.getOrNull(7)?.ifBlank { null }
        when (kind) {
            "P" -> {
                if (_hubPosts.value.any { it.author == author && it.text == text && it.attachmentName == attachmentName && it.repostOfAuthor == repostOf }) return
                val post = HubPost(
                    id = nextId("post"),
                    author = author,
                    text = text,
                    timestamp = now(),
                    mediaLabel = mediaLabel,
                    attachmentName = attachmentName,
                    trimMs = trimMs,
                    markup = markup,
                    mediaSha256 = hubMediaHash(mediaLabel, attachmentName, trimMs, markup),
                    repostOfAuthor = repostOf,
                )
                _hubPosts.update { listOf(post) + it }
                _hubDataBytes.update { it + text.encodeToByteArray().size + 64 }
            }
            "S" -> {
                if (_stories.value.any { it.author == author && it.text == text && it.attachmentName == attachmentName }) return
                val story = Story(
                    id = nextId("story"),
                    author = author,
                    text = text,
                    timestamp = now(),
                    mediaLabel = mediaLabel,
                    attachmentName = attachmentName,
                    trimMs = trimMs,
                    markup = markup,
                    mediaSha256 = hubMediaHash(mediaLabel, attachmentName, trimMs, markup),
                )
                _stories.update { it + story }
                _hubDataBytes.update { it + text.encodeToByteArray().size + 64 }
            }
        }
        notifyChange()
    }

    override suspend fun sendCallAudioFrame(pcm: ByteArray, sampleCount: Int, channels: Int, sampleRate: Int): Boolean {
        val b = bridge ?: return false
        val contactId = _calls.value?.contactId ?: return false
        val groupNum = groupNumbers[contactId]
        if (groupNum != null) {
            val packet = ByteArray(1 + pcm.size)
            packet[0] = 2
            pcm.copyInto(packet, 1)
            return b.groupSendCustomPacket(groupNum, packet)
        }
        val fn = realFriends[contactId] ?: return false
        return b.avSendAudioFrame(fn, pcm, sampleCount, channels, sampleRate)
    }

    override suspend fun sendCallVideoFrame(width: Int, height: Int, y: ByteArray, u: ByteArray, v: ByteArray): Boolean {
        val b = bridge ?: return false
        val contactId = _calls.value?.contactId ?: return false
        val groupNum = groupNumbers[contactId]
        if (groupNum != null) {
            return sendGroupVideoFrame(b, groupNum, width, height, y, u, v)
        }
        val fn = realFriends[contactId] ?: return false
        return b.avSendVideoFrame(fn, width, height, y, u, v)
    }

    private fun sendGroupVideoFrame(
        b: ToxCoreBridge,
        groupNum: Int,
        width: Int,
        height: Int,
        y: ByteArray,
        u: ByteArray,
        v: ByteArray,
    ): Boolean {
        if (width < 2 || height < 2 || width > MAX_GROUP_VIDEO_DIMENSION || height > MAX_GROUP_VIDEO_DIMENSION) return false
        val ySize = width * height
        val uvSize = (width / 2) * (height / 2)
        val total = ySize + uvSize * 2
        if (total > MAX_GROUP_VIDEO_FRAME_BYTES) return false
        if (y.size < ySize || u.size < uvSize || v.size < uvSize) return false
        val frame = ByteArray(total)
        y.copyInto(frame, 0, 0, ySize)
        u.copyInto(frame, ySize, 0, uvSize)
        v.copyInto(frame, ySize + uvSize, 0, uvSize)
        groupVideoFrameId = (groupVideoFrameId + 1) and 0xFFFF
        if (groupVideoFrameId == 0) groupVideoFrameId = 1
        val frameId = groupVideoFrameId
        val chunkCount = (total + GROUP_VIDEO_CHUNK_SIZE - 1) / GROUP_VIDEO_CHUNK_SIZE
        if (chunkCount <= 0 || chunkCount > MAX_GROUP_VIDEO_CHUNKS) return false
        for (index in 0 until chunkCount) {
            val start = index * GROUP_VIDEO_CHUNK_SIZE
            val length = minOf(GROUP_VIDEO_CHUNK_SIZE, total - start)
            val packet = ByteArray(GROUP_VIDEO_HEADER_SIZE + length)
            packet[0] = GROUP_VIDEO_PACKET
            putShortLE(packet, 1, frameId)
            putShortLE(packet, 3, width)
            putShortLE(packet, 5, height)
            putShortLE(packet, 7, index)
            putShortLE(packet, 9, chunkCount)
            frame.copyInto(packet, GROUP_VIDEO_HEADER_SIZE, start, start + length)
            if (!b.groupSendCustomPacket(groupNum, packet)) return false
        }
        return true
    }

    private suspend fun sendGroupFile(contactId: String, groupNum: Int, fileName: String, data: ByteArray) {
        val b = bridge ?: return
        val name = uniqueFileName(fileName, attachmentNamesFor(contactId))
        val messageId = nextId("msg")
        val transferId = nextId("ft")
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
        _transfers.update { it + (transferId to FileTransfer(
            id = transferId, contactId = contactId, messageId = messageId, fileName = name,
            sizeBytes = data.size.toLong(), progressBytes = 0, incoming = false,
            state = FileTransferState.ACTIVE, sha256 = fileTransferHash(name, data.size.toLong()),
        )) }
        val nameBytes = name.encodeToByteArray()
        val chunkSize = 900
        val count = maxOf(1, (data.size + chunkSize - 1) / chunkSize)
        val idBytes = fileTransferHash(name, data.size.toLong()).take(16).chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        var sent = true
        for (index in 0 until count) {
            val start = index * chunkSize
            val end = minOf(data.size, start + chunkSize)
            val chunk = if (start < data.size) data.copyOfRange(start, end) else ByteArray(0)
            val packet = ByteArray(23 + nameBytes.size + chunk.size)
            packet[0] = 1
            idBytes.copyInto(packet, 1, 0, minOf(8, idBytes.size))
            putIntLE(packet, 9, data.size)
            putIntLE(packet, 13, index)
            putIntLE(packet, 17, count)
            packet[21] = (nameBytes.size and 0xFF).toByte()
            packet[22] = ((nameBytes.size ushr 8) and 0xFF).toByte()
            nameBytes.copyInto(packet, 23)
            chunk.copyInto(packet, 23 + nameBytes.size)
            if (!b.groupSendCustomPacket(groupNum, packet)) { sent = false; break }
        }
        _transfers.update { map ->
            map[transferId]?.let { map + (transferId to it.copy(
                progressBytes = if (sent) data.size.toLong() else 0L,
                state = if (sent) FileTransferState.DONE else FileTransferState.CANCELLED,
                verified = sent,
            )) } ?: map
        }
        if (sent) {
            _messages.update { map ->
                map + (contactId to map[contactId].orEmpty().map {
                    if (it.id == messageId) it.copy(state = MessageState.SENT) else it
                })
            }
        }
        notifyChange()
    }

    private fun attachmentNamesFor(contactId: String): List<String?> =
        _messages.value[contactId].orEmpty().map { it.attachmentName }

    private fun putIntLE(out: ByteArray, offset: Int, value: Int) {
        out[offset] = (value and 0xFF).toByte()
        out[offset + 1] = ((value ushr 8) and 0xFF).toByte()
        out[offset + 2] = ((value ushr 16) and 0xFF).toByte()
        out[offset + 3] = ((value ushr 24) and 0xFF).toByte()
    }

    private fun getIntLE(data: ByteArray, offset: Int): Int =
        (data[offset].toInt() and 0xFF) or
            ((data[offset + 1].toInt() and 0xFF) shl 8) or
            ((data[offset + 2].toInt() and 0xFF) shl 16) or
            ((data[offset + 3].toInt() and 0xFF) shl 24)

    private fun putShortLE(out: ByteArray, offset: Int, value: Int) {
        out[offset] = (value and 0xFF).toByte()
        out[offset + 1] = ((value ushr 8) and 0xFF).toByte()
    }

    private fun getShortLE(data: ByteArray, offset: Int): Int =
        (data[offset].toInt() and 0xFF) or ((data[offset + 1].toInt() and 0xFF) shl 8)

    private fun handleGroupVideoPacket(groupId: String, senderKey: String, packet: ByteArray) {
        if (packet.size < GROUP_VIDEO_HEADER_SIZE) return
        val frameId = getShortLE(packet, 1)
        val width = getShortLE(packet, 3)
        val height = getShortLE(packet, 5)
        val chunkIndex = getShortLE(packet, 7)
        val chunkCount = getShortLE(packet, 9)
        if (width < 2 || height < 2 || width > MAX_GROUP_VIDEO_DIMENSION || height > MAX_GROUP_VIDEO_DIMENSION) return
        if (chunkCount <= 0 || chunkCount > MAX_GROUP_VIDEO_CHUNKS || chunkIndex < 0 || chunkIndex >= chunkCount) return
        val ySize = width * height
        val uvSize = (width / 2) * (height / 2)
        val total = ySize + uvSize * 2
        if (total > MAX_GROUP_VIDEO_FRAME_BYTES) return
        val chunk = packet.copyOfRange(GROUP_VIDEO_HEADER_SIZE, packet.size)
        if (chunk.isEmpty()) return
        val cutoff = now() - GROUP_VIDEO_FRAME_TTL_MS
        groupVideoReassembly.entries.removeAll { it.value.startedAt < cutoff }
        val key = "$groupId:$senderKey:$frameId"
        val existing = groupVideoReassembly[key]
        val assembly = if (existing != null && existing.width == width && existing.height == height && existing.chunkCount == chunkCount) {
            existing
        } else {
            if (existing != null) groupVideoReassembly.remove(key)
            while (groupVideoReassembly.size >= MAX_GROUP_VIDEO_PENDING_FRAMES) {
                val oldestKey = groupVideoReassembly.entries.minByOrNull { it.value.startedAt }?.key ?: break
                groupVideoReassembly.remove(oldestKey)
            }
            GroupVideoReassembly(width, height, chunkCount, now()).also { groupVideoReassembly[key] = it }
        }
        assembly.chunks[chunkIndex] = chunk
        if (assembly.chunks.size < chunkCount) return
        groupVideoReassembly.remove(key)
        val frame = ByteArray(total)
        var offset = 0
        for (index in 0 until chunkCount) {
            val part = assembly.chunks[index] ?: return
            if (offset + part.size > total) return
            part.copyInto(frame, offset)
            offset += part.size
        }
        if (offset != total) return
        videoFrameFlow.tryEmit(
            ToxEvent.CallVideoFrame(
                contactId = groupId,
                width = width,
                height = height,
                y = frame.copyOfRange(0, ySize),
                u = frame.copyOfRange(ySize, ySize + uvSize),
                v = frame.copyOfRange(ySize + uvSize, ySize + uvSize * 2),
            ),
        )
    }

    private fun clearGroupVideoReassembly() {
        groupVideoReassembly.clear()
        groupVideoFrameId = 0
    }

    private fun saveIncomingMedia(fileName: String, bytes: ByteArray) {
        runCatching {
            val dir = MEDIA_DIR().apply { mkdirs() }
            val file = File(dir, mediaStorageFileName(fileName))
            val tmp = File(dir, file.name + ".tmp")
            tmp.writeBytes(bytes)
            if (!tmp.renameTo(file)) {
                file.writeBytes(bytes)
                tmp.delete()
            }
        }
    }

    private fun incomingMediaKind(fileName: String): MessageKind {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "jpg", "jpeg", "png", "webp", "gif" -> MessageKind.IMAGE
            "mp4", "webm", "mkv", "mov" -> MessageKind.VIDEO
            "wav", "mp3", "m4a", "ogg", "opus" -> MessageKind.VOICE
            else -> MessageKind.FILE
        }
    }

    private fun MEDIA_DIR(): File = File(System.getProperty("user.home") ?: ".", ".nodexa/media")

    override suspend fun createGroup(name: String): Result<Unit> {
        val result = super.createGroup(name)
        if (result.isSuccess) {
            val id = _contacts.value.lastOrNull { it.isGroup }?.id
            val b = bridge
            if (id != null && b != null) {
                val myName = _myName.value.ifBlank { "Nodexa" }
                val g = b.groupNew(1, name.trim(), myName)
                if (g >= 0) {
                    groupNumbers[id] = g
                    groupIdsByNumber[g] = id
                }
            }
        }
        return result
    }

    override suspend fun inviteToGroup(groupId: String, contactId: String): Result<Unit> {
        val result = super.inviteToGroup(groupId, contactId)
        if (result.isSuccess) {
            val b = bridge
            val g = groupNumbers[groupId]
            val fn = realFriends[contactId]
            if (b != null && g != null && fn != null) b.groupInviteFriend(g, fn)
        }
        return result
    }

    override suspend fun acceptGroupInvite(inviteId: String): Result<Unit> {
        val pending = pendingGroupInvites[inviteId]
        val b = bridge
        if (pending != null && b != null) {
            val myName = _myName.value.ifBlank { "Nodexa" }
            val g = b.groupInviteAccept(pending.first, pending.second, myName)
            if (g >= 0) {
                val invite = _groupInvites.value.firstOrNull { it.id == inviteId }
                val result = super.acceptGroupInvite(inviteId)
                if (result.isSuccess && invite != null) {
                    groupNumbers[invite.groupId] = g
                    groupIdsByNumber[g] = invite.groupId
                    pendingGroupInvites.remove(inviteId)
                }
                return result
            }
        }
        pendingGroupInvites.remove(inviteId)
        return super.acceptGroupInvite(inviteId)
    }

    override suspend fun declineGroupInvite(inviteId: String) {
        pendingGroupInvites.remove(inviteId)
        super.declineGroupInvite(inviteId)
    }

    override suspend fun leaveGroup(groupId: String) {
        val g = groupNumbers.remove(groupId)
        if (g != null) {
            bridge?.groupLeave(g)
            groupIdsByNumber.remove(g)
        }
        pendingGroupInvites.entries.removeAll { it.value.first == g }
        super.leaveGroup(groupId)
    }

    override suspend fun updateGroupProfile(
        groupId: String,
        name: String,
        topic: String,
        description: String,
        greeting: String,
        avatarKey: String?,
    ): Result<Unit> {
        val result = super.updateGroupProfile(groupId, name, topic, description, greeting, avatarKey)
        if (result.isSuccess) {
            val g = groupNumbers[groupId]
            if (g != null) bridge?.groupSetTopic(g, topic.trim().take(120))
        }
        return result
    }

    override suspend fun setGroupMemberRole(groupId: String, contactId: String, role: String): Result<Unit> {
        val result = super.setGroupMemberRole(groupId, contactId, role)
        if (result.isSuccess) {
            val g = groupNumbers[groupId]
            val peerId = groupPeerIdFor(groupId, contactId)
            if (g != null && peerId != null) {
                val nativeRole = when (GroupRoles.normalize(role)) {
                    GroupRoles.MODERATOR -> 1
                    GroupRoles.OBSERVER -> 3
                    else -> 2
                }
                bridge?.groupSetRole(g, peerId, nativeRole)
            }
        }
        return result
    }

    override suspend fun removeGroupMember(groupId: String, contactId: String): Result<Unit> {
        val result = super.removeGroupMember(groupId, contactId)
        if (result.isSuccess) {
            val g = groupNumbers[groupId]
            val peerId = groupPeerIdFor(groupId, contactId)
            if (g != null && peerId != null) bridge?.groupKickPeer(g, peerId)
        }
        return result
    }

    private fun groupPeerIdFor(groupId: String, contactId: String): Int? {
        val b = bridge ?: return null
        val g = groupNumbers[groupId] ?: return null
        val target = contactId.lowercase()
        return b.groupPeers(g).firstOrNull { b.groupPeerPublicKey(g, it)?.lowercase() == target }
    }

    private fun roleName(nativeRole: Int): String = when (nativeRole) {
        0 -> GroupRoles.OWNER
        1 -> GroupRoles.MODERATOR
        3 -> GroupRoles.OBSERVER
        else -> GroupRoles.MEMBER
    }

    // ---- native bridge plumbing ----

    private fun bootstrap(b: ToxCoreBridge) {
        val nodes = activeBootstrapNodes(_settings.value).distinctBy { "${it.host}:${it.port}" }
        nodes.forEach { node ->
            b.bootstrap(node.host, node.port, node.publicKey)
            b.addTcpRelay(node.host, node.port, node.publicKey)
        }
    }

    private fun syncFriendMaps(b: ToxCoreBridge) {
        realFriends.clear()
        friendNumbers.clear()
        b.friendList().forEach { fn ->
            val pub = b.friendPublicKey(fn) ?: return@forEach
            realFriends[pub] = fn
            friendNumbers[fn] = pub
            if (_contacts.value.none { it.id == pub }) {
                val name = b.friendName(fn).ifBlank { "Friend ${pub.takeLast(4)}" }
                _contacts.update {
                    it + Contact(
                        id = pub,
                        name = name,
                        lastSeen = now(),
                        connectionStatus = connectionFromTox(b.friendConnectionStatus(fn)),
                        about = b.friendStatusMessage(fn),
                    )
                }
            } else {
                mutateContact(pub) {
                    it.copy(
                        connectionStatus = connectionFromTox(b.friendConnectionStatus(fn)),
                        about = b.friendStatusMessage(fn).ifBlank { it.about },
                    )
                }
            }
        }
    }

    private fun startIterateLoop(b: ToxCoreBridge) {
        val thread = Thread({
            var ticks = 0
            while (realStarted && !Thread.currentThread().isInterrupted) {
                try {
                    b.iterate()
                    while (true) {
                        val event = b.pollEvent() ?: break
                        handleEvent(b, event)
                    }
                    ticks++
                    if (ticks >= 200) {
                        ticks = 0
                        persistSavedata()
                    }
                    Thread.sleep(b.iterationInterval().toLong())
                } catch (_: InterruptedException) {
                    break
                } catch (_: Throwable) {
                    // Keep the iteration loop alive on transient bridge errors.
                }
            }
        }, "nodexa-toxcore")
        thread.isDaemon = true
        thread.start()
        iterateThread = thread
    }

    private fun persistSavedata() {
        val b = bridge ?: return
        val file = savedataFile ?: return
        val data = runCatching { b.savedata() }.getOrNull() ?: return
        runCatching {
            val tmp = File(file.parentFile, file.name + ".tmp")
            tmp.writeBytes(data)
            if (!tmp.renameTo(file)) {
                file.writeBytes(data)
                tmp.delete()
            }
        }
    }

    private fun connectionFromTox(status: Int): ConnectionStatus = when (status) {
        2, 1 -> ConnectionStatus.CONNECTED
        else -> ConnectionStatus.OFFLINE
    }

    private fun touchPeerHealth(contactId: String, udp: Boolean, tcp: Boolean, latencyMs: Int) {
        _peerHealth.update { it + (contactId to PeerHealth(contactId, udp = udp, tcp = tcp, latencyMs = latencyMs)) }
    }

    private fun completeOutgoingTransfer(fn: Int, fileNo: Int, position: Long, done: Boolean) {
        val transferId = outgoingFiles[fn to fileNo] ?: return
        _transfers.update { map ->
            val transfer = map[transferId] ?: return@update map
            val progress = position.coerceAtMost(transfer.sizeBytes).let { if (done) transfer.sizeBytes else it }
            val finished = done || progress >= transfer.sizeBytes
            map + (
                transferId to transfer.copy(
                    progressBytes = progress,
                    state = if (finished) FileTransferState.DONE else FileTransferState.ACTIVE,
                    verified = finished,
                )
                )
        }
        if (done) {
            val contactId = friendNumbers[fn]
            _transfers.value[transferId]?.let { transfer ->
                if (contactId != null) {
                    _messages.update { map ->
                        map + (
                            contactId to map[contactId].orEmpty().map { msg ->
                                if (msg.id == transfer.messageId) msg.copy(state = MessageState.SENT) else msg
                            }
                            )
                    }
                }
            }
            outgoingFiles.remove(fn to fileNo)
            transferFiles.remove(transferId)
            notifyChange()
        }
    }

    private fun handleEvent(b: ToxCoreBridge, event: ToxCoreBridge.Event) {
        when (event.type) {
            NodexaEventTypes.FRIEND_REQUEST -> {
                val pub = event.hex
                val message = event.data?.decodeToString().orEmpty()
                if (pub.length == 64 && _friendRequests.value.none { it.publicKey == pub }) {
                    val request = FriendRequest(
                        id = "req-${pub.takeLast(12)}",
                        publicKey = pub,
                        message = message,
                        timestamp = now(),
                    )
                    _friendRequests.update { it + request }
                    _events.tryEmit(ToxEvent.FriendRequestReceived(request))
                    notifyChange()
                }
            }
            NodexaEventTypes.FRIEND_MESSAGE -> {
                val pub = friendNumbers[event.a] ?: b.friendPublicKey(event.a) ?: return
                friendNumbers[event.a] = pub
                val text = event.data?.decodeToString().orEmpty()
                if (text.startsWith(HUB_WIRE_PREFIX)) {
                    handleHubWire(b.friendName(event.a), text)
                    return
                }
                val message = ChatMessage(
                    id = nextId("msg"),
                    contactId = pub,
                    text = text,
                    sentByMe = false,
                    timestamp = now(),
                    state = MessageState.READ,
                )
                appendMessage(message)
                _unread.update { it + (pub to ((it[pub] ?: 0) + 1)) }
                _events.tryEmit(ToxEvent.MessageReceived(pub, message.id, text))
                notifyChange()
            }
            NodexaEventTypes.FRIEND_CONNECTION -> {
                val pub = friendNumbers[event.a] ?: return
                val status = connectionFromTox(event.b)
                mutateContact(pub) {
                    it.copy(
                        connectionStatus = status,
                        lastSeen = if (status == ConnectionStatus.CONNECTED) now() else it.lastSeen,
                    )
                }
                touchPeerHealth(pub, udp = event.b == 2, tcp = event.b == 1, latencyMs = if (event.b == 0) 0 else 30)
                _events.tryEmit(ToxEvent.ContactConnectionChanged(pub, status))
                notifyChange()
            }
            NodexaEventTypes.FRIEND_NAME -> {
                val pub = friendNumbers[event.a] ?: return
                val name = event.data?.decodeToString().orEmpty()
                if (name.isNotBlank()) {
                    mutateContact(pub) { it.copy(name = name) }
                    notifyChange()
                }
            }
            NodexaEventTypes.FRIEND_STATUS -> {
                val pub = friendNumbers[event.a] ?: return
                mutateContact(pub) { it.copy(about = event.data?.decodeToString().orEmpty()) }
                notifyChange()
            }
            NodexaEventTypes.SELF_CONNECTION -> {
                val status = if (event.a >= 1) ConnectionStatus.CONNECTED else ConnectionStatus.OFFLINE
                _connectionStatus.value = status
                _events.tryEmit(ToxEvent.ContactConnectionChanged("self", status))
            }
            NodexaEventTypes.READ_RECEIPT -> {
                val pub = friendNumbers[event.a] ?: return
                val messageId = pendingReceipts[event.a]?.removeFirstOrNull() ?: return
                _messages.update { map ->
                    map + (pub to map[pub].orEmpty().map { if (it.id == messageId) it.copy(state = MessageState.READ) else it })
                }
                notifyChange()
            }
            NodexaEventTypes.FILE_RECV -> {
                val pub = friendNumbers[event.a] ?: return
                val fileName = event.data?.decodeToString().orEmpty().ifBlank { "file" }
                val transferId = nextId("ft")
                val messageId = nextId("msg")
                val transfer = FileTransfer(
                    id = transferId,
                    contactId = pub,
                    messageId = messageId,
                    fileName = fileName,
                    sizeBytes = event.u64,
                    progressBytes = 0,
                    incoming = true,
                    state = FileTransferState.PENDING,
                )
                _transfers.update { it + (transferId to transfer) }
                _messages.update { map ->
                    map + (
                        pub to (
                            map[pub].orEmpty() + ChatMessage(
                                id = messageId,
                                contactId = pub,
                                text = fileName,
                                sentByMe = false,
                                timestamp = now(),
                                state = MessageState.SENT,
                                kind = incomingMediaKind(fileName),
                                attachmentName = fileName,
                            )
                            )
                        )
                }
                incomingTransfers[event.a to event.b] = transferId
                transferFiles[transferId] = event.a to event.b
                incomingBuffers[event.a to event.b] = java.io.ByteArrayOutputStream()
                incomingNames[event.a to event.b] = fileName
                b.fileControl(event.a, event.b, 0)
                _transfers.update { map ->
                    map[transferId]?.let { map + (transferId to it.copy(state = FileTransferState.ACTIVE)) } ?: map
                }
                notifyChange()
            }
            NodexaEventTypes.FILE_RECV_CHUNK -> {
                val pair = event.a to event.b
                val transferId = incomingTransfers[pair] ?: return
                val done = event.length == 0
                if (!done && event.data != null) {
                    incomingBuffers[pair]?.write(event.data)
                }
                if (done) {
                    val bytes = incomingBuffers.remove(pair)?.toByteArray()
                    val fileName = incomingNames.remove(pair)
                    if (bytes != null && fileName != null) {
                        saveIncomingMedia(fileName, bytes)
                    }
                }
                _transfers.update { map ->
                    val transfer = map[transferId] ?: return@update map
                    val progress = if (done) transfer.sizeBytes else (event.u64 + event.length.toLong()).coerceAtMost(transfer.sizeBytes)
                    map + (
                        transferId to transfer.copy(
                            progressBytes = progress,
                            state = if (done) FileTransferState.DONE else FileTransferState.ACTIVE,
                            verified = done,
                        )
                        )
                }
                if (done) {
                    incomingTransfers.remove(pair)
                    transferFiles.remove(transferId)
                    notifyChange()
                }
            }
            NodexaEventTypes.FILE_RECV_CONTROL -> {
                // Remote paused/resumed/cancelled an outgoing transfer.
                val transferId = outgoingFiles[event.a to event.b] ?: return
                when (event.c) {
                    1 -> _transfers.update { m -> m[transferId]?.let { m + (transferId to it.copy(state = FileTransferState.PAUSED)) } ?: m }
                    2 -> {
                        _transfers.update { m -> m[transferId]?.let { m + (transferId to it.copy(state = FileTransferState.CANCELLED)) } ?: m }
                        outgoingFiles.remove(event.a to event.b)
                        transferFiles.remove(transferId)
                        notifyChange()
                    }
                }
            }
            NodexaEventTypes.FILE_SEND_PROGRESS -> {
                completeOutgoingTransfer(event.a, event.b, event.u64, done = event.c == 1)
            }
            NodexaEventTypes.GROUP_MESSAGE -> {
                val g = event.a
                val groupId = groupIdsByNumber[g] ?: return
                val pub = event.hex.lowercase()
                val b = bridge
                val memberName = _groupMembers.value[groupId].orEmpty().firstOrNull { it.contactId.equals(pub, true) }?.name
                val senderName = memberName?.takeIf { it.isNotBlank() }
                    ?: b?.groupPeerName(g, event.c)?.takeIf { it.isNotBlank() }
                    ?: "Member"
                val text = event.data?.decodeToString().orEmpty()
                val msg = ChatMessage(
                    id = nextId("msg"),
                    contactId = groupId,
                    text = if (event.b == 1) "* $senderName $text" else text,
                    sentByMe = false,
                    senderName = senderName,
                    timestamp = now(),
                    state = MessageState.READ,
                )
                appendMessage(msg)
                _events.tryEmit(ToxEvent.MessageReceived(groupId, msg.id, text))
                notifyChange()
            }
            NodexaEventTypes.GROUP_INVITE -> {
                val friend = event.a
                val data = event.data ?: return
                val groupName = runCatching { event.hex.chunked(2).map { it.toInt(16).toByte() }.toByteArray().decodeToString() }.getOrDefault("")
                    .ifBlank { "Group invitation" }
                val inviterId = friendNumbers[friend] ?: "friend-${friend}"
                val inviterName = _contacts.value.firstOrNull { it.id == inviterId }?.name?.ifBlank { inviterId } ?: "Friend"
                val inviteId = "ngc-${friend}-${System.currentTimeMillis()}"
                val invite = GroupInvite(
                    id = inviteId,
                    groupId = "grp-$inviteId",
                    groupName = groupName,
                    inviterId = inviterId,
                    inviterName = inviterName,
                    timestamp = now(),
                )
                pendingGroupInvites[inviteId] = friend to data
                _groupInvites.update { list -> list + invite }
                _events.tryEmit(ToxEvent.GroupInviteReceived(invite))
                notifyChange()
            }
            NodexaEventTypes.GROUP_PEER_NAME -> {
                val groupId = groupIdsByNumber[event.a] ?: return
                val pub = event.hex.lowercase()
                val newName = event.data?.decodeToString().orEmpty()
                if (pub.isNotEmpty()) {
                    _groupMembers.update { map ->
                        val list = map[groupId].orEmpty()
                        val updated = if (list.any { it.contactId.equals(pub, true) }) {
                            list.map { if (it.contactId.equals(pub, true)) it.copy(name = newName) else it }
                        } else {
                            list + GroupMember(pub, GroupRoles.MEMBER, newName)
                        }
                        map + (groupId to updated)
                    }
                    notifyChange()
                }
            }
            NodexaEventTypes.GROUP_PEER_JOIN -> {
                val groupId = groupIdsByNumber[event.a] ?: return
                val pub = event.hex.lowercase()
                if (pub.isNotEmpty()) {
                    val role = roleName(bridge?.groupPeerRole(event.a, event.b) ?: 2)
                    val name = bridge?.groupPeerName(event.a, event.b).orEmpty()
                    _groupMembers.update { map ->
                        val list = map[groupId].orEmpty().filterNot { it.contactId.equals(pub, true) }
                        map + (groupId to list + GroupMember(pub, role, name))
                    }
                    notifyChange()
                }
            }
            NodexaEventTypes.GROUP_PEER_EXIT -> {
                val groupId = groupIdsByNumber[event.a] ?: return
                val pub = event.hex.lowercase()
                if (pub.isNotEmpty()) {
                    _groupMembers.update { map -> map + (groupId to map[groupId].orEmpty().filterNot { it.contactId.equals(pub, true) }) }
                    notifyChange()
                }
            }
            NodexaEventTypes.AUDIO_FRAME -> {
                val contactId = friendNumbers[event.a] ?: return
                val data = event.data ?: return
                audioFrameFlow.tryEmit(
                    ToxEvent.CallAudioFrame(
                        contactId = contactId,
                        pcm = data,
                        sampleCount = event.b,
                        channels = event.c.coerceAtLeast(1),
                        sampleRate = event.u64.toInt().coerceAtLeast(8000),
                    ),
                )
            }
            NodexaEventTypes.VIDEO_FRAME -> {
                val contactId = friendNumbers[event.a] ?: return
                val data = event.data ?: return
                val width = event.c
                val height = event.b
                if (width <= 0 || height <= 0) return
                val ySize = width * height
                val uvSize = (width / 2) * (height / 2)
                if (data.size < ySize + uvSize * 2) return
                videoFrameFlow.tryEmit(
                    ToxEvent.CallVideoFrame(
                        contactId = contactId,
                        width = width,
                        height = height,
                        y = data.copyOfRange(0, ySize),
                        u = data.copyOfRange(ySize, ySize + uvSize),
                        v = data.copyOfRange(ySize + uvSize, ySize + uvSize * 2),
                    ),
                )
            }
            NodexaEventTypes.GROUP_CUSTOM_PACKET -> {
                val groupId = groupIdsByNumber[event.a] ?: return
                val packet = event.data ?: return
                if (packet.size > 1 && packet[0].toInt() == 2) {
                    val pcm = packet.copyOfRange(1, packet.size)
                    audioFrameFlow.tryEmit(
                        ToxEvent.CallAudioFrame(
                            contactId = groupId,
                            pcm = pcm,
                            sampleCount = pcm.size / 2,
                            channels = 1,
                            sampleRate = 16_000,
                        ),
                    )
                    return
                }
                if (packet.isNotEmpty() && packet[0] == GROUP_VIDEO_PACKET) {
                    handleGroupVideoPacket(groupId, event.hex.lowercase(), packet)
                    return
                }
                if (packet.size < 23 || packet[0].toInt() != 1) return
                val total = getIntLE(packet, 9)
                val index = getIntLE(packet, 13)
                val count = getIntLE(packet, 17)
                val nameLen = (packet[21].toInt() and 0xFF) or ((packet[22].toInt() and 0xFF) shl 8)
                if (total < 0 || count <= 0 || index < 0 || index >= count || nameLen <= 0 || 23 + nameLen > packet.size) return
                val fileId = packet.copyOfRange(1, 9).joinToString("") { "%02x".format(it.toInt() and 0xFF) }
                val name = packet.copyOfRange(23, 23 + nameLen).decodeToString()
                val chunk = packet.copyOfRange(23 + nameLen, packet.size)
                val key = "${event.a}:$fileId"
                groupIncomingMeta[key] = name to total
                val parts = groupIncomingParts.getOrPut(key) { mutableMapOf() }
                parts[index] = chunk
                if (parts.size == count) {
                    val out = ByteArray(total)
                    var offset = 0
                    var complete = true
                    for (i in 0 until count) {
                        val part = parts[i]
                        if (part == null || offset + part.size > total) { complete = false; break }
                        part.copyInto(out, offset)
                        offset += part.size
                    }
                    groupIncomingParts.remove(key)
                    val fileName = groupIncomingMeta.remove(key)?.first ?: name
                    if (complete) {
                        saveIncomingMedia(fileName, out)
                        val transferId = nextId("ft")
                        val messageId = nextId("msg")
                        val sender = _groupMembers.value[groupId].orEmpty()
                            .firstOrNull { it.contactId.equals(event.hex, true) }?.name?.takeIf { it.isNotBlank() }
                            ?: "Member"
                        _transfers.update { map -> map + (transferId to FileTransfer(
                            id = transferId, contactId = groupId, messageId = messageId, fileName = fileName,
                            sizeBytes = total.toLong(), progressBytes = total.toLong(), incoming = true,
                            state = FileTransferState.DONE, sha256 = fileTransferHash(fileName, total.toLong()), verified = true,
                        )) }
                        appendMessage(ChatMessage(
                            id = messageId, contactId = groupId, text = fileName, sentByMe = false,
                            senderName = sender, timestamp = now(), state = MessageState.READ,
                            kind = incomingMediaKind(fileName), attachmentName = fileName,
                        ))
                        notifyChange()
                    }
                }
            }
            NodexaEventTypes.CALL_INCOMING -> {
                val pub = friendNumbers[event.a] ?: return
                val video = event.b == 1
                _calls.value = CallInfo(contactId = pub, video = video, state = CallState.RINGING, outgoing = false)
                _events.tryEmit(ToxEvent.IncomingCall(pub, video))
            }
            NodexaEventTypes.CALL_STATE -> {
                val pub = friendNumbers[event.a] ?: return
                val state = event.c
                val finished = (state and 1) != 0 || (state and 2) != 0
                if (finished) {
                    val current = _calls.value ?: return
                    if (current.contactId != pub) return
                    val answered = current.state == CallState.ACTIVE
                    val duration = current.startedAt?.let { ((now() - it) / 1000).toInt().coerceAtLeast(0) } ?: 0
                    _callLog.update {
                        listOf(
                            CallRecord(
                                id = nextId("call"),
                                contactId = pub,
                                video = current.video,
                                outgoing = current.outgoing,
                                answered = answered,
                                durationSeconds = duration,
                                timestamp = now(),
                            ),
                        ) + it
                    }
                    _calls.value = null
                    _muted.value = false
                    _speakerOn.value = false
                    _audioRoute.value = AudioRoutes.EARPIECE
                    _cameraOn.value = true
                    _events.tryEmit(ToxEvent.CallStateChanged(pub, current.copy(state = CallState.ENDED)))
                    notifyChange()
                } else {
                    val active = (state and 16) != 0 || (state and 32) != 0 || (state and 4) != 0 || (state and 8) != 0
                    val current = _calls.value
                    if (active && current != null && current.contactId == pub && current.state != CallState.ACTIVE) {
                        val updated = current.copy(state = CallState.ACTIVE, startedAt = now())
                        _calls.value = updated
                        _events.tryEmit(ToxEvent.CallStateChanged(pub, updated))
                    }
                }
            }
        }
    }

    override fun backupPayloadExtra(): String {
        val bytes = savedataFile?.takeIf { it.exists() }?.let { runCatching { it.readBytes() }.getOrNull() } ?: return ""
        return hexEncode(bytes)
    }

    override fun restorePayloadExtra(extra: String): Boolean {
        if (extra.isBlank()) return true
        val bytes = hexDecode(extra) ?: return false
        val file = savedataFile ?: return true
        runCatching { file.writeBytes(bytes) }.getOrElse { return false }
        val previous = bridge ?: return true
        stopIterateLoop()
        runCatching { previous.close() }
        bridge = null
        realFriends.clear()
        friendNumbers.clear()
        pendingReceipts.clear()
        transferFiles.clear()
        outgoingFiles.clear()
        incomingTransfers.clear()
        incomingBuffers.clear()
        incomingNames.clear()
        groupNumbers.clear()
        groupIdsByNumber.clear()
        pendingGroupInvites.clear()
        groupIncomingMeta.clear()
        groupIncomingParts.clear()
        clearGroupVideoReassembly()
        val s = _settings.value
        val reopened = ToxCoreBridge.open(
            dataDir = file.parentFile?.absolutePath,
            savedata = bytes,
            udp = effectiveUdpEnabled(s),
            localDiscovery = s.localDiscovery,
            proxyHost = s.proxyHost.ifBlank { null },
            proxyPort = s.proxyPort,
            proxyType = when (ProxyTypes.normalize(s.proxyType)) {
                ProxyTypes.SOCKS5 -> 1
                ProxyTypes.HTTP -> 2
                else -> 0
            },
        ) ?: return false
        bridge = reopened
        realStarted = true
        syncFriendMaps(reopened)
        if (bootstrapNetwork) bootstrap(reopened)
        reopened.selfAddress()?.let { addr -> ToxId.parse(addr).getOrNull()?.let { _toxId.value = it } }
        startIterateLoop(reopened)
        return true
    }

    private class GroupVideoReassembly(
        val width: Int,
        val height: Int,
        val chunkCount: Int,
        val startedAt: Long,
    ) {
        val chunks = mutableMapOf<Int, ByteArray>()
    }

    private companion object {
        const val MAX_REQUEST_MESSAGE = 300
        const val MAX_PENDING_REQUESTS = 50
        const val HUB_WIRE_PREFIX = "\u0001NX1:"
        const val GROUP_VIDEO_PACKET: Byte = 3
        const val GROUP_VIDEO_HEADER_SIZE = 11
        const val GROUP_VIDEO_CHUNK_SIZE = 900
        const val MAX_GROUP_VIDEO_DIMENSION = 4096
        const val MAX_GROUP_VIDEO_FRAME_BYTES = 1 shl 20
        const val MAX_GROUP_VIDEO_CHUNKS = 2048
        const val MAX_GROUP_VIDEO_PENDING_FRAMES = 8
        const val GROUP_VIDEO_FRAME_TTL_MS = 3_000L
    }
}
