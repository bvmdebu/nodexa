package com.bvmdebu.nodexa.app.platform

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Person
import android.app.RemoteInput
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import android.os.CancellationSignal
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import androidx.compose.ui.graphics.asImageBitmap
import com.bvmdebu.nodexa.app.MainActivity
import kotlinx.coroutines.runBlocking

internal object AndroidPlatform {
    const val CHANNEL_MESSAGES = "nodexa_messages"
    const val CHANNEL_SERVICE = "nodexa_service"
    const val REPLY_ACTION = "com.bvmdebu.nodexa.REPLY"
    const val EXTRA_CONTACT_ID = "contact_id"
    const val KEY_REPLY = "reply_text"
    const val PICK_REQUEST = 4201
    const val PICK_BACKUP_REQUEST = 4202
    const val SAVE_BACKUP_REQUEST = 4203
    const val CAMERA_REQUEST = 4204

    var pendingPickCallback: ((PickedMedia?) -> Unit)? = null
    var pendingPickKind: String = "file"
    var pendingBackupPick: ((String?) -> Unit)? = null
    var pendingBackupSave: Pair<String, (Boolean) -> Unit>? = null
    var pendingCamera: ((PickedMedia?) -> Unit)? = null
    var pendingCameraFile: java.io.File? = null
}

private fun notificationManager(context: Context): NotificationManager =
    context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

private fun ensureChannels(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val nm = notificationManager(context)
        if (nm.getNotificationChannel(AndroidPlatform.CHANNEL_MESSAGES) == null) {
            nm.createNotificationChannel(
                NotificationChannel(
                    AndroidPlatform.CHANNEL_MESSAGES,
                    "Messages",
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply { description = "Direct and group message notifications" },
            )
        }
        if (nm.getNotificationChannel(AndroidPlatform.CHANNEL_SERVICE) == null) {
            nm.createNotificationChannel(
                NotificationChannel(
                    AndroidPlatform.CHANNEL_SERVICE,
                    "Background service",
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = "Keeps Nodexa connected while running in the background"
                    setShowBadge(false)
                },
            )
        }
    }
}

private fun openAppIntent(context: Context, contactId: String): PendingIntent {
    val intent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra("nodexa_open_chat", contactId)
    }
    return PendingIntent.getActivity(
        context,
        contactId.hashCode(),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}

actual fun authenticateBiometric(onResult: (Boolean) -> Unit) {
    val activity = CurrentActivity.get()
    if (activity == null) {
        onResult(true)
        return
    }
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
        onResult(true)
        return
    }
    val cancellation = CancellationSignal()
    val prompt = BiometricPrompt.Builder(activity)
        .setTitle("Unlock Nodexa")
        .setNegativeButton("Use PIN", activity.mainExecutor) { _, _ -> onResult(false) }
        .build()
    runCatching {
        prompt.authenticate(
            cancellation,
            activity.mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    onResult(true)
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                    onResult(false)
                }
            },
        )
    }.onFailure { onResult(false) }
}

private const val BIOMETRIC_KEY_ALIAS = "nodexa_biometric_token_v1"

private fun biometricSecretKey(): SecretKey {
    val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    (keyStore.getKey(BIOMETRIC_KEY_ALIAS, null) as? SecretKey)?.let { return it }
    val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
    generator.init(
        KeyGenParameterSpec.Builder(
            BIOMETRIC_KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(true)
            .setUserAuthenticationValidityDurationSeconds(60)
            .setInvalidatedByBiometricEnrollment(false)
            .build(),
    )
    return generator.generateKey()
}

actual fun protectBiometricToken(token: ByteArray): ByteArray? = runCatching {
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, biometricSecretKey())
    val encrypted = cipher.doFinal(token)
    val iv = cipher.iv
    byteArrayOf(iv.size.toByte()) + iv + encrypted
}.getOrNull()

