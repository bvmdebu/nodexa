package com.bvmdebu.nodexa.core.store

actual fun createNodexaStorage(): NodexaStorage = InMemoryNodexaStorage()