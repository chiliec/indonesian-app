package cx.viz.lancar.ui.onboarding

import cx.viz.lancar.testDriver
import cx.viz.lancar.data.SettingsRepository
import cx.viz.lancar.db.LancarDatabase
import cx.viz.lancar.ui.theme.formatMinutes
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OnboardingViewModelTest {
    private fun settings(): SettingsRepository {
        val driver = testDriver()
        return SettingsRepository(LancarDatabase(driver))
    }

    @Test fun stepsAdvanceAndClamp() {
        val vm = OnboardingViewModel(settings())
        assertEquals(0, vm.state.value.step)
        vm.next(); assertEquals(1, vm.state.value.step)
        vm.next(); assertEquals(2, vm.state.value.step)
        vm.next(); assertEquals(2, vm.state.value.step) // clamped at LAST_STEP
        vm.back()
        vm.back(); vm.back(); assertEquals(0, vm.state.value.step) // clamped at 0
    }

    @Test fun finishStoresNameAndMarksSeen() {
        val s = settings()
        val vm = OnboardingViewModel(s)
        vm.onNameChange("Budi")
        vm.finish()
        assertEquals("Budi", s.displayName())
        assertTrue(s.onboardingSeen())
    }

    @Test fun blankNameAllowed() {
        val s = settings()
        val vm = OnboardingViewModel(s)
        vm.finish()
        assertNull(s.displayName())
        assertTrue(s.onboardingSeen())
    }

    @Test fun finishWithReminderPassesChosenTime() {
        val s = settings()
        var got = -1
        val vm = OnboardingViewModel(s) { got = it; true }
        vm.onReminderTimeChange(450)
        runBlocking { vm.finishWithReminder() }
        assertEquals(450, got)
        assertTrue(s.onboardingSeen())
    }

    @Test fun reminderTimeDefaultsToSevenPm() = assertEquals(1140, OnboardingViewModel(settings()).state.value.reminderMinutes)

    @Test fun formatMinutesPads() {
        assertEquals("07:05", formatMinutes(425))
        assertEquals("19:00", formatMinutes(1140))
    }
}
