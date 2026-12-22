package com.bvmdebu.nodexa.core.tox

import com.bvmdebu.nodexa.core.model.CallInfo
import com.bvmdebu.nodexa.core.model.CallRecord
import com.bvmdebu.nodexa.core.model.CallState
import com.bvmdebu.nodexa.core.model.ChatMessage
import com.bvmdebu.nodexa.core.model.ConnectionStatus
import com.bvmdebu.nodexa.core.model.Contact
import com.bvmdebu.nodexa.core.model.DatabaseStats
import com.bvmdebu.nodexa.core.model.FileTransfer
import com.bvmdebu.nodexa.core.model.FriendRequest
import com.bvmdebu.nodexa.core.model.GroupInvite
import com.bvmdebu.nodexa.core.model.GroupMember
import com.bvmdebu.nodexa.core.model.HubPost
import com.bvmdebu.nodexa.core.model.NodexaSettings
import com.bvmdebu.nodexa.core.model.PeerHealth
import com.bvmdebu.nodexa.core.model.RelayStatus
import com.bvmdebu.nodexa.core.model.Story
import com.bvmdebu.nodexa.core.model.ToxId
import com.bvmdebu.nodexa.core.model.ToxOptions
import com.bvmdebu.nodexa.core.model.ToxProfile
import com.bvmdebu.nodexa.core.store.SecureStorage
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow

/** Events emitted by the Tox backend, collected by the UI layer. */
sealed interface ToxEvent {
    data class MessageReceived(val contactId: String, val messageId: String, val text: String) : ToxEvent
    data class FriendRequestReceived(val request: FriendRequest) : ToxEvent
    data class ContactConnectionChanged(val contactId: String, val status: ConnectionStatus) : ToxEvent
    data class FileTransferUpdate(val transfer: FileTransfer) : ToxEvent
    data class CallStateChanged(val contactId: String, val state: CallInfo) : ToxEvent
    data class IncomingCall(val contactId: String, val video: Boolean) : ToxEvent
    data class GroupInviteReceived(val invite: GroupInvite) : ToxEvent

    data class CallAudioFrame(
        val contactId: String,
        val pcm: ByteArray,
        val sampleCount: Int,
        val channels: Int,
        val sampleRate: Int,
    )

    data class CallVideoFrame(
        val contactId: String,
        val width: Int,
        val height: Int,
        val y: ByteArray,
        val u: ByteArray,
        val v: ByteArray,
    )
}

/**
 * Platform-neutral facade over the entire Nodexa feature set.
 *
 * Everything behind this interface is peer-to-peer: messages, files, Social
 * Hub posts, stories, comments and calls travel directly between friends over
 * Tox, while group invitations, group history and group calls use private Tox
 * groups. The only external dependency is the set of Tox DHT bootstrap nodes.
 * There is no central Nodexa service, no accounts and no cloud sync.
 *
 * [StubToxClient] simulates the protocol layer (message state transitions,
 * transfer progress, call lifecycle, p2p feed activity) for tests and the
 * internal wasm preview. Desktop and Android use the native c-toxcore client
 * (`NativeToxClient` over a JNA / JNI bridge) behind this same interface.
 */
interface ToxClient {
    val toxId: StateFlow<ToxId?>
    val myName: StateFlow<String>
    val connectionStatus: StateFlow<ConnectionStatus>
    val contacts: StateFlow<List<Contact>>
    val messages: StateFlow<Map<String, List<ChatMessage>>>
    val typing: StateFlow<Set<String>>
    val transfers: StateFlow<Map<String, FileTransfer>>
    val friendRequests: StateFlow<List<FriendRequest>>
    val calls: StateFlow<CallInfo?>
    val muted: StateFlow<Boolean>
    val speakerOn: StateFlow<Boolean>
    /** Current audio route during a call: Earpiece, Speaker, Headset or Bluetooth. */
    val audioRoute: StateFlow<String>
    val cameraOn: StateFlow<Boolean>
    val callLog: StateFlow<List<CallRecord>>
    val unreadCounts: StateFlow<Map<String, Int>>
    val myAbout: StateFlow<String>
    val hubPosts: StateFlow<List<HubPost>>
    val hubDataBytes: StateFlow<Long>
    val stories: StateFlow<List<Story>>
    val groupMembers: StateFlow<Map<String, List<GroupMember>>>
    val groupInvites: StateFlow<List<GroupInvite>>
    val settings: StateFlow<NodexaSettings>
    /** Live per-friend transport health (UDP/TCP + latency). */
    val peerHealth: StateFlow<Map<String, PeerHealth>>
    /** TCP relay status derived from the active bootstrap directories. */
    val relays: StateFlow<List<RelayStatus>>
    /** Local Tox identity profiles; the first one with `toxId == toxId.value` is active. */
    val profiles: StateFlow<List<ToxProfile>>
    /**
     * Device security surface: PIN app lock and AES-256-GCM encrypted local
     * database. All PINs are derived with PBKDF2; the database key is wrapped
     * under the PIN-derived key so changing the PIN is cheap.
     */
    val security: SecureStorage

