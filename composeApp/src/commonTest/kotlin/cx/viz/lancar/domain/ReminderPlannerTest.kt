package cx.viz.lancar.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReminderPlannerTest {
    private fun plan(now: Int = 600, at: Int = 1140, studied: Long? = null, due: (Long) -> Int = { 0 }) =
        planReminders(today = 100, nowMinutes = now, reminderMinutes = at, lastStudiedDay = studied, dueCountOn = due)

    @Test fun sevenDaysStartingToday() = assertEquals((100L..106L).toList(), plan().map { it.day })

    @Test fun skipsTodayWhenStudied() = assertEquals((101L..106L).toList(), plan(studied = 100).map { it.day })

    @Test fun studiedYesterdayDoesNotSkip() = assertEquals(100L, plan(studied = 99).first().day)

    @Test fun skipsTodayWhenTimePassed() {
        assertEquals(101L, plan(now = 1140).first().day) // equal counts as passed
        assertEquals(6, plan(now = 1140).size)
    }

    @Test fun bodyUsesDueCountPerDay() {
        val r = plan(due = { if (it == 100L) 12 else 0 })
        assertEquals("12 kartu menunggu — a quick review?", r[0].body)
        assertEquals("Waktunya belajar — 5 minutes of Indonesian?", r[1].body)
        assertTrue(r.all { it.minutes == 1140 })
    }

    @Test fun todayKeptOneMinuteBeforeTheTime() = assertEquals(100L, plan(now = 1139).first().day)

    @Test fun todayDroppedExactlyAtTheTime() = assertEquals(101L, plan(now = 1140).first().day)

    @Test fun everyReminderCarriesTheChosenTime() = assertTrue(plan(at = 450).all { it.minutes == 450 })

    @Test fun studiedAndTimePassedStillSkipsOnlyToday() =
        assertEquals((101L..106L).toList(), plan(now = 1200, studied = 100).map { it.day })
}
