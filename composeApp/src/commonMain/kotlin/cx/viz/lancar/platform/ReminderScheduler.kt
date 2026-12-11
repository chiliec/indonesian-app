package cx.viz.lancar.platform

import cx.viz.lancar.domain.Reminder
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import kotlin.time.ExperimentalTime

/** Local (on-device) study reminders. No network involved. */
interface ReminderScheduler {
    /** Shows the OS notification prompt if needed; true when notifications are allowed. */
    suspend fun requestPermission(): Boolean

    /** Cancels everything pending, then queues [reminders]. An empty list just cancels. */
    fun replaceAll(reminders: List<Reminder>)
}

class NoopReminderScheduler : ReminderScheduler {
    override suspend fun requestPermission(): Boolean = false
    override fun replaceAll(reminders: List<Reminder>) = Unit
}

@OptIn(ExperimentalTime::class)
fun Reminder.epochMillis(): Long =
    LocalDate.fromEpochDays(day.toInt())
        .atTime(LocalTime(minutes / 60, minutes % 60))
        .toInstant(TimeZone.currentSystemDefault())
        .toEpochMilliseconds()
