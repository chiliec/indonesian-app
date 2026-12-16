package cx.viz.lancar

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import cx.viz.lancar.db.LancarDatabase

actual fun testDriver(): SqlDriver {
    // Robolectric's isolated class loader does not register the JDBC driver by itself.
    Class.forName("org.sqlite.JDBC")
    return JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { LancarDatabase.Schema.create(it) }
}
