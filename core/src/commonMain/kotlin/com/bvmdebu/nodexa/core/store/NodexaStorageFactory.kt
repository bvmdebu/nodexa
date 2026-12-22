package com.bvmdebu.nodexa.core.store

/** Platform storage factory: SQL on Android/Desktop, in-memory on wasm. */
expect fun createNodexaStorage(): NodexaStorage