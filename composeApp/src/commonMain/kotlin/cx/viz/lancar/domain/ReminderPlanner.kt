package cx.viz.lancar.domain

/** One local notification: [day] is an epoch day, [minutes] is minutes after local midnight. */
data class Reminder(val day: Long, val minutes: Int, val body: String)

const val DEFAULT_REMINDER_MINUTES = 1140 // 19:00
private const val WINDOW_DAYS = 7

/** One reminder per day for the next week; today is dropped once studied or once the time has passed. */
fun planReminders(
    today: Long,
    nowMinutes: Int,
    reminderMinutes: Int,
    lastStudiedDay: Long?,
    dueCountOn: (Long) -> Int,
): List<Reminder> {
    val skipToday = lastStudiedDay == today || nowMinutes >= reminderMinutes
    return (today until today + WINDOW_DAYS)
        .filterNot { it == today && skipToday }
        .map { day ->
            val due = dueCountOn(day)
            val body = if (due > 0) "$due kartu menunggu — a quick review?" else "Waktunya belajar — 5 minutes of Indonesian?"
            Reminder(day, reminderMinutes, body)
        }
}