    val events: SharedFlow<ToxEvent>

    suspend fun start(options: ToxOptions = ToxOptions())
    suspend fun stop()
    /** Fetches and validates nodes.tox.chat, caching the fresh community directory; falls back silently. */
    suspend fun refreshCommunityNodes(): Result<Int>
    /** Drops the connection, re-bootstraps and flushes queued work once online. */
    suspend fun reconnect(): Result<Unit>

    // Profile
    suspend fun setName(name: String)
    suspend fun setAbout(about: String)
    suspend fun saveSettings(settings: NodexaSettings)
    /** "Online", "Away" or "Busy"; also resets the auto-away idle timer. */
    suspend fun setPresence(presence: String)
    /** Select an avatar preset key, or `null` to clear it back to the identicon gradient. */
    suspend fun setMyAvatar(avatarKey: String?)
    /** Rotates the nospam section: same key, new Tox ID and QR code. */
    suspend fun regenerateNospam(): Result<String>
    /** Encrypts the identity + friend list as a portable `.tox` save string. */
    suspend fun exportToxSave(password: String): Result<String>
    /** Restores identity + contacts from a `.tox` save; wrong password or corrupt data fails. */
    suspend fun importToxSave(data: String, password: String): Result<Unit>
    /** Creates a fresh local identity and switches to it; returns the new profile id. */
    suspend fun createProfile(name: String): Result<String>
    suspend fun switchProfile(profileId: String): Result<Unit>
    suspend fun deleteProfile(profileId: String): Result<Unit>

    // Direct chats
    suspend fun sendMessage(contactId: String, text: String, replyToId: String? = null)
    suspend fun sendImage(contactId: String, fileName: String)
    suspend fun sendVideo(contactId: String, fileName: String, durationMs: Long)
    suspend fun sendVoiceMessage(contactId: String, durationMs: Long, fileName: String? = null)
    suspend fun sendFile(contactId: String, fileName: String, sizeBytes: Long)
    /** Sends a file with its actual bytes over the native file transfer when available. */
    suspend fun sendFileWithData(contactId: String, fileName: String, data: ByteArray) {
        sendFile(contactId, fileName, data.size.toLong())
    }
    suspend fun deleteMessage(contactId: String, messageId: String)
    suspend fun reactToMessage(contactId: String, messageId: String, reaction: String?)
    suspend fun clearChatHistory(contactId: String)
    suspend fun clearUnread(contactId: String)
    suspend fun markUnread(contactId: String)
    suspend fun setPinned(contactId: String, pinned: Boolean)
    suspend fun setMuted(contactId: String, muted: Boolean)
    suspend fun cancelTransfer(transferId: String)
    suspend fun pauseTransfer(transferId: String)
    suspend fun resumeTransfer(transferId: String)

    // Contacts
    suspend fun addContact(toxId: String, message: String): Result<Unit>
    suspend fun acceptRequest(requestId: String): Result<Unit>
    suspend fun declineRequest(requestId: String)
    suspend fun blockContact(contactId: String)
    suspend fun unblockContact(contactId: String)
    suspend fun archiveContact(contactId: String)
    suspend fun unarchiveContact(contactId: String)
    suspend fun setContactAlias(contactId: String, alias: String?)
    suspend fun setFavorite(contactId: String, favorite: Boolean)
    /** Removes the friend; [keepHistory] keeps the local chat transcript for a later re-add. */
    suspend fun removeContact(contactId: String, keepHistory: Boolean = false)