actual fun unprotectBiometricToken(protected: ByteArray): ByteArray? = runCatching {
    if (protected.size < 2) return@runCatching null
    val ivSize = protected[0].toInt() and 0xFF
    if (ivSize <= 0 || protected.size < 1 + ivSize + 16) return@runCatching null
    val iv = protected.copyOfRange(1, 1 + ivSize)
    val payload = protected.copyOfRange(1 + ivSize, protected.size)
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.DECRYPT_MODE, biometricSecretKey(), GCMParameterSpec(128, iv))
    cipher.doFinal(payload)
}.getOrNull()

actual fun postMessageNotification(contactId: String, sender: String, text: String, showContent: Boolean) {
    val context = CurrentActivity.get() ?: return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) {
        return
    }
    ensureChannels(context)
    val nm = notificationManager(context)
    val person = Person.Builder().setName(sender).setImportant(true).build()
    val shown = if (showContent) text else "New message"
    val style = Notification.MessagingStyle(person).addMessage(shown, System.currentTimeMillis(), person)
    val replyIntent = Intent(context, ReplyReceiver::class.java).apply {
        action = AndroidPlatform.REPLY_ACTION
        putExtra(AndroidPlatform.EXTRA_CONTACT_ID, contactId)
    }
    val replyPending = PendingIntent.getBroadcast(
        context,
        contactId.hashCode(),
        replyIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
    )
    val remoteInput = RemoteInput.Builder(AndroidPlatform.KEY_REPLY).setLabel("Reply").build()
    val replyAction = Notification.Action.Builder(
        android.graphics.drawable.Icon.createWithResource(context, android.R.drawable.ic_menu_send),
        "Reply",
        replyPending,
    ).addRemoteInput(remoteInput).build()
    val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Notification.Builder(context, AndroidPlatform.CHANNEL_MESSAGES)
    } else {
        @Suppress("DEPRECATION")
        Notification.Builder(context)
    }
    builder.setSmallIcon(android.R.drawable.ic_dialog_email)
        .setStyle(style)
        .setContentTitle(sender)
        .setContentText(shown)
        .setContentIntent(openAppIntent(context, contactId))
        .setAutoCancel(true)
        .setCategory(Notification.CATEGORY_MESSAGE)
        .setGroup("nodexa_messages")
        .addAction(replyAction)
    nm.notify(contactId.hashCode(), builder.build())
}

actual fun cancelChatNotification(contactId: String) {
    CurrentActivity.get()?.let { notificationManager(it).cancel(contactId.hashCode()) }
}

actual fun setBackgroundService(enabled: Boolean) {
    val context = CurrentActivity.get() ?: return
    runCatching {
        context.getSharedPreferences("nodexa_service", Context.MODE_PRIVATE)
            .edit().putBoolean("enabled", enabled).apply()
    }
    val intent = Intent(context, NodexaKeepAliveService::class.java)
    runCatching {
        if (enabled) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
            else context.startService(intent)
        } else {
            context.stopService(intent)
        }
    }
}

actual fun requestNotificationPermission() {
    val activity = CurrentActivity.get() ?: return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        activity.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) {
        runCatching { activity.requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1002) }
    }
}

private const val MAX_PICKED_MEDIA_BYTES = 24 * 1024 * 1024

actual fun captureCameraPhoto(onPicked: (PickedMedia?) -> Unit) {
    val activity = CurrentActivity.get()
    if (activity == null) {
        onPicked(null)
        return
    }
    if (activity.checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
        onPicked(null)
        return
    }
    runCatching {
        val dir = java.io.File(activity.cacheDir, "camera").apply { mkdirs() }
        val file = java.io.File(dir, "photo-${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(activity, "${activity.packageName}.fileprovider", file)
        AndroidPlatform.pendingCamera = onPicked
        AndroidPlatform.pendingCameraFile = file
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
            putExtra(MediaStore.EXTRA_OUTPUT, uri)
            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        activity.startActivityForResult(intent, AndroidPlatform.CAMERA_REQUEST)
    }.onFailure {
        AndroidPlatform.pendingCamera = null
        AndroidPlatform.pendingCameraFile = null
        onPicked(null)
    }
}

actual fun pickMedia(kind: String, onPicked: (PickedMedia?) -> Unit) {
    val activity = CurrentActivity.get()
    if (activity == null) {
        onPicked(null)
        return
    }
    val mime = when (kind) {
        "image" -> "image/*"
        "video" -> "video/*"
        "audio" -> "audio/*"
        else -> "*/*"
    }
    AndroidPlatform.pendingPickCallback = onPicked
    AndroidPlatform.pendingPickKind = kind
    val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
        addCategory(Intent.CATEGORY_OPENABLE)
        type = mime
    }
    runCatching { activity.startActivityForResult(intent, AndroidPlatform.PICK_REQUEST) }
        .onFailure {
            AndroidPlatform.pendingPickCallback = null
            onPicked(null)
        }
}


