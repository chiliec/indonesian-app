package cx.viz.lancar.platform

import cx.viz.lancar.domain.Reminder
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSDate
import platform.Foundation.timeIntervalSince1970
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter
import kotlin.coroutines.resume

class IosReminderScheduler : ReminderScheduler {
    private val center get() = UNUserNotificationCenter.currentNotificationCenter()

    // iOS shows its prompt once; later calls just report the stored answer.
    override suspend fun requestPermission(): Boolean = suspendCancellableCoroutine { cont ->
        center.requestAuthorizationWithOptions(UNAuthorizationOptionAlert or UNAuthorizationOptionSound) { granted, _ ->
            cont.resume(granted)
        }
    }

    override fun replaceAll(reminders: List<Reminder>) {
        center.removeAllPendingNotificationRequests()
        val nowMs = NSDate().timeIntervalSince1970 * 1000
        for (r in reminders) {
            val seconds = (r.epochMillis() - nowMs) / 1000
            if (seconds <= 0) continue
            val content = UNMutableNotificationContent().apply {
                setTitle("Lancar")
                setBody(r.body)
                setSound(UNNotificationSound.defaultSound)
            }
            val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(seconds, repeats = false)
            center.addNotificationRequest(
                UNNotificationRequest.requestWithIdentifier("reminder-${r.day}", content, trigger),
                withCompletionHandler = null,
            )
        }
    }
}
