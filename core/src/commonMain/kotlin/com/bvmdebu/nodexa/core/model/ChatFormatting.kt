package com.bvmdebu.nodexa.core.model

import kotlinx.datetime.Clock
import kotlinx.datetime.Instant

/** Settings and matching rules for automatically accepting incoming attachments. */
object AutoAcceptPolicy {
    const val NONE = "None"
    const val IMAGES = "Images"
    const val ALL = "All"

    val options: List<String> = listOf(NONE, IMAGES, ALL)

    fun normalize(raw: String): String =
        options.firstOrNull { it.equals(raw.trim(), ignoreCase = true) } ?: NONE

    /** True when an incoming attachment of [kind] should be fetched without asking. */
    fun shouldAutoAccept(policy: String, kind: MessageKind): Boolean = when (normalize(policy)) {
        ALL -> true
        IMAGES -> kind == MessageKind.IMAGE
        else -> false
    }
}

const val ACTION_MESSAGE_PREFIX = "/me "

/** True for `/me` action messages such as "/me waves hello". */
fun isActionMessage(text: String): Boolean =
    text.startsWith(ACTION_MESSAGE_PREFIX) && text.length > ACTION_MESSAGE_PREFIX.length

/** The visible body of an action message without the `/me ` prefix. */
fun actionMessageBody(text: String): String =
    if (isActionMessage(text)) text.removePrefix(ACTION_MESSAGE_PREFIX).trimStart() else text

/** Returns [desired] or `name (1).ext`, `name (2).ext`… so attachment names never collide. */
fun uniqueFileName(desired: String, existing: Collection<String?>): String {
    val name = desired.trim().ifEmpty { "file" }
    val taken = existing.mapNotNull { it?.trim()?.lowercase() }.toSet()
    if (name.lowercase() !in taken) return name
    val dot = name.lastIndexOf('.')
    val stem = if (dot > 0) name.substring(0, dot) else name
    val extension = if (dot > 0) name.substring(dot) else ""
    var index = 1
    while (true) {
        val candidate = "$stem ($index)$extension"
        if (candidate.lowercase() !in taken) return candidate
        index++
    }
}

data class TransferStats(val bytesPerSecond: Long, val etaSeconds: Long?)

/** Speed/ETA helper for active transfers; ETA is rounded up to whole seconds. */
fun transferStats(progressBytes: Long, sizeBytes: Long, bytesPerSecond: Long): TransferStats {
    val speed = bytesPerSecond.coerceAtLeast(0L)
    val remaining = (sizeBytes - progressBytes).coerceAtLeast(0L)
    val eta = if (speed > 0L && remaining > 0L) (remaining + speed - 1L) / speed else null
    return TransferStats(speed, eta)
}

/** Human-readable transcript of a conversation. */
fun exportChatAsText(
    contactName: String,
    messages: List<ChatMessage>,
    exportedAt: Long = Clock.System.now().toEpochMilliseconds(),
): String = buildString {
    append("Chat with ").append(contactName).append(" (").append(messages.size).append(" messages)\n")
    append("Exported ").append(Instant.fromEpochMilliseconds(exportedAt)).append("\n")
    messages.forEach { message ->
        val who = if (message.sentByMe) "You" else message.senderName?.takeIf { it.isNotBlank() } ?: contactName
        append('\n')
        append('[').append(Instant.fromEpochMilliseconds(message.timestamp)).append("] ")
        append(who).append(" (").append(message.state.name.lowercase()).append("): ")
        append(exportBody(message))
        message.reaction?.let { append("  [reaction: ").append(it).append(']') }
        message.replyToText?.let { quoted ->
            append("\n    > ").append(quoted.replace("\n", "\n    > "))
        }
    }
}

/** Machine-readable JSON transcript of a conversation. */
fun exportChatAsJson(
    contactName: String,
    messages: List<ChatMessage>,
    exportedAt: Long = Clock.System.now().toEpochMilliseconds(),
): String = buildString {
    append("{\n")
    append("  \"contact\": ").append(jsonString(contactName)).append(",\n")
    append("  \"exportedAt\": ").append(jsonString(Instant.fromEpochMilliseconds(exportedAt).toString())).append(",\n")
    append("  \"messages\": [")
    messages.forEachIndexed { index, message ->
        append(if (index == 0) "\n" else ",\n")
        val from = if (message.sentByMe) "You" else message.senderName?.takeIf { it.isNotBlank() } ?: contactName
        append("    {\n")
        append("      \"id\": ").append(jsonString(message.id)).append(",\n")
        append("      \"from\": ").append(jsonString(from)).append(",\n")
        append("      \"sentByMe\": ").append(message.sentByMe).append(",\n")
        append("      \"senderId\": ").append(jsonNullable(message.senderId)).append(",\n")
        append("      \"senderName\": ").append(jsonNullable(message.senderName)).append(",\n")
        append("      \"timestamp\": ").append(message.timestamp).append(",\n")
        append("      \"time\": ").append(jsonString(Instant.fromEpochMilliseconds(message.timestamp).toString())).append(",\n")
        append("      \"state\": ").append(jsonString(message.state.name)).append(",\n")
        append("      \"kind\": ").append(jsonString(message.kind.name)).append(",\n")
        append("      \"text\": ").append(jsonString(message.text)).append(",\n")
        append("      \"attachmentName\": ").append(jsonNullable(message.attachmentName)).append(",\n")
        append("      \"durationMs\": ").append(message.durationMs?.toString() ?: "null").append(",\n")
        append("      \"replyToText\": ").append(jsonNullable(message.replyToText)).append(",\n")
        append("      \"reaction\": ").append(jsonNullable(message.reaction)).append("\n")
        append("    }")
    }
    append(if (messages.isEmpty()) "]\n" else "\n  ]\n")
    append("}")
}

private fun exportBody(message: ChatMessage): String = when (message.kind) {
    MessageKind.TEXT -> actionMessageBody(message.text)
    MessageKind.IMAGE -> "[Photo] ${message.attachmentName.orEmpty()}".trim()
    MessageKind.VIDEO -> "[Video] ${message.attachmentName.orEmpty()}".trim()
    MessageKind.FILE -> "[File] ${message.attachmentName.orEmpty()}".trim()
    MessageKind.VOICE -> "[Voice message] ${(message.durationMs ?: 0L) / 1000}s"
    MessageKind.SYSTEM -> "[Group update] ${message.text}"
}

private fun jsonString(value: String): String = buildString {
    append('"')
    for (ch in value) {
        when (ch) {
            '"' -> append("\\\"")
            '\\' -> append("\\\\")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            else -> if (ch < ' ') append("\\u").append(ch.code.toString(16).padStart(4, '0')) else append(ch)
        }
    }
    append('"')
}

private fun jsonNullable(value: String?): String = if (value == null) "null" else jsonString(value)
