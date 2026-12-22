package com.bvmdebu.nodexa.core.tox

import java.io.File

internal object JniToxBridge {
    private val loaded: Boolean = runCatching { System.loadLibrary("nodexa_tox") }.isSuccess
    val available: Boolean get() = loaded
    private val lock = java.util.concurrent.locks.ReentrantLock()

    private inline fun <T> locked(block: () -> T): T {
        lock.lock()
        try {
            return block()
        } finally {
            lock.unlock()
        }
    }

    private external fun nativeOpenRaw(
        dataDir: String?,
        savedata: ByteArray?,
        savedataLen: Int,
        udp: Int,
        localDiscovery: Int,
        proxyHost: String?,
        proxyPort: Int,
        proxyType: Int,
    ): Long

    private external fun nativeFreeRaw(handle: Long)
    private external fun nativeIterateRaw(handle: Long)
    private external fun nativeIntervalRaw(handle: Long): Int
    private external fun nativePollEventRaw(handle: Long, out: LongArray, hexOut: ByteArray): ByteArray?
    private external fun nativeSavedataRaw(handle: Long): ByteArray?
    private external fun nativeSelfAddressRaw(handle: Long): String?
    private external fun nativeSetNospamRaw(handle: Long, nospam: Int)
    private external fun nativeSetSelfNameRaw(handle: Long, name: String): Boolean
    private external fun nativeSetSelfStatusRaw(handle: Long, message: String): Boolean
    private external fun nativeSelfNameRaw(handle: Long): String?
    private external fun nativeSelfStatusRaw(handle: Long): String?
    private external fun nativeBootstrapRaw(handle: Long, host: String, port: Int, keyHex: String): Boolean
    private external fun nativeAddTcpRelayRaw(handle: Long, host: String, port: Int, keyHex: String): Boolean
    private external fun nativeAddFriendRaw(handle: Long, addressHex: String, message: String): Int
    private external fun nativeAddFriendNoRequestRaw(handle: Long, pubkeyHex: String): Int
    private external fun nativeFriendListRaw(handle: Long): IntArray?
    private external fun nativeFriendPublicKeyRaw(handle: Long, friendNumber: Int): String?
    private external fun nativeFriendNameRaw(handle: Long, friendNumber: Int): String?
    private external fun nativeFriendStatusRaw(handle: Long, friendNumber: Int): String?
    private external fun nativeFriendConnectionRaw(handle: Long, friendNumber: Int): Int
    private external fun nativeDeleteFriendRaw(handle: Long, friendNumber: Int): Boolean
    private external fun nativeSendMessageRaw(handle: Long, friendNumber: Int, text: String): Int
    private external fun nativeSendFileRaw(handle: Long, friendNumber: Int, kind: Int, sizeBytes: Long, name: String): Int
    private external fun nativeSendFileDataRaw(handle: Long, friendNumber: Int, kind: Int, data: ByteArray, length: Int, name: String): Int
    private external fun nativeFileControlRaw(handle: Long, friendNumber: Int, fileNumber: Int, control: Int): Boolean
    private external fun nativeAvCallRaw(handle: Long, friendNumber: Int, audioKbps: Int, videoKbps: Int): Int
    private external fun nativeAvAnswerRaw(handle: Long, friendNumber: Int, audioKbps: Int, videoKbps: Int): Int
    private external fun nativeAvCallControlRaw(handle: Long, friendNumber: Int, control: Int): Int
    private external fun nativeGroupNewRaw(handle: Long, privacy: Int, groupName: String, myName: String): Int
    private external fun nativeGroupJoinRaw(handle: Long, chatIdHex: String, myName: String, password: String?): Int
    private external fun nativeGroupLeaveRaw(handle: Long, groupNumber: Int): Boolean
    private external fun nativeGroupInviteFriendRaw(handle: Long, groupNumber: Int, friendNumber: Int): Boolean
    private external fun nativeGroupInviteAcceptRaw(handle: Long, friendNumber: Int, inviteData: ByteArray, length: Int, myName: String): Int
    private external fun nativeGroupSendMessageRaw(handle: Long, groupNumber: Int, text: String): Int
    private external fun nativeGroupChatIdRaw(handle: Long, groupNumber: Int): String?
    private external fun nativeGroupNameRaw(handle: Long, groupNumber: Int): String?
    private external fun nativeGroupSelfPublicKeyRaw(handle: Long, groupNumber: Int): String?
    private external fun nativeGroupSelfPeerIdRaw(handle: Long, groupNumber: Int): Int
    private external fun nativeGroupPeersRaw(handle: Long, groupNumber: Int): IntArray?
    private external fun nativeGroupPeerNameRaw(handle: Long, groupNumber: Int, peerId: Int): String?
    private external fun nativeGroupPeerPublicKeyRaw(handle: Long, groupNumber: Int, peerId: Int): String?
    private external fun nativeGroupPeerRoleRaw(handle: Long, groupNumber: Int, peerId: Int): Int
    private external fun nativeGroupPeerConnectionRaw(handle: Long, groupNumber: Int, peerId: Int): Int
    private external fun nativeGroupSetTopicRaw(handle: Long, groupNumber: Int, topic: String): Boolean
    private external fun nativeGroupSetRoleRaw(handle: Long, groupNumber: Int, peerId: Int, role: Int): Boolean
    private external fun nativeGroupKickPeerRaw(handle: Long, groupNumber: Int, peerId: Int): Boolean
    private external fun nativeAvAudioSendFrameRaw(handle: Long, friendNumber: Int, pcm: ByteArray, length: Int, sampleCount: Int, channels: Int, sampleRate: Int): Int
    private external fun nativeAvVideoSendFrameRaw(handle: Long, friendNumber: Int, width: Int, height: Int, y: ByteArray, u: ByteArray, v: ByteArray): Int
    private external fun nativeGroupSendCustomPacketRaw(handle: Long, groupNumber: Int, data: ByteArray, length: Int): Int
    fun nativeOpen(dataDir: String?, savedata: ByteArray?, savedataLen: Int, udp: Int, localDiscovery: Int, proxyHost: String?, proxyPort: Int, proxyType: Int): Long = locked { nativeOpenRaw(dataDir, savedata, savedataLen, udp, localDiscovery, proxyHost, proxyPort, proxyType) }
    fun nativeFree(handle: Long) = locked { nativeFreeRaw(handle) }
    fun nativeIterate(handle: Long) = locked { nativeIterateRaw(handle) }
    fun nativeInterval(handle: Long): Int = locked { nativeIntervalRaw(handle) }
    fun nativePollEvent(handle: Long, out: LongArray, hexOut: ByteArray): ByteArray? = locked { nativePollEventRaw(handle, out, hexOut) }
    fun nativeSavedata(handle: Long): ByteArray? = locked { nativeSavedataRaw(handle) }
    fun nativeSelfAddress(handle: Long): String? = locked { nativeSelfAddressRaw(handle) }
    fun nativeSetNospam(handle: Long, nospam: Int) = locked { nativeSetNospamRaw(handle, nospam) }
    fun nativeSetSelfName(handle: Long, name: String): Boolean = locked { nativeSetSelfNameRaw(handle, name) }
    fun nativeSetSelfStatus(handle: Long, message: String): Boolean = locked { nativeSetSelfStatusRaw(handle, message) }
    fun nativeSelfName(handle: Long): String? = locked { nativeSelfNameRaw(handle) }
    fun nativeSelfStatus(handle: Long): String? = locked { nativeSelfStatusRaw(handle) }
    fun nativeBootstrap(handle: Long, host: String, port: Int, keyHex: String): Boolean = locked { nativeBootstrapRaw(handle, host, port, keyHex) }
    fun nativeAddTcpRelay(handle: Long, host: String, port: Int, keyHex: String): Boolean = locked { nativeAddTcpRelayRaw(handle, host, port, keyHex) }
    fun nativeAddFriend(handle: Long, addressHex: String, message: String): Int = locked { nativeAddFriendRaw(handle, addressHex, message) }
    fun nativeAddFriendNoRequest(handle: Long, pubkeyHex: String): Int = locked { nativeAddFriendNoRequestRaw(handle, pubkeyHex) }
    fun nativeFriendList(handle: Long): IntArray? = locked { nativeFriendListRaw(handle) }
    fun nativeFriendPublicKey(handle: Long, friendNumber: Int): String? = locked { nativeFriendPublicKeyRaw(handle, friendNumber) }
    fun nativeFriendName(handle: Long, friendNumber: Int): String? = locked { nativeFriendNameRaw(handle, friendNumber) }
    fun nativeFriendStatus(handle: Long, friendNumber: Int): String? = locked { nativeFriendStatusRaw(handle, friendNumber) }
    fun nativeFriendConnection(handle: Long, friendNumber: Int): Int = locked { nativeFriendConnectionRaw(handle, friendNumber) }
    fun nativeDeleteFriend(handle: Long, friendNumber: Int): Boolean = locked { nativeDeleteFriendRaw(handle, friendNumber) }
    fun nativeSendMessage(handle: Long, friendNumber: Int, text: String): Int = locked { nativeSendMessageRaw(handle, friendNumber, text) }
    fun nativeSendFile(handle: Long, friendNumber: Int, kind: Int, sizeBytes: Long, name: String): Int = locked { nativeSendFileRaw(handle, friendNumber, kind, sizeBytes, name) }
    fun nativeSendFileData(handle: Long, friendNumber: Int, kind: Int, data: ByteArray, length: Int, name: String): Int = locked { nativeSendFileDataRaw(handle, friendNumber, kind, data, length, name) }
    fun nativeFileControl(handle: Long, friendNumber: Int, fileNumber: Int, control: Int): Boolean = locked { nativeFileControlRaw(handle, friendNumber, fileNumber, control) }
    fun nativeAvCall(handle: Long, friendNumber: Int, audioKbps: Int, videoKbps: Int): Int = locked { nativeAvCallRaw(handle, friendNumber, audioKbps, videoKbps) }
    fun nativeAvAnswer(handle: Long, friendNumber: Int, audioKbps: Int, videoKbps: Int): Int = locked { nativeAvAnswerRaw(handle, friendNumber, audioKbps, videoKbps) }
    fun nativeAvCallControl(handle: Long, friendNumber: Int, control: Int): Int = locked { nativeAvCallControlRaw(handle, friendNumber, control) }
    fun nativeGroupNew(handle: Long, privacy: Int, groupName: String, myName: String): Int = locked { nativeGroupNewRaw(handle, privacy, groupName, myName) }
    fun nativeGroupJoin(handle: Long, chatIdHex: String, myName: String, password: String?): Int = locked { nativeGroupJoinRaw(handle, chatIdHex, myName, password) }
    fun nativeGroupLeave(handle: Long, groupNumber: Int): Boolean = locked { nativeGroupLeaveRaw(handle, groupNumber) }
    fun nativeGroupInviteFriend(handle: Long, groupNumber: Int, friendNumber: Int): Boolean = locked { nativeGroupInviteFriendRaw(handle, groupNumber, friendNumber) }
    fun nativeGroupInviteAccept(handle: Long, friendNumber: Int, inviteData: ByteArray, length: Int, myName: String): Int = locked { nativeGroupInviteAcceptRaw(handle, friendNumber, inviteData, length, myName) }
    fun nativeGroupSendMessage(handle: Long, groupNumber: Int, text: String): Int = locked { nativeGroupSendMessageRaw(handle, groupNumber, text) }
    fun nativeGroupChatId(handle: Long, groupNumber: Int): String? = locked { nativeGroupChatIdRaw(handle, groupNumber) }
    fun nativeGroupName(handle: Long, groupNumber: Int): String? = locked { nativeGroupNameRaw(handle, groupNumber) }
    fun nativeGroupSelfPublicKey(handle: Long, groupNumber: Int): String? = locked { nativeGroupSelfPublicKeyRaw(handle, groupNumber) }
    fun nativeGroupSelfPeerId(handle: Long, groupNumber: Int): Int = locked { nativeGroupSelfPeerIdRaw(handle, groupNumber) }
    fun nativeGroupPeers(handle: Long, groupNumber: Int): IntArray? = locked { nativeGroupPeersRaw(handle, groupNumber) }
    fun nativeGroupPeerName(handle: Long, groupNumber: Int, peerId: Int): String? = locked { nativeGroupPeerNameRaw(handle, groupNumber, peerId) }
    fun nativeGroupPeerPublicKey(handle: Long, groupNumber: Int, peerId: Int): String? = locked { nativeGroupPeerPublicKeyRaw(handle, groupNumber, peerId) }
    fun nativeGroupPeerRole(handle: Long, groupNumber: Int, peerId: Int): Int = locked { nativeGroupPeerRoleRaw(handle, groupNumber, peerId) }
    fun nativeGroupPeerConnection(handle: Long, groupNumber: Int, peerId: Int): Int = locked { nativeGroupPeerConnectionRaw(handle, groupNumber, peerId) }
    fun nativeGroupSetTopic(handle: Long, groupNumber: Int, topic: String): Boolean = locked { nativeGroupSetTopicRaw(handle, groupNumber, topic) }
    fun nativeGroupSetRole(handle: Long, groupNumber: Int, peerId: Int, role: Int): Boolean = locked { nativeGroupSetRoleRaw(handle, groupNumber, peerId, role) }
    fun nativeGroupKickPeer(handle: Long, groupNumber: Int, peerId: Int): Boolean = locked { nativeGroupKickPeerRaw(handle, groupNumber, peerId) }
    fun nativeAvAudioSendFrame(handle: Long, friendNumber: Int, pcm: ByteArray, length: Int, sampleCount: Int, channels: Int, sampleRate: Int): Int = locked { nativeAvAudioSendFrameRaw(handle, friendNumber, pcm, length, sampleCount, channels, sampleRate) }
    fun nativeAvVideoSendFrame(handle: Long, friendNumber: Int, width: Int, height: Int, y: ByteArray, u: ByteArray, v: ByteArray): Int = locked { nativeAvVideoSendFrameRaw(handle, friendNumber, width, height, y, u, v) }
    fun nativeGroupSendCustomPacket(handle: Long, groupNumber: Int, data: ByteArray, length: Int): Int = locked { nativeGroupSendCustomPacketRaw(handle, groupNumber, data, length) }


}

