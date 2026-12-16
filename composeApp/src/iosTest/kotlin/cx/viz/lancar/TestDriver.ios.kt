package cx.viz.lancar

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import app.cash.sqldelight.driver.native.wrapConnection
import co.touchlab.sqliter.DatabaseConfiguration
import cx.viz.lancar.db.LancarDatabase

private var count = 0

// A named in-memory database is shared by every connection with that name, so each call gets its own name.
actual fun testDriver(): SqlDriver = NativeSqliteDriver(
    DatabaseConfiguration(
        name = "test-${count++}",
        version = LancarDatabase.Schema.version.toInt(),
        create = { c -> wrapConnection(c) { LancarDatabase.Schema.create(it) } },
        inMemory = true,
    )
)
