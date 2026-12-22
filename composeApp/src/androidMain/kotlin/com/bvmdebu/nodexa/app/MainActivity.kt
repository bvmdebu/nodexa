package com.bvmdebu.nodexa.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.bvmdebu.nodexa.app.platform.AndroidPlatform
import com.bvmdebu.nodexa.app.platform.CurrentActivity
import com.bvmdebu.nodexa.app.platform.ExternalIntake
import com.bvmdebu.nodexa.app.platform.PickedMedia
import com.bvmdebu.nodexa.app.platform.resolvePickedMedia
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CurrentActivity.set(this)
        installCrashHandler()
        handleIntent(intent)
        setContent {
            App()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        intent.getStringExtra("nodexa_open_chat")?.takeIf { it.isNotBlank() }?.let {
            ExternalIntake.pendingChatId = it
        }
        when (intent.action) {
            Intent.ACTION_SEND -> {
                val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
                if (!shared.isNullOrBlank()) ExternalIntake.pendingText = shared.trim()
            }
            Intent.ACTION_VIEW -> {
                val link = intent.dataString
                if (!link.isNullOrBlank()) ExternalIntake.pendingText = link.trim()
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == AndroidPlatform.CAMERA_REQUEST) {
            val callback = AndroidPlatform.pendingCamera
            val file = AndroidPlatform.pendingCameraFile
            AndroidPlatform.pendingCamera = null
            AndroidPlatform.pendingCameraFile = null
            Thread {
                val picked = if (resultCode == RESULT_OK && file != null && file.isFile) {
                    runCatching {
                        val bytes = file.readBytes()
                        file.delete()
                        PickedMedia(file.name, "image/jpeg", bytes)
                    }.getOrNull()
                } else {
                    file?.delete()
                    null
                }
                runOnUiThread { callback?.invoke(picked) }
            }.start()
            return
        }
        if (requestCode == AndroidPlatform.PICK_REQUEST) {
            val callback = AndroidPlatform.pendingPickCallback
            AndroidPlatform.pendingPickCallback = null
            val uri = data?.data
            if (resultCode == RESULT_OK && uri != null) {
                val kind = AndroidPlatform.pendingPickKind
                Thread {
                    val picked = runCatching { resolvePickedMedia(this, uri, kind) }.getOrNull()
                    runOnUiThread { callback?.invoke(picked) }
                }.start()
            } else {
                callback?.invoke(null)
            }
        } else if (requestCode == AndroidPlatform.PICK_BACKUP_REQUEST) {
            val callback = AndroidPlatform.pendingBackupPick
            AndroidPlatform.pendingBackupPick = null
            val uri = data?.data
            val text = if (resultCode == RESULT_OK && uri != null) {
                runCatching {
                    contentResolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
                        val text = reader.readText()
                        if (text.length <= 2 * 1024 * 1024) text else null
                    }
                }.getOrNull()
            } else {
                null
            }
            callback?.invoke(text)
        } else if (requestCode == AndroidPlatform.SAVE_BACKUP_REQUEST) {
            val pending = AndroidPlatform.pendingBackupSave
            AndroidPlatform.pendingBackupSave = null
            val uri = data?.data
            val saved = if (resultCode == RESULT_OK && uri != null && pending != null) {
                runCatching {
                    contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(pending.first.toByteArray(Charsets.UTF_8))
                    }
                    true
                }.getOrDefault(false)
            } else {
                false
            }
            pending?.second?.invoke(saved)
        }
    }

    private fun installCrashHandler() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                File(filesDir, "crash-last.txt").writeText(
                    "Nodexa crash ${java.util.Date()}\nThread: ${thread.name}\n${error.stackTraceToString()}",
                )
            }
            previous?.uncaughtException(thread, error)
        }
    }

    override fun onDestroy() {
        CurrentActivity.clear(this)
        super.onDestroy()
    }
}