internal object JniToxEventTypes {
    const val FRIEND_REQUEST = 1
    const val FRIEND_MESSAGE = 2
    const val FRIEND_CONNECTION = 3
    const val FRIEND_NAME = 4
    const val FRIEND_STATUS = 5
    const val SELF_CONNECTION = 6
    const val READ_RECEIPT = 7
    const val FILE_RECV = 8
    const val FILE_RECV_CHUNK = 9
    const val FILE_RECV_CONTROL = 10
    const val CALL_INCOMING = 11
    const val CALL_STATE = 12
    const val FILE_SEND_PROGRESS = 13
    const val GROUP_MESSAGE = 14
    const val GROUP_INVITE = 15
    const val GROUP_PEER_JOIN = 16
    const val GROUP_PEER_EXIT = 17
    const val GROUP_SELF_JOIN = 18
    const val GROUP_PEER_NAME = 19
    const val AUDIO_FRAME = 20
    const val VIDEO_FRAME = 21
    const val GROUP_CUSTOM_PACKET = 22
}

internal fun androidNodexaDir(): File {
    val base = runCatching {
        val activityThread = Class.forName("android.app.ActivityThread")
        val app = activityThread.getMethod("currentApplication").invoke(null) as? android.content.Context
        app?.filesDir
    }.getOrNull()
    return base ?: File("/data/data/com.bvmdebu.nodexa/files")
}

