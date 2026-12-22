package com.bvmdebu.nodexa.core.tox

import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.Structure
import java.io.File

/** JNA surface over native/bridge/nodexa_tox_bridge.c (c-toxcore + ToxAV). */
interface ToxNativeLibrary : Library {
    fun ntox_new(
        dataDir: String?,
        savedata: ByteArray?,
        savedataLen: Int,
        udp: Int,
        localDiscovery: Int,
        proxyHost: String?,
        proxyPort: Int,
        proxyType: Int,
    ): Pointer?

    fun ntox_kill(inst: Pointer)
    fun ntox_iterate(inst: Pointer)
    fun ntox_iteration_interval(inst: Pointer): Int
    fun ntox_poll_event(inst: Pointer, out: NodexaNativeEvent): Int
    fun ntox_free_bytes(ptr: Pointer?)
    fun ntox_get_savedata(inst: Pointer, out: ByteArray?, capacity: Int): Int
    fun ntox_self_address(inst: Pointer, out: ByteArray)
    fun ntox_self_set_nospam(inst: Pointer, nospam: Int)
    fun ntox_self_get_nospam(inst: Pointer): Int
    fun ntox_self_set_name(inst: Pointer, name: String): Int
    fun ntox_self_set_status_message(inst: Pointer, message: String): Int
    fun ntox_self_get_name(inst: Pointer, out: ByteArray, cap: Int): Int
    fun ntox_self_get_status_message(inst: Pointer, out: ByteArray, cap: Int): Int
    fun ntox_self_connection_status(inst: Pointer): Int
    fun ntox_bootstrap(inst: Pointer, host: String, port: Int, keyHex: String): Int
    fun ntox_add_tcp_relay(inst: Pointer, host: String, port: Int, keyHex: String): Int
    fun ntox_add_friend(inst: Pointer, addressHex: String, message: String): Int
    fun ntox_add_friend_norequest(inst: Pointer, pubkeyHex: String): Int
    fun ntox_friend_list(inst: Pointer, out: IntArray, cap: Int): Int
    fun ntox_friend_public_key(inst: Pointer, friendNumber: Int, out: ByteArray): Int
    fun ntox_friend_get_name(inst: Pointer, friendNumber: Int, out: ByteArray, cap: Int): Int
    fun ntox_friend_get_status_message(inst: Pointer, friendNumber: Int, out: ByteArray, cap: Int): Int
    fun ntox_friend_connection_status(inst: Pointer, friendNumber: Int): Int
    fun ntox_friend_delete(inst: Pointer, friendNumber: Int): Int
    fun ntox_friend_send_message(inst: Pointer, friendNumber: Int, text: String): Int
    fun ntox_file_send(inst: Pointer, friendNumber: Int, kind: Int, fileSize: Long, name: String): Int
    fun ntox_file_send_data(inst: Pointer, friendNumber: Int, kind: Int, data: ByteArray, length: Int, name: String): Int
    fun ntox_file_control(inst: Pointer, friendNumber: Int, fileNumber: Int, control: Int): Int
    fun ntox_av_call(inst: Pointer, friendNumber: Int, audioKbps: Int, videoKbps: Int): Int
    fun ntox_av_answer(inst: Pointer, friendNumber: Int, audioKbps: Int, videoKbps: Int): Int
    fun ntox_av_call_control(inst: Pointer, friendNumber: Int, control: Int): Int
    fun ntox_group_new(inst: Pointer, privacy: Int, groupName: String, myName: String): Int
    fun ntox_group_join(inst: Pointer, chatIdHex: String, myName: String, password: String?): Int
    fun ntox_group_leave(inst: Pointer, groupNumber: Int): Int
    fun ntox_group_invite_friend(inst: Pointer, groupNumber: Int, friendNumber: Int): Int
    fun ntox_group_invite_accept(inst: Pointer, friendNumber: Int, inviteData: ByteArray, length: Int, myName: String): Int
    fun ntox_group_send_message(inst: Pointer, groupNumber: Int, text: String): Int
    fun ntox_group_get_chat_id(inst: Pointer, groupNumber: Int, out: ByteArray): Int
    fun ntox_group_get_name(inst: Pointer, groupNumber: Int, out: ByteArray, cap: Int): Int
    fun ntox_group_self_public_key(inst: Pointer, groupNumber: Int, out: ByteArray): Int
    fun ntox_group_self_peer_id(inst: Pointer, groupNumber: Int): Int
    fun ntox_group_get_peers(inst: Pointer, groupNumber: Int, out: IntArray, cap: Int): Int
    fun ntox_group_peer_get_name(inst: Pointer, groupNumber: Int, peerId: Int, out: ByteArray, cap: Int): Int
    fun ntox_group_peer_get_public_key(inst: Pointer, groupNumber: Int, peerId: Int, out: ByteArray): Int
    fun ntox_group_peer_get_role(inst: Pointer, groupNumber: Int, peerId: Int): Int
    fun ntox_group_peer_get_connection(inst: Pointer, groupNumber: Int, peerId: Int): Int
    fun ntox_group_set_topic(inst: Pointer, groupNumber: Int, topic: String): Int
    fun ntox_group_set_role(inst: Pointer, groupNumber: Int, peerId: Int, role: Int): Int
    fun ntox_group_kick_peer(inst: Pointer, groupNumber: Int, peerId: Int): Int
    fun ntox_av_audio_send_frame(inst: Pointer, friendNumber: Int, pcm: ByteArray, length: Int, sampleCount: Int, channels: Int, sampleRate: Int): Int
    fun ntox_av_video_send_frame(inst: Pointer, friendNumber: Int, width: Int, height: Int, y: ByteArray, u: ByteArray, v: ByteArray): Int
    fun ntox_group_send_custom_packet(inst: Pointer, groupNumber: Int, data: ByteArray, length: Int): Int
}

