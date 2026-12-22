package com.bvmdebu.nodexa.app

import android.app.Application
import com.bvmdebu.nodexa.core.store.initializeAndroidStorage

class NodexaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initializeAndroidStorage(this)
    }
}