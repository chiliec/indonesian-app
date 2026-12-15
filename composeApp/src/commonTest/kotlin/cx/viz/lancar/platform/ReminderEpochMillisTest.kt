package cx.viz.lancar.platform

import cx.viz.lancar.domain.Reminder
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/** Both platform schedulers fire at [epochMillis], so it must land on the chosen local wall-clock time. */
@OptIn(ExperimentalTime::class)
class ReminderEpochMillisTest {
    private val day = LocalDate(2026, 12, 16).toEpochDays().toLong()

    private fun local(r: Reminder): LocalDateTime =
        Instant.fromEpochMilliseconds(r.epochMillis()).toLocalDateTime(TimeZone.currentSystemDefault())

    @Test fun landsOnChosenLocalTime() =
        assertEquals(LocalDateTime(2026, 12, 16, 19, 0), local(Reminder(day, 1140, "")))

    @Test fun midnightStaysOnTheSameDay() =
        assertEquals(LocalDateTime(2026, 12, 16, 0, 0), local(Reminder(day, 0, "")))

    @Test fun lastMinuteStaysOnTheSameDay() =
        assertEquals(LocalDateTime(2026, 12, 16, 23, 59), local(Reminder(day, 1439, "")))

    @Test fun nextDayIsAboutADayLater() {
        val gapHours = (Reminder(day + 1, 1140, "").epochMillis() - Reminder(day, 1140, "").epochMillis()) / 3_600_000.0
        assertTrue(gapHours in 23.0..25.0, "gap was $gapHours h") // 23/25 on a DST switch
    }
}
