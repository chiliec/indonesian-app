package cx.viz.lancar

import app.cash.sqldelight.db.SqlDriver

/** A fresh in-memory database with the current schema already created. */
expect fun testDriver(): SqlDriver
