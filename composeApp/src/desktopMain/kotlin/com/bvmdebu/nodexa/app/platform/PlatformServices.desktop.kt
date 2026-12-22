package com.bvmdebu.nodexa.app.platform

import androidx.compose.ui.graphics.toComposeImageBitmap

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private val uiScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

private fun background(task: () -> Unit) {
    Thread(task, "nodexa-dialog").apply { isDaemon = true }.start()
}

actual fun authenticateBiometric(onResult: (Boolean) -> Unit) {
    onResult(true)
}

actual fun protectBiometricToken(token: ByteArray): ByteArray? = token

actual fun unprotectBiometricToken(protected: ByteArray): ByteArray? = protected

actual fun postMessageNotification(contactId: String, sender: String, text: String, showContent: Boolean) {
    // Desktop notifications arrive with the real platform layer.
}

actual fun cancelChatNotification(contactId: String) {
}

actual fun setBackgroundService(enabled: Boolean) {
}

actual fun requestNotificationPermission() {
}

private const val MAX_PICKED_MEDIA_BYTES = 24 * 1024 * 1024

private fun mediaMime(name: String, fallback: String = "application/octet-stream"): String {
    val ext = name.substringAfterLast('.', "").lowercase()
    return when (ext) {
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "webp" -> "image/webp"
        "gif" -> "image/gif"
        "mp4" -> "video/mp4"
        "webm" -> "video/webm"
        "mkv" -> "video/x-matroska"
        "mp3" -> "audio/mpeg"
        "m4a" -> "audio/mp4"
        "ogg", "opus" -> "audio/ogg"
        "wav" -> "audio/wav"
        "pdf" -> "application/pdf"
        else -> fallback
    }
}

actual fun captureCameraPhoto(onPicked: (PickedMedia?) -> Unit) {
    onPicked(null)
}

actual fun pickMedia(kind: String, onPicked: (PickedMedia?) -> Unit) {
    background {
        val picked = runCatching {
            val dialog = java.awt.FileDialog(null as java.awt.Frame?, "Select ${kind}", java.awt.FileDialog.LOAD)
            dialog.isVisible = true
            val name = dialog.file ?: return@runCatching null
            val file = java.io.File(dialog.directory ?: "", name)
            if (!file.isFile || file.length() > MAX_PICKED_MEDIA_BYTES) return@runCatching null
            PickedMedia(name = name, mimeType = mediaMime(name), bytes = file.readBytes())
        }.getOrNull()
        uiScope.launch { onPicked(picked) }
    }
}


private fun localMediaDir(): java.io.File =
    java.io.File(System.getProperty("user.home") ?: ".", ".nodexa/media").apply { mkdirs() }

actual fun saveLocalMedia(key: String, bytes: ByteArray): Boolean = runCatching {
    val file = java.io.File(localMediaDir(), localMediaFileName(key))
    val tmp = java.io.File(file.parentFile, file.name + ".tmp")
    tmp.writeBytes(bytes)
    if (!tmp.renameTo(file)) {
        file.writeBytes(bytes)
        tmp.delete()
    }
    true
}.getOrDefault(false)

actual fun readLocalMedia(key: String): ByteArray? = runCatching {
    val file = java.io.File(localMediaDir(), localMediaFileName(key))
    if (file.isFile && file.length() <= MAX_PICKED_MEDIA_BYTES) file.readBytes() else null
}.getOrNull()

actual fun decodeImageBitmap(bytes: ByteArray): androidx.compose.ui.graphics.ImageBitmap? = runCatching {
    org.jetbrains.skia.Image.makeFromEncoded(bytes).toComposeImageBitmap()
}.getOrNull()

actual fun stripImageMetadata(bytes: ByteArray, mimeType: String): ByteArray = runCatching {
    val image = javax.imageio.ImageIO.read(java.io.ByteArrayInputStream(bytes)) ?: return@runCatching bytes
    val format = if (mimeType.equals("image/png", ignoreCase = true)) "png" else "jpg"
    val out = java.io.ByteArrayOutputStream()
    if (javax.imageio.ImageIO.write(image, format, out)) out.toByteArray() else bytes
}.getOrDefault(bytes)

private fun crashFile(): java.io.File =
    java.io.File(System.getProperty("user.home") ?: ".", ".nodexa/crash-last.txt")

private object DesktopRecorder {
    private var line: javax.sound.sampled.TargetDataLine? = null
    private var thread: Thread? = null
    private var buffer = java.io.ByteArrayOutputStream()
    @Volatile private var running = false

