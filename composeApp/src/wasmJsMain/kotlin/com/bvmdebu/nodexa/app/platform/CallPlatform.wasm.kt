package com.bvmdebu.nodexa.app.platform

actual fun playCallTone(tone: CallTone) {
    // Browser audio arrives with the real ToxAV backend.
}

actual fun setProximityScreenOff(enabled: Boolean) {
    // No proximity sensor in the browser preview.
}

actual fun showTestNotification(title: String, body: String) {
    // Browser notification support arrives with the real platform layer.
}

actual fun setSecureWindow(enabled: Boolean) {
    // No screenshot protection in the browser preview.
}
