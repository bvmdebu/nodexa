package com.bvmdebu.nodexa.core.store

import app.cash.sqldelight.db.SqlDriver

actual fun createNodexaStorage(): NodexaStorage {
    val dir = java.io.File(System.getProperty("user.home"), ".nodexa")
    dir.mkdirs()
    return SqlNodexaStorage(
        NodexaDb(
            app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver(
                url = "jdbc:sqlite:" + java.io.File(dir, "nodexa.db").absolutePath,
                schema = NodexaDb.Schema,
            ),
        ),
    )
}