internal fun resolvePickedFile(context: Context, uri: android.net.Uri): String? {
    var name: String? = null
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) name = cursor.getString(index)
            }
        }
    }
    return name?.takeIf { it.isNotBlank() } ?: uri.lastPathSegment?.substringAfterLast('/')
}

internal fun resolvePickedMedia(context: Context, uri: android.net.Uri, kind: String): PickedMedia? {
    val name = resolvePickedFile(context, uri) ?: return null
    val mime = context.contentResolver.getType(uri) ?: when (kind) {
        "image" -> "image/*"
        "video" -> "video/*"
        "audio" -> "audio/*"
        else -> "application/octet-stream"
    }
    val bytes = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val buffer = java.io.ByteArrayOutputStream()
            val chunk = ByteArray(64 * 1024)
            var total = 0L
            while (true) {
                val read = input.read(chunk)
                if (read <= 0) break
                total += read
                if (total > MAX_PICKED_MEDIA_BYTES) return@use null
                buffer.write(chunk, 0, read)
            }
            buffer.toByteArray()
        }
    }.getOrNull() ?: return null
    return PickedMedia(name = name, mimeType = mime, bytes = bytes)
}

private fun localMediaDir(context: Context): java.io.File =
    java.io.File(context.filesDir, "media").apply { mkdirs() }

actual fun saveLocalMedia(key: String, bytes: ByteArray): Boolean {
    val context = CurrentActivity.get() ?: return false
    return runCatching {
        val file = java.io.File(localMediaDir(context), localMediaFileName(key))
        val tmp = java.io.File(file.parentFile, file.name + ".tmp")
        tmp.writeBytes(bytes)
        if (!tmp.renameTo(file)) {
            file.writeBytes(bytes)
            tmp.delete()
        }
        true
    }.getOrDefault(false)
}

actual fun readLocalMedia(key: String): ByteArray? {
    val context = CurrentActivity.get() ?: return null
    return runCatching {
        val file = java.io.File(localMediaDir(context), localMediaFileName(key))
        if (file.isFile && file.length() <= MAX_PICKED_MEDIA_BYTES) file.readBytes() else null
    }.getOrNull()
}

actual fun decodeImageBitmap(bytes: ByteArray): androidx.compose.ui.graphics.ImageBitmap? = runCatching {
    android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
}.getOrNull()

private object AndroidVoiceRecorder {
    private var record: android.media.AudioRecord? = null
    private var thread: Thread? = null
    private var buffer = java.io.ByteArrayOutputStream()
    @Volatile private var running = false