/** JNI wrapper around the Android build of the native toxcore bridge. */
class JniToxEngine private constructor(private val handle: Long) {

    data class Event(
        val type: Int,
        val a: Int,
        val b: Int,
        val c: Int,
        val length: Int,
        val u64: Long,
        val hex: String,
        val data: ByteArray?,
    )

    val available: Boolean get() = handle != 0L && JniToxBridge.available

    fun iterate() = JniToxBridge.nativeIterate(handle)

    fun iterationInterval(): Int = JniToxBridge.nativeInterval(handle).coerceIn(10, 500)

    fun pollEvent(): Event? {
        val out = LongArray(6)
        val hexOut = ByteArray(132)
        val payload = JniToxBridge.nativePollEvent(handle, out, hexOut)
        if (out[0] < 0L) return null
        val end = hexOut.indexOf(0.toByte()).let { if (it < 0) hexOut.size else it }
        return Event(
            type = out[0].toInt(),
            a = out[1].toInt(),
            b = out[2].toInt(),
            c = out[3].toInt(),
            length = out[4].toInt(),
            u64 = out[5],
            hex = String(hexOut, 0, end, Charsets.US_ASCII),
            data = payload?.takeIf { it.isNotEmpty() },
        )
    }

    fun savedata(): ByteArray? = JniToxBridge.nativeSavedata(handle)

