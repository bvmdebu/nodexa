package com.bvmdebu.nodexa.app.platform

actual fun playCallTone(tone: CallTone) {
    // Desktop audio playback arrives with the real ToxAV backend.
}

actual fun setProximityScreenOff(enabled: Boolean) {
    // No proximity sensor on desktop.
}

actual fun showTestNotification(title: String, body: String) {
    runCatching {
        if (!java.awt.SystemTray.isSupported()) return
        val image = java.awt.image.BufferedImage(16, 16, java.awt.image.BufferedImage.TYPE_INT_ARGB)
        val g = image.createGraphics()
        g.color = java.awt.Color(45, 212, 191)
        g.fillOval(1, 1, 14, 14)
        g.dispose()
        val icon = java.awt.TrayIcon(image, "Nodexa").apply { isImageAutoSize = true }
        java.awt.SystemTray.getSystemTray().add(icon)
        icon.displayMessage(title, body, java.awt.TrayIcon.MessageType.INFO)
        Thread {
            Thread.sleep(6000)
            runCatching { java.awt.SystemTray.getSystemTray().remove(icon) }
        }.start()
    }
}

actual fun setSecureWindow(enabled: Boolean) {
    // Desktop windows have no screenshot protection flag.
}
