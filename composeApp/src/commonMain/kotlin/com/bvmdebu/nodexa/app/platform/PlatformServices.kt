package com.bvmdebu.nodexa.app.platform

import com.bvmdebu.nodexa.core.model.mediaStorageFileName
import com.bvmdebu.nodexa.core.tox.ToxClient

/** Global handle so Android receivers (inline reply) can reach the running client. */
object NodexaRuntime {
    var client: ToxClient? = null
}

/** Optional prefill for the Add friend screen coming from a share target or `tox:` deep link. */
object AddFriendPrefill {
    var text: String? = null
}

/** Pending external intake (share target / tox: deep link) consumed by the app. */
object ExternalIntake {
    var pendingText: String? = null
    /** Chat to open from a notification tap (`nodexa_open_chat` intent extra). */
    var pendingChatId: String? = null
}

/** Runs the platform biometric prompt; falls back to success on platforms without one. */
expect fun authenticateBiometric(onResult: (Boolean) -> Unit)

/** Protects the biometric-device token with an auth-bound Keystore key (identity elsewhere). */
expect fun protectBiometricToken(token: ByteArray): ByteArray?

/** Unprotects the biometric-device token after BiometricPrompt succeeds. */
expect fun unprotectBiometricToken(protected: ByteArray): ByteArray?

/** Posts a message notification; [showContent] respects the user's preview setting. */
expect fun postMessageNotification(contactId: String, sender: String, text: String, showContent: Boolean)

/** Clears notifications for a chat once it is opened. */
expect fun cancelChatNotification(contactId: String)

/** Starts/stops the keep-alive foreground service where the platform supports one. */
expect fun setBackgroundService(enabled: Boolean)

/** Requests the runtime notification permission where required. */
expect fun requestNotificationPermission()

/** A file chosen from the platform picker, read into memory for local storage. */
data class PickedMedia(val name: String, val mimeType: String, val bytes: ByteArray)

/** Opens the platform picker for image/video/audio/file and returns the name, MIME type and bytes. */
expect fun pickMedia(kind: String, onPicked: (PickedMedia?) -> Unit)

/** Opens the platform camera (where available) and returns the captured JPEG bytes. */
expect fun captureCameraPhoto(onPicked: (PickedMedia?) -> Unit)

/** Saves picked bytes into the app's private media directory keyed by [key] (attachment/avatar name). */
expect fun saveLocalMedia(key: String, bytes: ByteArray): Boolean

/** Reads locally stored media bytes for [key], or null when unavailable. */
expect fun readLocalMedia(key: String): ByteArray?

/** Decodes encoded image bytes into a Compose bitmap for inline rendering. */
expect fun decodeImageBitmap(bytes: ByteArray): androidx.compose.ui.graphics.ImageBitmap?

/** Re-encodes an image without EXIF/metadata while preserving its pixels as closely as possible. */
expect fun stripImageMetadata(bytes: ByteArray, mimeType: String): ByteArray

/** Starts capturing mono 16 kHz PCM from the platform microphone. */
expect fun startVoiceRecording(): Boolean

/** Stops capture and returns a WAV recording named for local storage, or null when silent/unavailable. */
expect fun stopVoiceRecording(durationMs: Long): PickedMedia?

/** Aborts capture and discards buffered audio. */
expect fun cancelVoiceRecording()

/** Starts streaming mono 16 kHz PCM microphone frames for an active call. */
expect fun startCallAudio(onFrame: (pcm: ByteArray, sampleCount: Int, sampleRate: Int) -> Unit): Boolean

/** Stops call microphone capture/playback. */
expect fun stopCallAudio()

/** Plays a decoded incoming call audio frame. */
expect fun playCallAudioFrame(pcm: ByteArray, sampleCount: Int, channels: Int, sampleRate: Int)