    fun start(context: android.app.Activity): Boolean = runCatching {
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            return@runCatching false
        }
        val sampleRate = 16_000
        val minBuffer = android.media.AudioRecord.getMinBufferSize(
            sampleRate,
            android.media.AudioFormat.CHANNEL_IN_MONO,
            android.media.AudioFormat.ENCODING_PCM_16BIT,
        )
        if (minBuffer <= 0) return@runCatching false
        val recorder = android.media.AudioRecord(
            android.media.MediaRecorder.AudioSource.MIC,
            sampleRate,
            android.media.AudioFormat.CHANNEL_IN_MONO,
            android.media.AudioFormat.ENCODING_PCM_16BIT,
            maxOf(minBuffer * 2, 8192),
        )
        if (recorder.state != android.media.AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            return@runCatching false
        }
        buffer = java.io.ByteArrayOutputStream()
        running = true
        recorder.startRecording()
        record = recorder
        thread = Thread {
            val chunk = ByteArray(4096)
            while (running) {
                val read = runCatching { recorder.read(chunk, 0, chunk.size) }.getOrDefault(-1)
                if (read <= 0) break
                synchronized(buffer) { buffer.write(chunk, 0, read) }
            }
        }.also { it.isDaemon = true; it.start() }
        true
    }.getOrDefault(false)

    fun stop(durationMs: Long): PickedMedia? {
        running = false
        runCatching { record?.stop() }
        runCatching { thread?.join(500) }
        runCatching { record?.release() }
        record = null
        thread = null
        val pcm = synchronized(buffer) { buffer.toByteArray() }
        buffer = java.io.ByteArrayOutputStream()
        if (pcm.isEmpty()) return null
        return PickedMedia("voice-${durationMs.coerceAtLeast(1)}.wav", "audio/wav", wavFromPcm(pcm))
    }

    fun cancel() {
        running = false
        runCatching { record?.stop() }
        runCatching { thread?.join(300) }
        runCatching { record?.release() }
        record = null
        thread = null
        buffer = java.io.ByteArrayOutputStream()
    }
}

actual fun startVoiceRecording(): Boolean {
    val activity = CurrentActivity.get() ?: return false
    return AndroidVoiceRecorder.start(activity)
}

actual fun stopVoiceRecording(durationMs: Long): PickedMedia? = AndroidVoiceRecorder.stop(durationMs)

actual fun cancelVoiceRecording() = AndroidVoiceRecorder.cancel()

private object AndroidCallAudio {
    private var record: android.media.AudioRecord? = null
    private var thread: Thread? = null
    private var track: android.media.AudioTrack? = null
    private var trackRate = 0
    private var trackChannels = 0
    @Volatile private var running = false

    fun start(activity: android.app.Activity, onFrame: (ByteArray, Int, Int) -> Unit): Boolean = runCatching {
        if (activity.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) return@runCatching false
        val sampleRate = 16_000
        val minBuffer = android.media.AudioRecord.getMinBufferSize(sampleRate, android.media.AudioFormat.CHANNEL_IN_MONO, android.media.AudioFormat.ENCODING_PCM_16BIT)
        if (minBuffer <= 0) return@runCatching false
        val recorder = android.media.AudioRecord(android.media.MediaRecorder.AudioSource.VOICE_COMMUNICATION, sampleRate, android.media.AudioFormat.CHANNEL_IN_MONO, android.media.AudioFormat.ENCODING_PCM_16BIT, maxOf(minBuffer * 2, 4096))
        if (recorder.state != android.media.AudioRecord.STATE_INITIALIZED) { recorder.release(); return@runCatching false }
        running = true
        recorder.startRecording(); record = recorder
        thread = Thread {
            val chunk = ByteArray(640)
            while (running) {
                val read = runCatching { recorder.read(chunk, 0, chunk.size) }.getOrDefault(-1)
                if (read <= 0) break
                onFrame(chunk.copyOf(read), read / 2, sampleRate)
            }
        }.also { it.isDaemon = true; it.start() }
        true
    }.getOrDefault(false)

    fun stop() {
        running = false
        runCatching { record?.stop(); thread?.join(300); record?.release() }
        record = null; thread = null
        runCatching { track?.stop(); track?.release() }
        track = null; trackRate = 0; trackChannels = 0
    }

    fun play(pcm: ByteArray, sampleCount: Int, channels: Int, sampleRate: Int) {
        runCatching {
            var output = track
            if (output == null || trackRate != sampleRate || trackChannels != channels) {
                runCatching { output?.stop(); output?.release() }
                val minBuffer = android.media.AudioTrack.getMinBufferSize(sampleRate, if (channels == 2) android.media.AudioFormat.CHANNEL_OUT_STEREO else android.media.AudioFormat.CHANNEL_OUT_MONO, android.media.AudioFormat.ENCODING_PCM_16BIT)
                output = android.media.AudioTrack.Builder()
                    .setAudioAttributes(android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_VOICE_COMMUNICATION).setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH).build())
                    .setAudioFormat(android.media.AudioFormat.Builder().setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT).setSampleRate(sampleRate).setChannelMask(if (channels == 2) android.media.AudioFormat.CHANNEL_OUT_STEREO else android.media.AudioFormat.CHANNEL_OUT_MONO).build())
                    .setBufferSizeInBytes(maxOf(minBuffer * 2, 4096))
                    .setTransferMode(android.media.AudioTrack.MODE_STREAM)
                    .build()
                output.play()
                track = output; trackRate = sampleRate; trackChannels = channels
            }
            output?.write(pcm, 0, minOf(pcm.size, sampleCount * channels * 2))
        }
    }
}