    fun selfAddress(): String? = JniToxBridge.nativeSelfAddress(handle)

    fun setNospam(nospamHex: String) {
        JniToxBridge.nativeSetNospam(handle, nospamHex.toLong(16).toInt())
    }

    fun setSelfName(name: String): Boolean = JniToxBridge.nativeSetSelfName(handle, name)

    fun setSelfStatusMessage(message: String): Boolean = JniToxBridge.nativeSetSelfStatus(handle, message)

    fun selfName(): String = JniToxBridge.nativeSelfName(handle).orEmpty()

    fun selfStatusMessage(): String = JniToxBridge.nativeSelfStatus(handle).orEmpty()

    fun bootstrap(host: String, port: Int, publicKeyHex: String): Boolean =
        JniToxBridge.nativeBootstrap(handle, host, port, publicKeyHex)

    fun addTcpRelay(host: String, port: Int, publicKeyHex: String): Boolean =
        JniToxBridge.nativeAddTcpRelay(handle, host, port, publicKeyHex)

    fun addFriend(addressHex: String, message: String): Int = JniToxBridge.nativeAddFriend(handle, addressHex, message)

    fun addFriendNoRequest(publicKeyHex: String): Int = JniToxBridge.nativeAddFriendNoRequest(handle, publicKeyHex)

