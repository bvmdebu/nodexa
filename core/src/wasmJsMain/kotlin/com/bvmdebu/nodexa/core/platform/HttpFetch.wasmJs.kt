package com.bvmdebu.nodexa.core.platform

actual fun httpGetText(url: String, timeoutMs: Int): String? {
    // Browser fetch arrives with the real platform layer; the directory silently falls back to bundled nodes.
    return null
}