    fun start(): Boolean = runCatching {
        val format = javax.sound.sampled.AudioFormat(16_000f, 16, 1, true, false)
        val info = javax.sound.sampled.DataLine.Info(javax.sound.sampled.TargetDataLine::class.java, format)
        val input = javax.sound.sampled.AudioSystem.getLine(info) as javax.sound.sampled.TargetDataLine
        input.open(format)
        input.start()
        buffer = java.io.ByteArrayOutputStream()
        running = true
        line = input
        thread = Thread {
            val chunk = ByteArray(4096)
            while (running) {
                val read = runCatching { input.read(chunk, 0, chunk.size) }.getOrDefault(-1)
                if (read <= 0) break
                synchronized(buffer) { buffer.write(chunk, 0, read) }
            }
        }.also { it.isDaemon = true; it.start() }
        true
    }.getOrDefault(false)

    fun stop(durationMs: Long): PickedMedia? {
        running = false
        runCatching { thread?.join(500) }
        runCatching { line?.stop(); line?.close() }
        line = null
        thread = null
        val pcm = synchronized(buffer) { buffer.toByteArray() }
        buffer = java.io.ByteArrayOutputStream()
        if (pcm.isEmpty()) return null
        return PickedMedia("voice-${durationMs.coerceAtLeast(1)}.wav", "audio/wav", wavFromPcm(pcm))
    }

    fun cancel() {
        running = false
        runCatching { thread?.join(300) }
        runCatching { line?.stop(); line?.close() }
        line = null
        thread = null
        buffer = java.io.ByteArrayOutputStream()
    }
}

actual fun startVoiceRecording(): Boolean = DesktopRecorder.start()

actual fun stopVoiceRecording(durationMs: Long): PickedMedia? = DesktopRecorder.stop(durationMs)

actual fun cancelVoiceRecording() = DesktopRecorder.cancel()

private object DesktopCallAudio {
    private var line: javax.sound.sampled.TargetDataLine? = null
    private var speaker: javax.sound.sampled.SourceDataLine? = null
    private var speakerRate = 0
    private var speakerChannels = 0
    private var thread: Thread? = null
    private val speakerLock = Any()
    @Volatile private var running = false

    fun start(onFrame: (ByteArray, Int, Int) -> Unit): Boolean = runCatching {
        DesktopCallDsp.reset()
        val format = javax.sound.sampled.AudioFormat(DesktopCallDsp.SAMPLE_RATE.toFloat(), 16, 1, true, false)
        val info = javax.sound.sampled.DataLine.Info(javax.sound.sampled.TargetDataLine::class.java, format)
        val input = javax.sound.sampled.AudioSystem.getLine(info) as javax.sound.sampled.TargetDataLine
        input.open(format)
        input.start()
        running = true
        line = input
        thread = Thread {
            val chunk = ByteArray(640)
            while (running) {
                var offset = 0
                while (offset < chunk.size && running) {
                    val read = runCatching { input.read(chunk, offset, chunk.size - offset) }.getOrDefault(-1)
                    if (read <= 0) {
                        running = false
                        break
                    }
                    offset += read
                }
                if (!running || offset < chunk.size) continue
                val processed = DesktopCallDsp.processCapture(chunk, offset / 2)
                runCatching { onFrame(processed, offset / 2, DesktopCallDsp.SAMPLE_RATE) }
            }
        }.also { it.isDaemon = true; it.start() }
        true
    }.getOrDefault(false)

    fun stop() {
        running = false
        val activeLine = line
        line = null
        runCatching { activeLine?.stop(); activeLine?.close() }
        val activeThread = thread
        thread = null
        runCatching { activeThread?.interrupt(); activeThread?.join(300) }
        synchronized(speakerLock) {
            runCatching { speaker?.stop(); speaker?.close() }
            speaker = null
            speakerRate = 0
            speakerChannels = 0
        }
        DesktopCallDsp.reset()
    }

    fun play(pcm: ByteArray, sampleCount: Int, channels: Int, sampleRate: Int) {
        runCatching {
            val ch = channels.coerceAtLeast(1)
            val rate = sampleRate.coerceAtLeast(8_000)
            val frames = minOf(sampleCount.coerceAtLeast(0), pcm.size / (2 * ch))
            if (frames <= 0) return@runCatching
            DesktopCallDsp.pushPlaybackReference(pcm, frames, ch, rate)
            val output = synchronized(speakerLock) {
                var current = speaker
                if (current == null || speakerRate != rate || speakerChannels != ch) {
                    runCatching { current?.stop(); current?.close() }
                    val format = javax.sound.sampled.AudioFormat(rate.toFloat(), 16, ch, true, false)
                    val opened = javax.sound.sampled.AudioSystem.getSourceDataLine(format) as javax.sound.sampled.SourceDataLine
                    opened.open(format)
                    opened.start()
                    speaker = opened
                    speakerRate = rate
                    speakerChannels = ch
                    current = opened
                }
                current
            }
            output?.write(pcm, 0, frames * ch * 2)
        }
    }
}

