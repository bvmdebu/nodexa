package com.bvmdebu.nodexa.core.model

/** Predefined replies offered when declining an incoming call with a message. */
const val DEFAULT_QUICK_CALL_REPLIES: String =
    "Can't talk right now, I'll call you back.\nCall you in 5 minutes.\nCan we talk later?"

const val MAX_QUICK_REPLIES = 6
const val MAX_QUICK_REPLY_LENGTH = 120

/** Parses the newline-separated quick replies setting into a clean, bounded list. */
fun decodeQuickReplies(text: String): List<String> =
    text.lineSequence()
        .map { it.trim().replace("\n", " ") }
        .filter { it.isNotEmpty() }
        .map { it.take(MAX_QUICK_REPLY_LENGTH) }
        .take(MAX_QUICK_REPLIES)
        .toList()

/** Serialises the editable quick-replies list back to the setting string. */
fun encodeQuickReplies(replies: List<String>): String =
    replies.map { it.trim().replace("\n", " ") }
        .filter { it.isNotEmpty() }
        .map { it.take(MAX_QUICK_REPLY_LENGTH) }
        .take(MAX_QUICK_REPLIES)
        .joinToString("\n")

object AudioRoutes {
    const val EARPIECE = "Earpiece"
    const val SPEAKER = "Speaker"
    const val HEADSET = "Headset"
    const val BLUETOOTH = "Bluetooth"
    val options: List<String> = listOf(EARPIECE, SPEAKER, HEADSET, BLUETOOTH)

    fun normalize(raw: String): String =
        options.firstOrNull { it.equals(raw.trim(), ignoreCase = true) } ?: EARPIECE
}

/** Codec/bitrate/fps figures shown in the in-call stats overlay. */
data class CallQualityProfile(
    val audioCodec: String,
    val audioBitrateKbps: Int,
    val videoCodec: String?,
    val videoBitrateKbps: Int?,
    val videoFps: Int?,
    val videoResolution: String?,
)

fun callQualityProfile(audioQuality: String, videoQuality: String, video: Boolean): CallQualityProfile {
    val audioKbps = when (audioQuality.trim().lowercase()) {
        "low" -> 8
        "high" -> 64
        else -> 20
    }
    if (!video) return CallQualityProfile("Opus 48 kHz", audioKbps, null, null, null, null)
    return when (videoQuality.trim().lowercase()) {
        "low" -> CallQualityProfile("Opus 48 kHz", audioKbps, "VP8", 300, 15, "320x240")
        "high" -> CallQualityProfile("Opus 48 kHz", audioKbps, "VP8", 1600, 30, "1280x720")
        else -> CallQualityProfile("Opus 48 kHz", audioKbps, "VP8", 800, 24, "640x360")
    }
}