actual fun startCallAudio(onFrame: (ByteArray, Int, Int) -> Unit): Boolean {
    val activity = CurrentActivity.get() ?: return false
    return AndroidCallAudio.start(activity) { pcm, count, rate -> onFrame(pcm, count, rate) }
}

actual fun stopCallAudio() = AndroidCallAudio.stop()

actual fun playCallAudioFrame(pcm: ByteArray, sampleCount: Int, channels: Int, sampleRate: Int) =
    AndroidCallAudio.play(pcm, sampleCount, channels, sampleRate)

actual fun yuvToImageBitmap(width: Int, height: Int, y: ByteArray, u: ByteArray, v: ByteArray): androidx.compose.ui.graphics.ImageBitmap? = runCatching {
    val argb = yuv420ToArgb(width, height, y, u, v)
    val bitmap = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
    bitmap.setPixels(argb, 0, width, 0, 0, width, height)
    bitmap.asImageBitmap()
}.getOrNull()

private object AndroidCallCamera {
    private var device: android.hardware.camera2.CameraDevice? = null
    private var session: android.hardware.camera2.CameraCaptureSession? = null
    private var reader: android.media.ImageReader? = null
    private var thread: android.os.HandlerThread? = null
    private var handler: android.os.Handler? = null
    @Volatile private var running = false
    @Volatile private var lastFrameAt = 0L

    fun start(activity: android.app.Activity, onFrame: (Int, Int, ByteArray, ByteArray, ByteArray) -> Unit): Boolean = runCatching {
        if (activity.checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) return@runCatching false
        val manager = activity.getSystemService(Context.CAMERA_SERVICE) as android.hardware.camera2.CameraManager
        val cameraId = manager.cameraIdList.firstOrNull { id ->
            runCatching { manager.getCameraCharacteristics(id).get(android.hardware.camera2.CameraCharacteristics.LENS_FACING) == android.hardware.camera2.CameraCharacteristics.LENS_FACING_FRONT }.getOrDefault(false)
        } ?: manager.cameraIdList.firstOrNull() ?: return@runCatching false
        val bg = android.os.HandlerThread("nodexa-camera").apply { start() }
        thread = bg; handler = android.os.Handler(bg.looper)
        val imageReader = android.media.ImageReader.newInstance(160, 120, android.graphics.ImageFormat.YUV_420_888, 2)
        reader = imageReader; running = true
        imageReader.setOnImageAvailableListener({ r ->
            val image = runCatching { r.acquireLatestImage() }.getOrNull() ?: return@setOnImageAvailableListener
            try {
                val now = android.os.SystemClock.elapsedRealtime()
                if (running && now - lastFrameAt >= 200) {
                    lastFrameAt = now
                    val w = image.width; val h = image.height
                    val planes = image.planes
                    val y = ByteArray(w * h)
                    copyPlane(planes[0], w, h, 1, y)
                    val uvW = w / 2; val uvH = h / 2
                    val u = ByteArray(uvW * uvH); val v = ByteArray(uvW * uvH)
                    copyPlane(planes[1], uvW, uvH, 2, u)
                    copyPlane(planes[2], uvW, uvH, 2, v)
                    onFrame(w, h, y, u, v)
                }
            } finally { image.close() }
        }, handler?.let { android.os.Handler(it.looper) })
        val stateCallback = object : android.hardware.camera2.CameraDevice.StateCallback() {
            override fun onOpened(camera: android.hardware.camera2.CameraDevice) {
                device = camera
                val surfaces = listOf(imageReader.surface)
                val sessionCallback = object : android.hardware.camera2.CameraCaptureSession.StateCallback() {
                    override fun onConfigured(s: android.hardware.camera2.CameraCaptureSession) {
                        session = s
                        val request = camera.createCaptureRequest(android.hardware.camera2.CameraDevice.TEMPLATE_PREVIEW).apply {
                            addTarget(imageReader.surface)
                        }.build()
                        runCatching { s.setRepeatingRequest(request, null, handler) }
                    }
                    override fun onConfigureFailed(s: android.hardware.camera2.CameraCaptureSession) { s.close() }
                }
                runCatching { camera.createCaptureSession(surfaces, sessionCallback, handler) }
            }
            override fun onDisconnected(camera: android.hardware.camera2.CameraDevice) { camera.close() }
            override fun onError(camera: android.hardware.camera2.CameraDevice, error: Int) { camera.close() }
        }
        manager.openCamera(cameraId, stateCallback, handler)
        true
    }.getOrDefault(false)

