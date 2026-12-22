package com.bvmdebu.nodexa.core

import com.bvmdebu.nodexa.core.model.*
import com.bvmdebu.nodexa.core.store.InMemoryNodexaStorage
import com.bvmdebu.nodexa.core.store.NodexaStorage
import com.bvmdebu.nodexa.core.tox.StubToxClient
import com.bvmdebu.nodexa.core.tox.ToxEvent
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock

/**
 * Test-only fixture client. Production StubToxClient ships with no demo data;
 * tests opt into the old sample conversations explicitly through this subclass.
 */
class SeededStubClient(
    storage: NodexaStorage = InMemoryNodexaStorage(),
    ringTimeoutMs: Long = 30_000L,
) : StubToxClient(storage, ringTimeoutMs) {
    private val backing = storage
    private val testRingTimeoutMs = ringTimeoutMs

    override suspend fun start(options: ToxOptions) {
        val hadSnapshot = runCatching { backing.load() }.getOrNull() != null
        super.start(options)
        if (!hadSnapshot) {
            seedForTest()
            notifyChange()
        }
    }

    override suspend fun sendMessage(contactId: String, text: String, replyToId: String?) {
        super.sendMessage(contactId, text, replyToId)
        if (contactId == "g1") {
            scope.launch {
                delay(200)
                if (_calls.value != null) return@launch
                val sender = _groupMembers.value["g1"].orEmpty().firstOrNull { it.contactId != ME_ID }
                appendMessage(
                    ChatMessage(
                        id = nextId("msg"),
                        contactId = "g1",
                        text = "Sounds good!",
                        sentByMe = false,
                        timestamp = now(),
                        state = MessageState.READ,
                        senderId = sender?.contactId,
                        senderName = sender?.name?.ifBlank { sender.contactId },
                    ),
                )
            }
        }
    }

    suspend fun simulateIncomingCall() {
        if (_calls.value != null) return
        val call = CallInfo(contactId = "c1", video = false, state = CallState.RINGING, outgoing = false)
        _calls.value = call
        _audioRoute.value = AudioRoutes.EARPIECE
        _events.emit(ToxEvent.IncomingCall(call.contactId, call.video))
        scope.launch {
            delay(testRingTimeoutMs)
            if (_calls.value == call && _calls.value?.state == CallState.RINGING) {
                _callLog.update {
                    listOf(
                        CallRecord(
                            id = nextId("call"),
                            contactId = call.contactId,
                            video = call.video,
                            outgoing = false,
                            answered = false,
                            durationSeconds = 0,
                            timestamp = now(),
                        ),
                    ) + it
                }
                _events.tryEmit(ToxEvent.CallStateChanged(call.contactId, call.copy(state = CallState.ENDED)))
                _calls.value = null
                _muted.value = false
                _speakerOn.value = false
                _audioRoute.value = AudioRoutes.EARPIECE
                _cameraOn.value = true
                notifyChange()
            }
        }
    }

    private fun seedForTest() {
        val now = now()
        _contacts.value = seedContacts()
        _messages.value = seedMessages()
        _friendRequests.value = seedRequests()
        _hubPosts.value = seedHub()
        _hubDataBytes.value = 184_320L
        _stories.value = seedStories()
        _groupMembers.value = seedGroupMembers()
        _groupInvites.value = seedGroupInvites()
        _callLog.value = seedCallLog()
        _unread.value = mapOf("c2" to 1)
        _peerHealth.value = mapOf(
            "c1" to PeerHealth("c1", udp = true, tcp = true, latencyMs = 24),
            "c2" to PeerHealth("c2", udp = false, tcp = true, latencyMs = 140),
            "c3" to PeerHealth("c3", udp = false, tcp = false, latencyMs = 0),
            "c4" to PeerHealth("c4", udp = true, tcp = true, latencyMs = 38),
        )
        notifyChange()
    }

    private companion object {
        const val ME_ID = "me"

        const val MINUTE = 60_000L
        const val HOUR = 3_600_000L
        const val DAY = 86_400_000L

        fun nowMs(): Long = Clock.System.now().toEpochMilliseconds()

        val replies = mapOf(
            "c1" to listOf("Haha exactly!", "Sounds perfect.", "See you then!"),
            "c2" to listOf("Yes, still on.", "Give me five minutes."),
            "g1" to listOf("Count me in!", "Bringing snacks."),
            "g2" to listOf("On it.", "Thanks for the update."),
        )

        fun seedContacts(): List<Contact> {
            val now = nowMs()
            return listOf(
                Contact(
                    id = "c1",
                    name = "Alice",
                    lastSeen = now - 30_000,
                    connectionStatus = ConnectionStatus.CONNECTED,
                    pinned = true,
                    about = "Chasing sunrise trails",
                    avatarKey = "sunset",
                ),
                Contact(
                    id = "c2",
                    name = "Bob",
                    lastSeen = now - MINUTE,
                    connectionStatus = ConnectionStatus.CONNECTING,
                    muted = true,
                    about = "Building things after dark",
                    avatarKey = "ocean",
                ),
                Contact(
                    id = "c3",
                    name = "Carol",
                    lastSeen = now - 90 * MINUTE,
                    connectionStatus = ConnectionStatus.OFFLINE,
                    about = "Offline for a while",
                    avatarKey = "forest",
                ),
                Contact(
                    id = "g1",
                    name = "Weekend Trip",
                    lastSeen = null,
                    connectionStatus = ConnectionStatus.CONNECTED,
                    isGroup = true,
                    memberCount = 5,
                    about = "Trail starts Saturday at 7am",
                    topic = "Saturday 7am · North gate parking lot",
                    greeting = "Welcome to Weekend Trip! Trail starts Saturday 7am.",
                ),
                Contact(
                    id = "g2",
                    name = "Project Team",
                    lastSeen = null,
                    connectionStatus = ConnectionStatus.CONNECTED,
                    isGroup = true,
                    memberCount = 8,
                    about = "Planning the next release",
                    topic = "Release 0.3 prep · reviews Friday",
                    greeting = "Welcome to the Project Team — say hi!",
                ),
                Contact(
                    id = "c4",
                    name = "Dave",
                    lastSeen = now - 3 * DAY,
                    connectionStatus = ConnectionStatus.OFFLINE,
                    archived = true,
                    about = "Old projects",
                ),
            )
        }

        fun seedMessages(): Map<String, List<ChatMessage>> {
            val now = nowMs()
            return mapOf(
                "c1" to listOf(
                    ChatMessage("m1", "c1", "Hey! Welcome to Nodexa.", false, now - 52 * MINUTE, MessageState.READ),
                    ChatMessage("m2", "c1", "Thanks! The Compose UI feels great.", true, now - 48 * MINUTE, MessageState.READ),
                    ChatMessage("m3", "c1", "Calls and file transfer work too.", false, now - 44 * MINUTE, MessageState.READ, reaction = "love"),
                    ChatMessage(
                        "m4", "c1", "Sending the trail map for Saturday.", true, now - 40 * MINUTE, MessageState.READ,
                        replyToText = "Calls and file transfer work too.",
                    ),
                    ChatMessage(
                        "m5", "c1", "trail-map.pdf", true, now - 36 * MINUTE, MessageState.READ,
                        kind = MessageKind.FILE, attachmentName = "trail-map.pdf",
                    ),
                    ChatMessage(
                        "m6", "c1", "sunrise.jpg", false, now - 28 * MINUTE, MessageState.READ,
                        kind = MessageKind.IMAGE, attachmentName = "sunrise.jpg",
                    ),
                    ChatMessage(
                        "m7", "c1", "Voice message", false, now - 14 * MINUTE, MessageState.READ,
                        kind = MessageKind.VOICE, durationMs = 12_000,
                    ),
                    ChatMessage(
                        "m17", "c1", "Trail notes: https://nodexa.chat/trails\n> start early, bring layers", false,
                        now - 9 * MINUTE, MessageState.READ,
                    ),
                    ChatMessage("m8", "c1", "See you at 7!", true, now - 4 * MINUTE, MessageState.DELIVERED),
                ),
                "c2" to listOf(
                    ChatMessage("m9", "c2", "Are we still on for the call?", false, now - 8 * MINUTE, MessageState.DELIVERED),
                ),
                "c3" to listOf(
                    ChatMessage("m10", "c3", "Ping me when you're free.", false, now - 26 * HOUR, MessageState.READ),
                ),
                "g1" to listOf(
                    ChatMessage(
                        "m11", "g1", "Trail starts Saturday 7am!", false, now - 120 * MINUTE, MessageState.READ,
                        senderId = "c1", senderName = "Alice",
                    ),
                    ChatMessage(
                        "m12", "g1", "North gate parking lot works for everyone?", false, now - 100 * MINUTE, MessageState.READ,
                        senderId = "c2", senderName = "Bob",
                    ),
                    ChatMessage("m13", "g1", "Works for me. I'll bring snacks.", true, now - 90 * MINUTE, MessageState.READ),
                    ChatMessage("m18", "g1", "/me booked the shuttle for 7", true, now - 88 * MINUTE, MessageState.READ),
                ),
                "g2" to listOf(
                    ChatMessage(
                        "m14", "g2", "Sprint review moved to 4pm.", false, now - 300 * MINUTE, MessageState.READ,
                        senderId = "c1", senderName = "Alice",
                    ),
                    ChatMessage("m15", "g2", "Got it, thanks for the heads up.", true, now - 290 * MINUTE, MessageState.READ),
                ),
                "c4" to listOf(
                    ChatMessage("m16", "c4", "Let's catch up sometime.", false, now - 3 * DAY, MessageState.READ),
                ),
            )
        }

        fun seedRequests(): List<FriendRequest> {
            val now = nowMs()
            return listOf(
                FriendRequest(
                    "r1",
                    "A1B2C3D4E5F6A1B2C3D4E5F6A1B2C3D4E5F6A1B2C3D4E5F6A1B2C3D4E5F61234",
                    "Hi, met you at the meetup.",
                    now - 3 * HOUR,
                ),
            )
        }

        fun seedHub(): List<HubPost> {
            val now = nowMs()
            return listOf(
                HubPost(
                    id = "p1",
                    author = "Alice",
                    text = "Sunrise over the hills today. Stunning!",
                    timestamp = now - 25 * MINUTE,
                    likes = 12,
                    mediaLabel = "Photo",
                    views = 34,
                    comments = listOf(
                        PostComment("pc1", "p1", "Bob", "Wish I was there!", now - 18 * MINUTE),
                        PostComment("pc2", "p1", "Nodexa User", "Incredible colors.", now - 10 * MINUTE),
                    ),
                ),
                HubPost(
                    id = "p2",
                    author = "Bob",
                    text = "Nodexa group calls are surprisingly crisp.",
                    timestamp = now - 3 * HOUR,
                    likes = 7,
                    views = 19,
                    comments = listOf(
                        PostComment("pc3", "p2", "Alice", "Right? Zero lag.", now - 2 * HOUR),
                    ),
                ),
                HubPost(
                    id = "p3",
                    author = "Nodexa User",
                    text = "Just set up Nodexa on all my devices. P2P, no servers, no accounts.",
                    timestamp = now - 26 * HOUR,
                    likes = 15,
                    views = 27,
                    comments = listOf(
                        PostComment("pc4", "p3", "Carol", "Love that it is truly serverless.", now - 20 * HOUR),
                    ),
                ),
            )
        }

        fun seedStories(): List<Story> {
            val now = nowMs()
            return listOf(
                Story("s1", "Alice", "Morning run done.", now - 2 * HOUR),
                Story("s2", "Bob", "Coffee + code.", now - 4 * HOUR, mediaLabel = "Photo"),
            )
        }

        fun seedGroupMembers(): Map<String, List<GroupMember>> = mapOf(
            "g1" to listOf(
                GroupMember(ME_ID, GroupRoles.OWNER, ""),
                GroupMember("c1", GroupRoles.MODERATOR, "Alice"),
                GroupMember("c2", GroupRoles.MEMBER, "Bob"),
                GroupMember("c3", GroupRoles.MEMBER, "Carol"),
                GroupMember("c4", GroupRoles.OBSERVER, "Dave"),
            ),
            "g2" to listOf(
                GroupMember(ME_ID, GroupRoles.OWNER, ""),
                GroupMember("c1", GroupRoles.MODERATOR, "Alice"),
                GroupMember("c2", GroupRoles.MEMBER, "Bob"),
                GroupMember("c3", GroupRoles.MEMBER, "Carol"),
                GroupMember("u1", GroupRoles.MEMBER, "Priya"),
                GroupMember("u2", GroupRoles.MEMBER, "Marco"),
                GroupMember("u3", GroupRoles.OBSERVER, "Sofia"),
                GroupMember("u4", GroupRoles.MEMBER, "Liam"),
            ),
        )

        fun seedGroupInvites(): List<GroupInvite> {
            val now = nowMs()
            return listOf(
                GroupInvite("inv1", "g3", "Design Crew", "c1", "Alice", now - 2 * HOUR),
            )
        }

        fun seedCallLog(): List<CallRecord> {
            val now = nowMs()
            return listOf(
                CallRecord("call-seed-1", "c1", video = true, outgoing = true, answered = true, durationSeconds = 252, timestamp = now - 4 * MINUTE),
                CallRecord("call-seed-2", "c2", video = false, outgoing = false, answered = false, durationSeconds = 0, timestamp = now - 2 * HOUR),
                CallRecord("call-seed-3", "g1", video = false, outgoing = true, answered = true, durationSeconds = 1320, timestamp = now - 26 * HOUR, conference = true),
            )
        }
    }
}