/** Converts planar I420 YUV data into an ARGB pixel array. */
fun yuv420ToArgb(width: Int, height: Int, y: ByteArray, u: ByteArray, v: ByteArray): IntArray {
    val argb = IntArray(width * height)
    val uvWidth = width / 2
    val uvHeight = height / 2
    for (row in 0 until height) {
        val uvRow = (row / 2).coerceAtMost(uvHeight - 1)
        for (col in 0 until width) {
            val yv = (y.getOrElse(row * width + col) { 16.toByte() }.toInt() and 0xFF)
            val uvIndex = uvRow * uvWidth + (col / 2).coerceAtMost(uvWidth - 1)
            val uv = (u.getOrElse(uvIndex) { 128.toByte() }.toInt() and 0xFF) - 128
            val vv = (v.getOrElse(uvIndex) { 128.toByte() }.toInt() and 0xFF) - 128
            val c = (yv - 16).coerceAtLeast(0)
            val r = ((298 * c + 409 * vv + 128) shr 8).coerceIn(0, 255)
            val g = ((298 * c - 100 * uv - 208 * vv + 128) shr 8).coerceIn(0, 255)
            val b = ((298 * c + 516 * uv + 128) shr 8).coerceIn(0, 255)
            argb[row * width + col] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
    }
    return argb
}

/** Decodes an I420 call video frame into a Compose bitmap. */
expect fun yuvToImageBitmap(width: Int, height: Int, y: ByteArray, u: ByteArray, v: ByteArray): androidx.compose.ui.graphics.ImageBitmap?

/** Starts camera capture streaming I420 frames for video calls. */
expect fun startCallVideoCapture(onFrame: (width: Int, height: Int, y: ByteArray, u: ByteArray, v: ByteArray) -> Unit): Boolean

expect fun stopCallVideoCapture()

/** Plays a locally stored audio file (voice message or tone) by attachment key. */
expect fun playLocalAudio(key: String): Boolean

/** Stops any active local audio playback. */
expect fun stopLocalAudio()

/** Wraps raw little-endian 16-bit mono PCM in a RIFF/WAVE header. */
fun wavFromPcm(pcm: ByteArray, sampleRate: Int = 16_000): ByteArray {
    val out = ByteArray(44 + pcm.size)
    fun putAscii(offset: Int, text: String) {
        for (i in text.indices) out[offset + i] = text[i].code.toByte()
    }
    fun putInt(offset: Int, value: Int) {
        out[offset] = (value and 0xFF).toByte()
        out[offset + 1] = ((value ushr 8) and 0xFF).toByte()
        out[offset + 2] = ((value ushr 16) and 0xFF).toByte()
        out[offset + 3] = ((value ushr 24) and 0xFF).toByte()
    }
    fun putShort(offset: Int, value: Int) {
        out[offset] = (value and 0xFF).toByte()
        out[offset + 1] = ((value ushr 8) and 0xFF).toByte()
    }
    putAscii(0, "RIFF")
    putInt(4, 36 + pcm.size)
    putAscii(8, "WAVE")
    putAscii(12, "fmt ")
    putInt(16, 16)
    putShort(20, 1)
    putShort(22, 1)
    putInt(24, sampleRate)
    putInt(28, sampleRate * 2)
    putShort(32, 2)
    putShort(34, 16)
    putAscii(36, "data")
    putInt(40, pcm.size)
    pcm.copyInto(out, 44)
    return out
}

/** Returns the last crash report captured on this device, if any. */
expect fun readCrashReport(): String?

/** Removes the stored crash report after the user copies or dismisses it. */
expect fun clearCrashReport()

/** Stable, filesystem-safe filename derived from a media key (shared by platform actuals). */
fun localMediaFileName(key: String): String = mediaStorageFileName(key)

/** Sends a text reply from an inline notification action (no-op where unsupported). */
expect fun sendNotificationReply(contactId: String, text: String)

/** Opens a save dialog for a text file (e.g. a `.ndxbkp` backup) and reports success. */
expect fun saveTextFile(suggestedName: String, content: String, onResult: (Boolean) -> Unit)

/** Opens a file picker and returns the text content of the chosen file (`null` on cancel/failure). */
expect fun pickTextFile(onPicked: (String?) -> Unit)

/** Requests camera + microphone permissions where required (Android). */
expect fun requestMediaPermissions()

/** Plays (or loops) a built-in synthesized tone; loops are used for incoming calls. */
expect fun playTone(name: String, ringtone: Boolean, loop: Boolean = false)
expect fun stopTone()
