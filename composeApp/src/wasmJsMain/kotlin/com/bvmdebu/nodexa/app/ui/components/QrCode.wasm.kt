package com.bvmdebu.nodexa.app.ui.components

// No QR encoder in the browser preview; QrPattern falls back to its deterministic pattern.
actual fun qrMatrix(payload: String): Array<BooleanArray>? = null