    fun friendList(): List<Int> = JniToxBridge.nativeFriendList(handle)?.toList().orEmpty()

    fun friendPublicKey(friendNumber: Int): String? = JniToxBridge.nativeFriendPublicKey(handle, friendNumber)

    fun friendName(friendNumber: Int): String = JniToxBridge.nativeFriendName(handle, friendNumber).orEmpty()

    fun friendStatusMessage(friendNumber: Int): String =
        JniToxBridge.nativeFriendStatus(handle, friendNumber).orEmpty()

    fun friendConnectionStatus(friendNumber: Int): Int = JniToxBridge.nativeFriendConnection(handle, friendNumber)

    fun deleteFriend(friendNumber: Int): Boolean = JniToxBridge.nativeDeleteFriend(handle, friendNumber)

    fun sendMessage(friendNumber: Int, text: String): Int = JniToxBridge.nativeSendMessage(handle, friendNumber, text)

    fun sendFile(friendNumber: Int, kind: Int, sizeBytes: Long, fileName: String): Int =
        JniToxBridge.nativeSendFile(handle, friendNumber, kind, sizeBytes, fileName)

    fun sendFileData(friendNumber: Int, kind: Int, data: ByteArray, fileName: String): Int =
        JniToxBridge.nativeSendFileData(handle, friendNumber, kind, data, data.size, fileName)

    fun fileControl(friendNumber: Int, fileNumber: Int, control: Int): Boolean =
        JniToxBridge.nativeFileControl(handle, friendNumber, fileNumber, control)

    fun avCall(friendNumber: Int, audioKbps: Int, videoKbps: Int): Int =
        JniToxBridge.nativeAvCall(handle, friendNumber, audioKbps, videoKbps)

    fun avAnswer(friendNumber: Int, audioKbps: Int, videoKbps: Int): Int =
        JniToxBridge.nativeAvAnswer(handle, friendNumber, audioKbps, videoKbps)

    fun avCallControl(friendNumber: Int, control: Int): Int =
        JniToxBridge.nativeAvCallControl(handle, friendNumber, control)

