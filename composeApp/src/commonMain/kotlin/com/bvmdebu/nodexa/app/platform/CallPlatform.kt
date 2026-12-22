package com.bvmdebu.nodexa.app.platform

/** Short call cues; incoming ringtone audio uses [playTone] with the bundled NCS ringtones. */
enum class CallTone { RINGBACK, RINGTONE, END }

/** Plays a short ringback/end call cue through the platform audio layer. */
expect fun playCallTone(tone: CallTone)

/** Toggles the proximity screen-off sensor for earpiece calls (platform hook). */
expect fun setProximityScreenOff(enabled: Boolean)

/** Fires a local test notification through the platform notification layer. */
expect fun showTestNotification(title: String, body: String)

/** Enables FLAG_SECURE (or platform equivalent) to block screenshots and recents previews. */
expect fun setSecureWindow(enabled: Boolean)
