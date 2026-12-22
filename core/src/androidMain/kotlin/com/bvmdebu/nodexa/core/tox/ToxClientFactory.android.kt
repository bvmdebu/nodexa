package com.bvmdebu.nodexa.core.tox

/** Android uses the bundled JNI c-toxcore bridge when its native library loads. */
actual fun createToxClient(): ToxClient =
    if (JniToxBridge.available) NativeToxClient() else StubToxClient()
