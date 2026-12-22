package com.bvmdebu.nodexa.core.platform

/** Performs a small HTTPS GET and returns the body, or null on any failure/timeout. */
expect fun httpGetText(url: String, timeoutMs: Int = 8000): String?
