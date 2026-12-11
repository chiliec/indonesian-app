package cx.viz.lancar.ui.profile

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import cx.viz.lancar.data.ContentRepository
import cx.viz.lancar.data.ProgressRepository
import cx.viz.lancar.data.SettingsRepository
import cx.viz.lancar.db.LancarDatabase
import cx.viz.lancar.platform.FakeScheduler
import cx.viz.lancar.platform.NoopAudioPlayer
import kotlinx.coroutines.runBlocking
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import cx.viz.lancar.ui.AppModule
import cx.viz.lancar.ui.theme.Accent
import kotlin.test.Test
import kotlin.test.assertEquals

class ProfileViewModelTest {
    private val fake = FakeScheduler()
    private fun module(): AppModule {
        @Suppress("SwallowedException")
        try { Class.forName("org.sqlite.JDBC") } catch (_: ClassNotFoundException) { }
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        LancarDatabase.Schema.create(driver)
        val db = LancarDatabase(driver)
        return AppModule(
            content = ContentRepository(),
            progress = ProgressRepository(db),
            settings = SettingsRepository(db),
            audio = NoopAudioPlayer(),
            reminders = fake,
        )
    }

    @Test fun setAccentPersistsAndUpdatesState() {
        val m = module()
        val vm = ProfileViewModel(m)
        vm.setAccent(Accent.BLUE)
        assertEquals(Accent.BLUE, vm.state.value.accent)
        assertEquals("BLUE", m.settings.accentName())
        assertEquals(Accent.BLUE, m.accent.value)
    }

    @Test fun setNamePersistsAndUpdatesState() {
        val m = module()
        val vm = ProfileViewModel(m)
        vm.setName("Sari")
        assertEquals("Sari", vm.state.value.name)
        assertEquals("Sari", m.settings.displayName())
    }

    @Test fun resetProgressClearsMastery() {
        val m = module()
        m.progress.recordAnswer("a", correct = true)
        ProfileViewModel(m).resetProgress()
        assertEquals(0, m.progress.modulePercent(listOf("a")))
    }

    @Test fun setShowListenTextPersistsAndUpdatesState() {
        val m = module()
        val vm = ProfileViewModel(m)
        assertEquals(false, vm.state.value.showListenText)
        vm.setShowListenText(true)
        assertEquals(true, vm.state.value.showListenText)
        assertEquals(true, m.settings.showListenText())
    }

    @Test fun setAutoPlayPersistsAndUpdatesState() {
        val m = module()
        val vm = ProfileViewModel(m)
        assertEquals(true, vm.state.value.autoPlay) // defaults on
        vm.setAutoPlay(false)
        assertEquals(false, vm.state.value.autoPlay)
        assertEquals(false, m.settings.autoPlayAudio())
    }

    @Test fun resetProgressAlsoClearsLessons() {
        val m = module()
        m.progress.recordAnswer("a", correct = true)
        m.course.markCompleted("l01", 3)
        ProfileViewModel(m).resetProgress()
        assertEquals(0, m.progress.modulePercent(listOf("a")))
        assertEquals(emptyMap(), m.course.completed())
    }

    @Test fun reminderToggleGranted() {
        val vm = ProfileViewModel(module())
        runBlocking { vm.setReminderEnabled(true) }
        assertTrue(vm.state.value.reminderEnabled)
        assertFalse(vm.state.value.reminderDenied)
    }

    @Test fun reminderToggleDeniedShowsHint() {
        fake.grant = false
        val vm = ProfileViewModel(module())
        runBlocking { vm.setReminderEnabled(true) }
        assertFalse(vm.state.value.reminderEnabled)
        assertTrue(vm.state.value.reminderDenied)
    }

    @Test fun reminderTimePersists() {
        val m = module()
        val vm = ProfileViewModel(m)
        vm.setReminderMinutes(450)
        assertEquals(450, vm.state.value.reminderMinutes)
        assertEquals(450, m.settings.reminderMinutes())
    }
}