    // Direct calls, conferences and call history
    suspend fun startCall(contactId: String, video: Boolean): Result<Unit>
    suspend fun startConference(participantIds: List<String>, video: Boolean): Result<Unit>
    suspend fun answerCall()
    suspend fun endCall()
    /** Declines an incoming call and sends [text] as a quick reply in the chat. */
    suspend fun declineCallWithMessage(text: String)
    suspend fun toggleMute()
    suspend fun toggleSpeaker()
    /** Routes call audio to Earpiece, Speaker, Headset or Bluetooth. */
    suspend fun setAudioRoute(route: String)
    suspend fun toggleCamera()
    /** Incoming decoded audio frames from an active ToxAV call. */
    val callAudioFrames: Flow<ToxEvent.CallAudioFrame>
        get() = emptyFlow()
    /** Incoming decoded video frames from an active ToxAV call. */
    val callVideoFrames: Flow<ToxEvent.CallVideoFrame>
        get() = emptyFlow()
    /** Sends a mono PCM audio frame (16-bit little-endian) to the active call peer. */
    suspend fun sendCallAudioFrame(pcm: ByteArray, sampleCount: Int, channels: Int, sampleRate: Int): Boolean = false
    /** Sends a planar I420 video frame to the active call peer. */
    suspend fun sendCallVideoFrame(width: Int, height: Int, y: ByteArray, u: ByteArray, v: ByteArray): Boolean = false
    suspend fun deleteCallRecord(recordId: String)
    suspend fun clearCallHistory()

    // Private Tox groups
    suspend fun createGroup(name: String): Result<Unit>
    suspend fun renameGroup(groupId: String, name: String): Result<Unit>
    /** Owner-only edit of the group name, topic, description, greeting and avatar preset. */
    suspend fun updateGroupProfile(
        groupId: String,
        name: String,
        topic: String,
        description: String,
        greeting: String,
        avatarKey: String?,
    ): Result<Unit>
    suspend fun inviteToGroup(groupId: String, contactId: String): Result<Unit>
    /** Owner or moderator kicks a member; observers/moderators cannot remove owners. */
    suspend fun removeGroupMember(groupId: String, contactId: String): Result<Unit>
    /** Owner assigns moderator/member/observer to another member. */
    suspend fun setGroupMemberRole(groupId: String, contactId: String, role: String): Result<Unit>
    /** Opens (creating if needed) a direct chat with a group peer; returns the direct contact id. */
    suspend fun openPrivateChat(groupId: String, memberId: String): Result<String>
    suspend fun leaveGroup(groupId: String)
    suspend fun acceptGroupInvite(inviteId: String): Result<Unit>
    suspend fun declineGroupInvite(inviteId: String)
    suspend fun startGroupCall(groupId: String, video: Boolean): Result<Unit>

    // Social Hub (friend-to-friend posts, comments and stories)
    suspend fun addHubPost(
        text: String,
        audience: List<String> = emptyList(),
        mediaLabel: String? = null,
        attachmentName: String? = null,
        trimMs: Long? = null,
        markup: String? = null,
    ): Result<Unit>
    suspend fun repostHubPost(postId: String): Result<Unit>
    suspend fun deleteHubPost(postId: String): Result<Unit>
    suspend fun likeHubPost(postId: String)
    suspend fun viewHubPost(postId: String)
    suspend fun addComment(postId: String, text: String): Result<Unit>
    suspend fun deleteComment(postId: String, commentId: String): Result<Unit>
    suspend fun addStory(
        text: String,
        mediaLabel: String? = null,
        attachmentName: String? = null,
        trimMs: Long? = null,
        markup: String? = null,
    ): Result<Unit>
    suspend fun deleteStory(storyId: String): Result<Unit>
    /** Save/download a status so it survives the 24-hour expiry. */
    suspend fun setStorySaved(storyId: String, saved: Boolean): Result<Unit>

    // Encrypted local backup
    /** Exports a portable password-encrypted archive ([BACKUP_ARCHIVE_PREFIX] + salt + blob). */
    suspend fun exportBackup(password: String): Result<String>
    /** Transactionally restores the encrypted archive; wrong password or corrupt data fails untouched. */
    suspend fun restoreBackup(password: String, archive: String): Result<Unit>
    // Maintenance tools
    /** Clears transient caches (data meter, finished transfers, typing flags). */
    suspend fun clearAppCache(): Result<Unit>
    suspend fun databaseStats(): DatabaseStats
    /** Compacts the local store (drops orphaned rows) and returns fresh stats. */
    suspend fun vacuumDatabase(): Result<DatabaseStats>
}