actual fun startCallAudio(onFrame: (ByteArray, Int, Int) -> Unit): Boolean = DesktopCallAudio.start(onFrame)

actual fun stopCallAudio() = DesktopCallAudio.stop()

actual fun playCallAudioFrame(pcm: ByteArray, sampleCount: Int, channels: Int, sampleRate: Int) =
    DesktopCallAudio.play(pcm, sampleCount, channels, sampleRate)

actual fun yuvToImageBitmap(width: Int, height: Int, y: ByteArray, u: ByteArray, v: ByteArray): androidx.compose.ui.graphics.ImageBitmap? = runCatching {
    val argb = yuv420ToArgb(width, height, y, u, v)
    val image = java.awt.image.BufferedImage(width, height, java.awt.image.BufferedImage.TYPE_INT_ARGB)
    image.setRGB(0, 0, width, height, argb, 0, width)
    image.toComposeImageBitmap()
}.getOrNull()

actual fun startCallVideoCapture(onFrame: (Int, Int, ByteArray, ByteArray, ByteArray) -> Unit): Boolean =
    DesktopCallCamera.start(onFrame)

actual fun stopCallVideoCapture() = DesktopCallCamera.stop()

private var localAudioClip: javax.sound.sampled.Clip? = null

actual fun playLocalAudio(key: String): Boolean {
    stopLocalAudio()
    return runCatching {
        val bytes = readLocalMedia(key) ?: return@runCatching false
        val clip = javax.sound.sampled.AudioSystem.getAudioInputStream(java.io.ByteArrayInputStream(bytes))
        val opened = javax.sound.sampled.AudioSystem.getClip()
        opened.open(clip)
        localAudioClip = opened
        opened.start()
        true
    }.getOrDefault(false)
}

actual fun stopLocalAudio() {
    runCatching {
        localAudioClip?.let {
            if (it.isRunning) it.stop()
            it.close()
        }
    }
    localAudioClip = null
}

actual fun readCrashReport(): String? = runCatching {
    val file = crashFile()
    if (file.isFile && file.length() <= 64 * 1024) file.readText() else null
}.getOrNull()

actual fun clearCrashReport() {
    runCatching { crashFile().delete() }
}

actual fun sendNotificationReply(contactId: String, text: String) {
}

actual fun saveTextFile(suggestedName: String, content: String, onResult: (Boolean) -> Unit) {
    background {
        val ok = runCatching {
            val dialog = java.awt.FileDialog(null as java.awt.Frame?, "Save Nodexa backup", java.awt.FileDialog.SAVE)
            dialog.file = suggestedName
            dialog.isVisible = true
            val name = dialog.file ?: return@runCatching false
            java.io.File(dialog.directory ?: "", name).writeText(content)
            true
        }.getOrDefault(false)
        uiScope.launch { onResult(ok) }
    }
}

actual fun pickTextFile(onPicked: (String?) -> Unit) {
    background {
        val text = runCatching {
            val dialog = java.awt.FileDialog(null as java.awt.Frame?, "Open Nodexa backup", java.awt.FileDialog.LOAD)
            dialog.isVisible = true
            val name = dialog.file ?: return@runCatching null
            val file = java.io.File(dialog.directory ?: "", name)
            if (file.length() > 2L * 1024 * 1024) null else file.readText()
        }.getOrNull()
        uiScope.launch { onPicked(text) }
    }
}

actual fun requestMediaPermissions() {
}

private var activeToneClip: javax.sound.sampled.Clip? = null

actual fun playTone(name: String, ringtone: Boolean, loop: Boolean) {
    stopTone()
    background {
        runCatching {
            val file = java.io.File.createTempFile("nodexa-tone", ".wav").apply { deleteOnExit() }
            file.writeBytes(kotlinx.coroutines.runBlocking { loadToneBytes(name, ringtone) })
            val stream = javax.sound.sampled.AudioSystem.getAudioInputStream(file)
            val clip = javax.sound.sampled.AudioSystem.getClip()
            clip.open(stream)
            activeToneClip = clip
            if (loop) clip.loop(javax.sound.sampled.Clip.LOOP_CONTINUOUSLY) else clip.start()
        }
    }
}

actual fun stopTone() {
    runCatching {
        activeToneClip?.stop()
        activeToneClip?.close()
    }
    activeToneClip = null
}