    fun groupNew(privacy: Int, groupName: String, myName: String): Int = JniToxBridge.nativeGroupNew(handle, privacy, groupName, myName)
    fun groupJoin(chatIdHex: String, myName: String, password: String? = null): Int = JniToxBridge.nativeGroupJoin(handle, chatIdHex, myName, password)
    fun groupLeave(groupNumber: Int): Boolean = JniToxBridge.nativeGroupLeave(handle, groupNumber)
    fun groupInviteFriend(groupNumber: Int, friendNumber: Int): Boolean = JniToxBridge.nativeGroupInviteFriend(handle, groupNumber, friendNumber)
    fun groupInviteAccept(friendNumber: Int, inviteData: ByteArray, myName: String): Int = JniToxBridge.nativeGroupInviteAccept(handle, friendNumber, inviteData, inviteData.size, myName)
    fun groupSendMessage(groupNumber: Int, text: String): Int = JniToxBridge.nativeGroupSendMessage(handle, groupNumber, text)
    fun groupChatId(groupNumber: Int): String? = JniToxBridge.nativeGroupChatId(handle, groupNumber)?.takeIf { it.length == 64 }
    fun groupName(groupNumber: Int): String = JniToxBridge.nativeGroupName(handle, groupNumber).orEmpty()
    fun groupSelfPublicKey(groupNumber: Int): String? = JniToxBridge.nativeGroupSelfPublicKey(handle, groupNumber)?.takeIf { it.length == 64 }
    fun groupSelfPeerId(groupNumber: Int): Int = JniToxBridge.nativeGroupSelfPeerId(handle, groupNumber)
    fun groupPeers(groupNumber: Int): List<Int> = JniToxBridge.nativeGroupPeers(handle, groupNumber)?.toList().orEmpty()
    fun groupPeerName(groupNumber: Int, peerId: Int): String = JniToxBridge.nativeGroupPeerName(handle, groupNumber, peerId).orEmpty()
    fun groupPeerPublicKey(groupNumber: Int, peerId: Int): String? = JniToxBridge.nativeGroupPeerPublicKey(handle, groupNumber, peerId)?.takeIf { it.length == 64 }
    fun groupPeerRole(groupNumber: Int, peerId: Int): Int = JniToxBridge.nativeGroupPeerRole(handle, groupNumber, peerId)
    fun groupPeerConnection(groupNumber: Int, peerId: Int): Int = JniToxBridge.nativeGroupPeerConnection(handle, groupNumber, peerId)
    fun groupSetTopic(groupNumber: Int, topic: String): Boolean = JniToxBridge.nativeGroupSetTopic(handle, groupNumber, topic)
    fun groupSetRole(groupNumber: Int, peerId: Int, role: Int): Boolean = JniToxBridge.nativeGroupSetRole(handle, groupNumber, peerId, role)
    fun groupKickPeer(groupNumber: Int, peerId: Int): Boolean = JniToxBridge.nativeGroupKickPeer(handle, groupNumber, peerId)

    fun avSendAudioFrame(friendNumber: Int, pcm: ByteArray, sampleCount: Int, channels: Int, sampleRate: Int): Boolean =
        JniToxBridge.nativeAvAudioSendFrame(handle, friendNumber, pcm, pcm.size, sampleCount, channels, sampleRate) == 0

    fun avSendVideoFrame(friendNumber: Int, width: Int, height: Int, y: ByteArray, u: ByteArray, v: ByteArray): Boolean =
        JniToxBridge.nativeAvVideoSendFrame(handle, friendNumber, width, height, y, u, v) == 0

    fun groupSendCustomPacket(groupNumber: Int, data: ByteArray): Boolean =
        JniToxBridge.nativeGroupSendCustomPacket(handle, groupNumber, data, data.size) == 0

    fun close() {
        JniToxBridge.nativeFree(handle)
    }

    companion object {
        fun open(
            dataDir: String?,
            savedata: ByteArray?,
            udp: Boolean,
            localDiscovery: Boolean,
            proxyHost: String?,
            proxyPort: Int,
            proxyType: Int,
        ): JniToxEngine? {
            if (!JniToxBridge.available) return null
            val handle = JniToxBridge.nativeOpen(
                dataDir,
                savedata,
                savedata?.size ?: 0,
                if (udp) 1 else 0,
                if (localDiscovery) 1 else 0,
                proxyHost,
                proxyPort,
                proxyType,
            )
            return if (handle == 0L) null else JniToxEngine(handle)
        }
    }
}
