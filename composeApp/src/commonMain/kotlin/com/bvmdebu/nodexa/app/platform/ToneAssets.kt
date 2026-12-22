package com.bvmdebu.nodexa.app.platform

import com.bvmdebu.nodexa.app.generated.resources.Res
import com.bvmdebu.nodexa.core.model.ToneLibrary
import org.jetbrains.compose.resources.ExperimentalResourceApi

/** Loads bundled WAV bytes for NCS ringtones, or synthesizes a notification cue. */
@OptIn(ExperimentalResourceApi::class)
suspend fun loadToneBytes(name: String, ringtone: Boolean): ByteArray {
    val asset = ToneLibrary.asset(name, ringtone)
    if (asset != null) {
        val bytes = runCatching { Res.readBytes("files/$asset") }.getOrNull()
        if (bytes != null && bytes.isNotEmpty()) return bytes
    }
    return ToneLibrary.wav(name, ringtone)
}
