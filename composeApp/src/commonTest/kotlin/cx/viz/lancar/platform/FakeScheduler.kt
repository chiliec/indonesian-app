package cx.viz.lancar.platform

import cx.viz.lancar.domain.Reminder

class FakeScheduler(var grant: Boolean = true) : ReminderScheduler {
    val calls = mutableListOf<List<Reminder>>()
    override suspend fun requestPermission(): Boolean = grant
    override fun replaceAll(reminders: List<Reminder>) { calls += reminders }
}
