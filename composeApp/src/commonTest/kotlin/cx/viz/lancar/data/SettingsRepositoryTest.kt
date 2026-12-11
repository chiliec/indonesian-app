package cx.viz.lancar.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import cx.viz.lancar.db.LancarDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SettingsRepositoryTest {
    private fun repo(): SettingsRepository {
        @Suppress("SwallowedException")
        try { Class.forName("org.sqlite.JDBC") } catch (_: ClassNotFoundException) { }
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        LancarDatabase.Schema.create(driver)
        return SettingsRepository(LancarDatabase(driver))
    }

    @Test fun defaultsWhenEmpty() {
        val r = repo()
        assertNull(r.displayName())
        assertFalse(r.onboardingSeen())
        assertNull(r.accentName())
    }

    @Test fun roundTripsNameAccentAndFlag() {
        val r = repo()
        r.setDisplayName("Budi")
        r.setAccentName("GREEN")
        r.markOnboardingSeen()
        assertEquals("Budi", r.displayName())
        assertEquals("GREEN", r.accentName())
        assertTrue(r.onboardingSeen())
    }

    @Test fun blankNameReadsBackAsNull() {
        val r = repo()
        r.setDisplayName("   ")
        assertNull(r.displayName())
    }

    @Test fun listenTextDefaultsFalse() {
        assertFalse(repo().showListenText())
    }

    @Test fun listenTextRoundTrips() {
        val r = repo()
        r.setShowListenText(true)
        assertTrue(r.showListenText())
        r.setShowListenText(false)
        assertFalse(r.showListenText())
    }

    @Test fun autoPlayDefaultsTrue() {
        assertTrue(repo().autoPlayAudio())
    }

    @Test fun autoPlayRoundTrips() {
        val r = repo()
        r.setAutoPlayAudio(false)
        assertFalse(r.autoPlayAudio())
        r.setAutoPlayAudio(true)
        assertTrue(r.autoPlayAudio())
    }

    @Test fun reminderDefaults() {
        val r = repo()
        assertFalse(r.reminderEnabled())
        assertEquals(1140, r.reminderMinutes())
        assertNull(r.lastStudiedDay())
    }

    @Test fun reminderRoundTrip() {
        val r = repo()
        r.setReminderEnabled(true)
        r.setReminderMinutes(450)
        r.setLastStudiedDay(7)
        assertTrue(r.reminderEnabled())
        assertEquals(450, r.reminderMinutes())
        assertEquals(7L, r.lastStudiedDay())
    }

    @Test fun reminderMinutesFallsBackOnGarbage() {
        @Suppress("SwallowedException")
        try { Class.forName("org.sqlite.JDBC") } catch (_: ClassNotFoundException) { }
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        LancarDatabase.Schema.create(driver)
        val db = LancarDatabase(driver)
        val r = SettingsRepository(db)
        db.settingsQueries.upsert(key = "reminder_minutes", value = "abc")
        assertEquals(1140, r.reminderMinutes())
        db.settingsQueries.upsert(key = "reminder_minutes", value = "5000")
        assertEquals(1140, r.reminderMinutes())
    }
}