@Structure.FieldOrder("u64", "type", "a", "b", "c", "length", "hex", "data")
class NodexaNativeEvent : Structure() {
    @JvmField var u64: Long = 0
    @JvmField var type: Int = 0
    @JvmField var a: Int = 0
    @JvmField var b: Int = 0
    @JvmField var c: Int = 0
    @JvmField var length: Int = 0
    @JvmField var hex: ByteArray = ByteArray(132)
    @JvmField var data: Pointer? = null
}

object NodexaEventTypes {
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

/** Loads the bundled native Tox bridge, extracting it out of the jar when needed. */
object ToxNativeLoader {
    val library: ToxNativeLibrary? by lazy { load() }

    private fun load(): ToxNativeLibrary? = try {
        val resource = "/native/linux-x86_64/libnodexa_tox.so"
        val stream = ToxNativeLoader::class.java.getResourceAsStream(resource)
        if (stream == null) {
            null
        } else {
            val bytes = stream.use { it.readBytes() }
            val dir = File(System.getProperty("java.io.tmpdir"), "nodexa-native").apply { mkdirs() }
            val target = File(dir, "libnodexa_tox.so")
            if (!target.exists() || target.length() != bytes.size.toLong() || !target.readBytes().contentEquals(bytes)) {
                target.writeBytes(bytes)
                target.setExecutable(true)
            }
            Native.load(target.absolutePath, ToxNativeLibrary::class.java)
        }
    } catch (_: Throwable) {
        null
    }
}

/** Thin Kotlin wrapper around a c-toxcore instance driven by a single iterate thread. */
class ToxCoreBridge private constructor(
    private val lib: ToxNativeLibrary,
    private val handle: Pointer,
) : AutoCloseable {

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

    val available: Boolean get() = handle != Pointer.NULL

    private val lock = java.util.concurrent.locks.ReentrantLock()

    private inline fun <T> locked(block: () -> T): T {
        lock.lock()
        try {
            return block()
        } finally {
            lock.unlock()
        }
    }

    fun iterate() = locked { lib.ntox_iterate(handle) }

    fun iterationInterval(): Int = locked { lib.ntox_iteration_interval(handle).coerceIn(10, 500) }

    fun pollEvent(): Event? = locked {
        val raw = NodexaNativeEvent()
        if (lib.ntox_poll_event(handle, raw) == 0) return null
        val payload = if (raw.data != null && raw.length > 0) {
            raw.data!!.getByteArray(0, raw.length)
        } else {
            null
        }
        lib.ntox_free_bytes(raw.data)
        val hexBytes = raw.hex
        val hexEnd = hexBytes.indexOf(0.toByte()).let { if (it < 0) hexBytes.size else it }
        return Event(
            type = raw.type,
            a = raw.a,
            b = raw.b,
            c = raw.c,
            length = raw.length,
            u64 = raw.u64,
            hex = String(hexBytes, 0, hexEnd, Charsets.US_ASCII),
            data = payload,
        )
    }

    fun savedata(): ByteArray? = locked {
        val size = lib.ntox_get_savedata(handle, null, 0)
        if (size <= 0) return null
        val buffer = ByteArray(size)
        val written = lib.ntox_get_savedata(handle, buffer, size)
        return if (written in 1..size) buffer.copyOf(written) else null
    }

    fun selfAddress(): String? = locked {
        val buf = ByteArray(80)
        lib.ntox_self_address(handle, buf)
        val text = readCString(buf)
        return text.takeIf { it.length == 76 }
    }

    fun setNospam(nospamHex: String) = locked {
        lib.ntox_self_set_nospam(handle, nospamHex.toLong(16).toInt())
    }

    fun setSelfName(name: String): Boolean = locked { lib.ntox_self_set_name(handle, name) == 0 }

    fun setSelfStatusMessage(message: String): Boolean = locked { lib.ntox_self_set_status_message(handle, message) == 0 }

    fun selfName(): String = readBuffer { buf, _ -> lib.ntox_self_get_name(handle, buf, buf.size) }

    fun selfStatusMessage(): String = readBuffer { buf, _ -> lib.ntox_self_get_status_message(handle, buf, buf.size) }

    fun selfConnectionStatus(): Int = locked { lib.ntox_self_connection_status(handle) }

    fun bootstrap(host: String, port: Int, publicKeyHex: String): Boolean =
        locked { lib.ntox_bootstrap(handle, host, port, publicKeyHex) == 0 }

    fun addTcpRelay(host: String, port: Int, publicKeyHex: String): Boolean =
        locked { lib.ntox_add_tcp_relay(handle, host, port, publicKeyHex) == 0 }

    fun addFriend(addressHex: String, message: String): Int = locked { lib.ntox_add_friend(handle, addressHex, message) }

    fun addFriendNoRequest(publicKeyHex: String): Int = locked { lib.ntox_add_friend_norequest(handle, publicKeyHex) }

    fun friendList(): List<Int> = locked {
        val out = IntArray(512)
        val count = lib.ntox_friend_list(handle, out, out.size)
        return out.take(count.coerceIn(0, out.size))
    }

    fun friendPublicKey(friendNumber: Int): String? = locked {
        val buf = ByteArray(80)
        return if (lib.ntox_friend_public_key(handle, friendNumber, buf) == 0) readCString(buf).takeIf { it.length == 64 } else null
    }

    fun friendName(friendNumber: Int): String = readBuffer { buf, _ -> lib.ntox_friend_get_name(handle, friendNumber, buf, buf.size) }

    fun friendStatusMessage(friendNumber: Int): String =
        readBuffer { buf, _ -> lib.ntox_friend_get_status_message(handle, friendNumber, buf, buf.size) }

    fun friendConnectionStatus(friendNumber: Int): Int = locked { lib.ntox_friend_connection_status(handle, friendNumber) }

    fun deleteFriend(friendNumber: Int): Boolean = locked { lib.ntox_friend_delete(handle, friendNumber) == 0 }

    fun sendMessage(friendNumber: Int, text: String): Int = locked { lib.ntox_friend_send_message(handle, friendNumber, text) }

    fun sendFile(friendNumber: Int, kind: Int, sizeBytes: Long, fileName: String): Int =
        locked { lib.ntox_file_send(handle, friendNumber, kind, sizeBytes, fileName) }

    fun sendFileData(friendNumber: Int, kind: Int, data: ByteArray, fileName: String): Int =
        locked { lib.ntox_file_send_data(handle, friendNumber, kind, data, data.size, fileName) }

    fun fileControl(friendNumber: Int, fileNumber: Int, control: Int): Boolean =
        locked { lib.ntox_file_control(handle, friendNumber, fileNumber, control) == 0 }

    fun avCall(friendNumber: Int, audioKbps: Int, videoKbps: Int): Int =
        locked { lib.ntox_av_call(handle, friendNumber, audioKbps, videoKbps) }

    fun avAnswer(friendNumber: Int, audioKbps: Int, videoKbps: Int): Int =
        locked { lib.ntox_av_answer(handle, friendNumber, audioKbps, videoKbps) }

    fun avCallControl(friendNumber: Int, control: Int): Int =
        locked { lib.ntox_av_call_control(handle, friendNumber, control) }

    fun groupNew(privacy: Int, groupName: String, myName: String): Int = locked { lib.ntox_group_new(handle, privacy, groupName, myName) }
    fun groupJoin(chatIdHex: String, myName: String, password: String? = null): Int = locked { lib.ntox_group_join(handle, chatIdHex, myName, password) }
    fun groupLeave(groupNumber: Int): Boolean = locked { lib.ntox_group_leave(handle, groupNumber) == 0 }
    fun groupInviteFriend(groupNumber: Int, friendNumber: Int): Boolean = locked { lib.ntox_group_invite_friend(handle, groupNumber, friendNumber) == 0 }
    fun groupInviteAccept(friendNumber: Int, inviteData: ByteArray, myName: String): Int = locked { lib.ntox_group_invite_accept(handle, friendNumber, inviteData, inviteData.size, myName) }
    fun groupSendMessage(groupNumber: Int, text: String): Int = locked { lib.ntox_group_send_message(handle, groupNumber, text) }
    fun groupChatId(groupNumber: Int): String? = locked {
        val buf = ByteArray(80); if (lib.ntox_group_get_chat_id(handle, groupNumber, buf) != 0) return@locked null
        readCString(buf).takeIf { it.length == 64 }
    }
    fun groupName(groupNumber: Int): String = readBuffer { buf, _ -> lib.ntox_group_get_name(handle, groupNumber, buf, buf.size) }
    fun groupSelfPublicKey(groupNumber: Int): String? = locked {
        val buf = ByteArray(80); if (lib.ntox_group_self_public_key(handle, groupNumber, buf) != 0) return@locked null
        readCString(buf).takeIf { it.length == 64 }
    }
    fun groupSelfPeerId(groupNumber: Int): Int = locked { lib.ntox_group_self_peer_id(handle, groupNumber) }
    fun groupPeers(groupNumber: Int): List<Int> = locked {
        val out = IntArray(1024); val n = lib.ntox_group_get_peers(handle, groupNumber, out, out.size); out.take(n.coerceIn(0, out.size))
    }
    fun groupPeerName(groupNumber: Int, peerId: Int): String = readBuffer { buf, _ -> lib.ntox_group_peer_get_name(handle, groupNumber, peerId, buf, buf.size) }
    fun groupPeerPublicKey(groupNumber: Int, peerId: Int): String? = locked {
        val buf = ByteArray(80); if (lib.ntox_group_peer_get_public_key(handle, groupNumber, peerId, buf) != 0) return@locked null
        readCString(buf).takeIf { it.length == 64 }
    }
    fun groupPeerRole(groupNumber: Int, peerId: Int): Int = locked { lib.ntox_group_peer_get_role(handle, groupNumber, peerId) }
    fun groupPeerConnection(groupNumber: Int, peerId: Int): Int = locked { lib.ntox_group_peer_get_connection(handle, groupNumber, peerId) }
    fun groupSetTopic(groupNumber: Int, topic: String): Boolean = locked { lib.ntox_group_set_topic(handle, groupNumber, topic) == 0 }
    fun groupSetRole(groupNumber: Int, peerId: Int, role: Int): Boolean = locked { lib.ntox_group_set_role(handle, groupNumber, peerId, role) == 0 }
    fun groupKickPeer(groupNumber: Int, peerId: Int): Boolean = locked { lib.ntox_group_kick_peer(handle, groupNumber, peerId) == 0 }

    fun avSendAudioFrame(friendNumber: Int, pcm: ByteArray, sampleCount: Int, channels: Int, sampleRate: Int): Boolean =
        locked { lib.ntox_av_audio_send_frame(handle, friendNumber, pcm, pcm.size, sampleCount, channels, sampleRate) == 0 }

    fun avSendVideoFrame(friendNumber: Int, width: Int, height: Int, y: ByteArray, u: ByteArray, v: ByteArray): Boolean =
        locked { lib.ntox_av_video_send_frame(handle, friendNumber, width, height, y, u, v) == 0 }

    fun groupSendCustomPacket(groupNumber: Int, data: ByteArray): Boolean =
        locked { lib.ntox_group_send_custom_packet(handle, groupNumber, data, data.size) == 0 }

    override fun close() {
        locked { lib.ntox_kill(handle) }
    }

    private inline fun readBuffer(call: (ByteArray, Int) -> Int): String {
        val buf = ByteArray(1024)
        val len = locked { call(buf, buf.size) }
        val capped = len.coerceIn(0, buf.size)
        return String(buf, 0, capped, Charsets.UTF_8).substringBefore('\u0000')
    }

    private fun readCString(buf: ByteArray): String {
        val end = buf.indexOf(0.toByte()).let { if (it < 0) buf.size else it }
        return String(buf, 0, end, Charsets.US_ASCII)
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
        ): ToxCoreBridge? {
            val lib = ToxNativeLoader.library ?: return null
            val handle = lib.ntox_new(
                dataDir,
                savedata,
                savedata?.size ?: 0,
                if (udp) 1 else 0,
                if (localDiscovery) 1 else 0,
                proxyHost,
                proxyPort,
                proxyType,
            ) ?: return null
            if (handle == Pointer.NULL) return null
            return ToxCoreBridge(lib, handle)
        }
    }
}