    private fun copyPlane(plane: android.media.Image.Plane, width: Int, height: Int, sampleStep: Int, out: ByteArray) {
        val buffer = plane.buffer
        val rowStride = plane.rowStride
        val pixelStride = plane.pixelStride
        val row = ByteArray(rowStride)
        for (r in 0 until height) {
            buffer.position(r * rowStride)
            val len = minOf(rowStride, buffer.remaining())
            buffer.get(row, 0, len)
            for (c in 0 until width) {
                val idx = c * pixelStride * sampleStep
                if (idx < len) out[r * width + c] = row[idx]
            }
        }
    }

    fun stop() {
        running = false
        runCatching { session?.close() }; session = null
        runCatching { device?.close() }; device = null
        runCatching { reader?.close() }; reader = null
        runCatching { thread?.quitSafely() }; thread = null; handler = null
    }
}

actual fun startCallVideoCapture(onFrame: (Int, Int, ByteArray, ByteArray, ByteArray) -> Unit): Boolean {
    val activity = CurrentActivity.get() ?: return false
    return AndroidCallCamera.start(activity, onFrame)
}

actual fun stopCallVideoCapture() = AndroidCallCamera.stop()

private var localAudioPlayer: android.media.MediaPlayer? = null

actual fun playLocalAudio(key: String): Boolean {
    stopLocalAudio()
    val context = CurrentActivity.get() ?: return false
    return runCatching {
        val bytes = readLocalMedia(key) ?: return@runCatching false
        val file = java.io.File(context.cacheDir, "nodexa-audio-preview.wav")
        file.writeBytes(bytes)
        val player = android.media.MediaPlayer()
        player.setDataSource(file.absolutePath)
        player.prepare()
        localAudioPlayer = player
        player.start()
        true
    }.getOrDefault(false)
}

actual fun stopLocalAudio() {
    runCatching {
        localAudioPlayer?.let {
            if (it.isPlaying) it.stop()
            it.release()
        }
    }
    localAudioPlayer = null
}

actual fun stripImageMetadata(bytes: ByteArray, mimeType: String): ByteArray = runCatching {
    val bitmap = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching bytes
    val out = java.io.ByteArrayOutputStream()
    val format = if (mimeType.equals("image/png", ignoreCase = true)) {
        android.graphics.Bitmap.CompressFormat.PNG
    } else {
        android.graphics.Bitmap.CompressFormat.JPEG
    }
    val ok = bitmap.compress(format, 92, out)
    bitmap.recycle()
    if (ok) out.toByteArray() else bytes
}.getOrDefault(bytes)

actual fun readCrashReport(): String? {
    val context = CurrentActivity.get() ?: return null
    return runCatching {
        val file = java.io.File(context.filesDir, "crash-last.txt")
        if (file.isFile && file.length() <= 64 * 1024) file.readText() else null
    }.getOrNull()
}

actual fun clearCrashReport() {
    val context = CurrentActivity.get() ?: return
    runCatching { java.io.File(context.filesDir, "crash-last.txt").delete() }
}

