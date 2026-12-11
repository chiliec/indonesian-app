package cx.viz.lancar.ui

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import cx.viz.lancar.data.ContentRepository
import cx.viz.lancar.data.ProgressRepository
import cx.viz.lancar.data.SettingsRepository
import cx.viz.lancar.db.LancarDatabase
import cx.viz.lancar.domain.Reminder
import cx.viz.lancar.platform.FakeScheduler
import cx.viz.lancar.platform.NoopAudioPlayer
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppModuleRemindersTest {
    private val fake = FakeScheduler()
    private val m: AppModule = run {
        @Suppress("SwallowedException")
        try { Class.forName("org.sqlite.JDBC") } catch (_: ClassNotFoundException) { }
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        LancarDatabase.Schema.create(driver)
        val db = LancarDatabase(driver)
        AppModule(
            content = ContentRepository(),
            progress = ProgressRepository(db) { 100L },
            settings = SettingsRepository(db),
            audio = NoopAudioPlayer(),
            reminders = fake,
            nowMinutes = { 600 },
        )
    }

    private fun enable() = runBlocking { m.setReminderEnabled(true) }

    @Test fun enableGrantedQueuesSeven() {
        assertTrue(enable())
        assertEquals(7, fake.calls.last().size)
        assertTrue(m.settings.reminderEnabled())
    }

    @Test fun enableDeniedStaysOff() {
        fake.grant = false
        assertFalse(enable())
        assertFalse(m.settings.reminderEnabled())
        assertTrue(fake.calls.all { it.isEmpty() })
    }

    @Test fun disableCancelsAll() {
        enable()
        assertFalse(runBlocking { m.setReminderEnabled(false) })
        assertEquals(emptyList<Reminder>(), fake.calls.last())
    }

    @Test fun markStudiedDoesNotTouchScheduler() {
        enable()
        val n = fake.calls.size
        m.markStudied()
        assertEquals(n, fake.calls.size)
        assertEquals(100L, m.settings.lastStudiedDay())
    }

    @Test fun refreshAfterStudySkipsToday() {
        enable(); m.markStudied(); m.refreshReminders()
        assertEquals(101L, fake.calls.last().first().day)
    }

    @Test fun timeChangeAfterStudyKeepsTodaySkipped() {
        enable(); m.markStudied(); m.setReminderMinutes(1380)
        assertEquals(101L, fake.calls.last().first().day)
        assertEquals(1380, fake.calls.last().first().minutes)
    }

    @Test fun refreshWhenDisabledQueuesNothing() {
        m.refreshReminders()
        assertEquals(emptyList<Reminder>(), fake.calls.last())
    }

    @Test fun bodyCarriesDueCount() {
        m.progress.recordAnswer("a", correct = true) // first mastery schedules the card for a later day
        enable()
        assertTrue(fake.calls.last().any { it.body.endsWith("kartu menunggu — a quick review?") })
    }
}
