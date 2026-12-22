package com.bvmdebu.nodexa.core.model

import kotlin.math.PI
import kotlin.math.sin

/** Built-in offline-synthesized tones (no system ringtone dependency on any platform). */
object ToneLibrary {
    data class Tone(
        val name: String,
        val ringtone: Boolean,
        val notes: List<Pair<Int, Int>> = emptyList(),
        val asset: String? = null,
        val credit: String? = null,
    )

    val notifications: List<Tone> = listOf(
        Tone("Ping", false, listOf(880 to 110, 0 to 30, 1320 to 140)),
        Tone("Bloom", false, listOf(660 to 90, 880 to 90, 1100 to 150)),
        Tone("Spark", false, listOf(1240 to 70, 0 to 25, 1660 to 90)),
        Tone("Echo", false, listOf(740 to 140, 0 to 50, 740 to 120)),
        Tone("Tock", false, listOf(440 to 80, 0 to 20, 220 to 150)),
    )

    /** 30-second edits of popular NoCopyrightSounds releases (bundled offline WAV). */
    val ringtones: List<Tone> = listOf(
        Tone(
            name = "On & On",
            ringtone = true,
            asset = "ringtones/on-and-on.wav",
            credit = "Cartoon, Jéja feat. Daniel Levi",
        ),
        Tone(
            name = "Heroes Tonight",
            ringtone = true,
            asset = "ringtones/heroes-tonight.wav",
            credit = "Janji feat. Johnning",
        ),
        Tone(
            name = "Invincible",
            ringtone = true,
            asset = "ringtones/invincible.wav",
            credit = "DEAF KEV",
        ),
        Tone(
            name = "My Heart",
            ringtone = true,
            asset = "ringtones/my-heart.wav",
            credit = "Different Heaven & EH!DE",
        ),
        Tone(
            name = "Sky High",
            ringtone = true,
            asset = "ringtones/sky-high.wav",
            credit = "Elektronomia",
        ),
    )

    fun options(ringtone: Boolean): List<Tone> = if (ringtone) ringtones else notifications

    fun normalize(name: String, ringtone: Boolean): String {
        val list = options(ringtone)
        return list.firstOrNull { it.name == name }?.name ?: list.first().name
    }

    /** Compose-resource path (`files/...`) for bundled audio, if the tone is not synthesized. */
    fun asset(name: String, ringtone: Boolean): String? {
        val list = options(ringtone)
        return (list.firstOrNull { it.name == name } ?: list.first()).asset
    }

    /** Artist credit for bundled NCS ringtones, or null for synthesized notification cues. */
    fun credit(name: String, ringtone: Boolean): String? {
        val list = options(ringtone)
        return (list.firstOrNull { it.name == name } ?: list.first()).credit
    }

    /** Synthesizes a 16 kHz mono 16-bit PCM WAV for notification cues (fallback: first tone). */
    fun wav(name: String, ringtone: Boolean): ByteArray {
        val notes = options(ringtone).firstOrNull { it.name == name }?.notes ?: options(ringtone).first().notes
        val rate = 16000
        val totalSamples = notes.sumOf { (it.second * rate) / 1000 }
        val pcm = ByteArray(totalSamples * 2)
        var index = 0
        for ((freq, durMs) in notes) {
            val samples = (durMs * rate) / 1000
            val attack = (samples * 25 / 100).coerceAtLeast(1)
            val releaseStart = samples * 70 / 100
            val release = (samples - releaseStart).coerceAtLeast(1)
            for (i in 0 until samples) {
                val env = when {
                    i < attack -> i.toFloat() / attack
                    i >= releaseStart -> (samples - i).toFloat() / release
                    else -> 1f
                }
                val sample = if (freq == 0) 0.0 else sin(2.0 * PI * freq * i / rate) * 9000.0 * env
                val s = sample.toInt().coerceIn(-32768, 32767)
                pcm[index++] = (s and 0xFF).toByte()
                pcm[index++] = ((s shr 8) and 0xFF).toByte()
            }
        }
        val out = ByteArray(44 + pcm.size)
        fun str(off: Int, text: String) { for (j in text.indices) out[off + j] = text[j].code.toByte() }
        fun i32(off: Int, v: Int) {
            out[off] = (v and 0xFF).toByte()
            out[off + 1] = ((v shr 8) and 0xFF).toByte()
            out[off + 2] = ((v shr 16) and 0xFF).toByte()
            out[off + 3] = ((v shr 24) and 0xFF).toByte()
        }
        fun i16(off: Int, v: Int) {
            out[off] = (v and 0xFF).toByte()
            out[off + 1] = ((v shr 8) and 0xFF).toByte()
        }
        str(0, "RIFF"); i32(4, 36 + pcm.size); str(8, "WAVE"); str(12, "fmt ")
        i32(16, 16); i16(20, 1); i16(22, 1); i32(24, rate); i32(28, rate * 2); i16(32, 2); i16(34, 16)
        str(36, "data"); i32(40, pcm.size)
        pcm.copyInto(out, 44)
        return out
    }
}