actual fun sendNotificationReply(contactId: String, text: String) {
    val client = NodexaRuntime.client ?: return
    Thread {
        runCatching { runBlocking { client.sendMessage(contactId, text) } }
    }.start()
}

class ReplyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != AndroidPlatform.REPLY_ACTION) return
        val contactId = intent.getStringExtra(AndroidPlatform.EXTRA_CONTACT_ID) ?: return
        val text = RemoteInput.getResultsFromIntent(intent)
            ?.getCharSequence(AndroidPlatform.KEY_REPLY)
            ?.toString()
            ?.trim()
            .orEmpty()
        if (text.isNotEmpty()) sendNotificationReply(contactId, text)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.cancel(contactId.hashCode())
    }
}

class NodexaKeepAliveService : android.app.Service() {
    override fun onCreate() {
        super.onCreate()
        ensureChannels(this)
        val pending = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, AndroidPlatform.CHANNEL_SERVICE)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        val notification = builder
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle("Nodexa")
            .setContentText("Keeping your peer-to-peer connection alive")
            .setContentIntent(pending)
            .setOngoing(true)
            .build()
        runCatching { startForeground(1001, notification) }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onBind(intent: Intent?): android.os.IBinder? = null
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val enabled = context.getSharedPreferences("nodexa_service", Context.MODE_PRIVATE)
            .getBoolean("enabled", false)
        if (!enabled) return
        runCatching {
            val service = Intent(context, NodexaKeepAliveService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(service)
            else context.startService(service)
        }
    }
}

actual fun saveTextFile(suggestedName: String, content: String, onResult: (Boolean) -> Unit) {
    val activity = CurrentActivity.get()
    if (activity == null) {
        onResult(false)
        return
    }
    AndroidPlatform.pendingBackupSave = content to onResult
    val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
        addCategory(Intent.CATEGORY_OPENABLE)
        type = "application/octet-stream"
        putExtra(Intent.EXTRA_TITLE, suggestedName)
    }
    runCatching { activity.startActivityForResult(intent, AndroidPlatform.SAVE_BACKUP_REQUEST) }
        .onFailure {
            AndroidPlatform.pendingBackupSave = null
            onResult(false)
        }
}

actual fun pickTextFile(onPicked: (String?) -> Unit) {
    val activity = CurrentActivity.get()
    if (activity == null) {
        onPicked(null)
        return
    }
    AndroidPlatform.pendingBackupPick = onPicked
    val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
        addCategory(Intent.CATEGORY_OPENABLE)
        type = "*/*"
        putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/octet-stream", "text/plain"))
    }
    runCatching { activity.startActivityForResult(intent, AndroidPlatform.PICK_BACKUP_REQUEST) }
        .onFailure {
            AndroidPlatform.pendingBackupPick = null
            onPicked(null)
        }
}

actual fun requestMediaPermissions() {
    val activity = CurrentActivity.get() ?: return
    val missing = buildList {
        if (activity.checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            add(Manifest.permission.CAMERA)
        }
        if (activity.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            add(Manifest.permission.RECORD_AUDIO)
        }
    }
    if (missing.isNotEmpty()) {
        runCatching { activity.requestPermissions(missing.toTypedArray(), 1003) }
    }
}

private var activeTonePlayer: android.media.MediaPlayer? = null

actual fun playTone(name: String, ringtone: Boolean, loop: Boolean) {
    stopTone()
    val context = CurrentActivity.get() ?: return
    Thread {
        runCatching {
            val file = java.io.File(context.cacheDir, "nodexa-tone.wav")
            file.writeBytes(kotlinx.coroutines.runBlocking { loadToneBytes(name, ringtone) })
            val player = android.media.MediaPlayer()
            player.setDataSource(file.absolutePath)
            player.isLooping = loop
            player.prepare()
            activeTonePlayer = player
            player.start()
        }
    }.start()
}

actual fun stopTone() {
    runCatching {
        activeTonePlayer?.let {
            if (it.isPlaying) it.stop()
            it.release()
        }
    }
    activeTonePlayer = null
}
