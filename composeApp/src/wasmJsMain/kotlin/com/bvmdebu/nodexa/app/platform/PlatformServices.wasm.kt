package com.bvmdebu.nodexa.app.platform

actual fun authenticateBiometric(onResult: (Boolean) -> Unit) {
    onResult(true)
}

actual fun protectBiometricToken(token: ByteArray): ByteArray? = token

actual fun unprotectBiometricToken(protected: ByteArray): ByteArray? = protected

actual fun postMessageNotification(contactId: String, sender: String, text: String, showContent: Boolean) {
}

actual fun cancelChatNotification(contactId: String) {
}

actual fun setBackgroundService(enabled: Boolean) {
}

actual fun requestNotificationPermission() {
}

private val browserMedia = mutableMapOf<String, ByteArray>()

actual fun captureCameraPhoto(onPicked: (PickedMedia?) -> Unit) {
    onPicked(null)
}

actual fun pickMedia(kind: String, onPicked: (PickedMedia?) -> Unit) {
    onPicked(null)
}


actual fun saveLocalMedia(key: String, bytes: ByteArray): Boolean {
    browserMedia[localMediaFileName(key)] = bytes
    return true
}

actual fun readLocalMedia(key: String): ByteArray? = browserMedia[localMediaFileName(key)]

actual fun decodeImageBitmap(bytes: ByteArray): androidx.compose.ui.graphics.ImageBitmap? = null

actual fun stripImageMetadata(bytes: ByteArray, mimeType: String): ByteArray = bytes

actual fun startVoiceRecording(): Boolean = false

actual fun stopVoiceRecording(durationMs: Long): PickedMedia? = null

actual fun cancelVoiceRecording() {}

actual fun startCallAudio(onFrame: (ByteArray, Int, Int) -> Unit): Boolean = false

actual fun stopCallAudio() {}

actual fun playCallAudioFrame(pcm: ByteArray, sampleCount: Int, channels: Int, sampleRate: Int) {}

actual fun yuvToImageBitmap(width: Int, height: Int, y: ByteArray, u: ByteArray, v: ByteArray): androidx.compose.ui.graphics.ImageBitmap? = null

actual fun startCallVideoCapture(onFrame: (Int, Int, ByteArray, ByteArray, ByteArray) -> Unit): Boolean = false

actual fun stopCallVideoCapture() {}

actual fun playLocalAudio(key: String): Boolean = false

actual fun stopLocalAudio() {}

actual fun readCrashReport(): String? = null

actual fun clearCrashReport() {}

actual fun sendNotificationReply(contactId: String, text: String) {
}

actual fun saveTextFile(suggestedName: String, content: String, onResult: (Boolean) -> Unit) {
    // Browser download support arrives with the real platform layer; copy the archive text instead.
    onResult(false)
}

actual fun pickTextFile(onPicked: (String?) -> Unit) {
    onPicked(null)
}

actual fun requestMediaPermissions() {
}

actual fun playTone(name: String, ringtone: Boolean, loop: Boolean) {
    // Browser audio arrives with the real platform layer.
}

actual fun stopTone() {
}
