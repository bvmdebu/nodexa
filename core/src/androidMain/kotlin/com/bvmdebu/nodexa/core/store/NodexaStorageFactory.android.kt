package com.bvmdebu.nodexa.core.store

import android.content.Context
import app.cash.sqldelight.db.SqlDriver

/** Set by the Android entrypoint (Application.onCreate) before any DB use. */
lateinit var androidContextHolder: Context
    private set

/** Called from the Android Application to enable SQL persistence. */
fun initializeAndroidStorage(context: Context) {
    androidContextHolder = context
}

actual fun createNodexaStorage(): NodexaStorage =
    SqlNodexaStorage(
        NodexaDb(
            app.cash.sqldelight.driver.android.AndroidSqliteDriver(
                NodexaDb.Schema,
                androidContextHolder,
                "nodexa.db",
            ),
        ),
    )