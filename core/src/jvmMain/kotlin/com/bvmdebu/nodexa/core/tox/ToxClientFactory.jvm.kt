package com.bvmdebu.nodexa.core.tox

/** Desktop uses the real c-toxcore backend when the bundled native bridge loads. */
actual fun createToxClient(): ToxClient =
    if (ToxNativeLoader.library != null) NativeToxClient() else StubToxClient()
