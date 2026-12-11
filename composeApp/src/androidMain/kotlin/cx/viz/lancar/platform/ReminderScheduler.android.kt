package cx.viz.lancar.platform

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import cx.viz.lancar.R
import cx.viz.lancar.domain.Reminder
import java.util.concurrent.TimeUnit

private const val TAG = "study_reminder"
private const val KEY_BODY = "body"

/**
 * WorkManager keeps the queue across reboots without a boot receiver. Delivery is not exact:
 * battery saving can delay it by minutes.
 *
 * @param requestNotificationPermission shows the API 33+ runtime prompt; suspends until answered.
 */
class AndroidReminderScheduler(
    context: Context,
    private val requestNotificationPermission: suspend () -> Boolean,
) : ReminderScheduler {
    private val app = context.applicationContext

    override suspend fun requestPermission(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) requestNotificationPermission()
        else NotificationManagerCompat.from(app).areNotificationsEnabled()

    override fun replaceAll(reminders: List<Reminder>) {
        val wm = WorkManager.getInstance(app)
        wm.cancelAllWorkByTag(TAG)
        val now = System.currentTimeMillis()
        val work = reminders.mapNotNull { r ->
            val delay = r.epochMillis() - now
            if (delay <= 0) return@mapNotNull null
            OneTimeWorkRequestBuilder<ReminderWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setInputData(workDataOf(KEY_BODY to r.body))
                .addTag(TAG)
                .build()
        }
        if (work.isNotEmpty()) wm.enqueue(work)
    }
}

class ReminderWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {
    override fun doWork(): Result {
        val ctx = applicationContext
        val body = inputData.getString(KEY_BODY) ?: return Result.success()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return Result.success()

        val nm = NotificationManagerCompat.from(ctx)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(TAG, "Study reminders", NotificationManager.IMPORTANCE_DEFAULT),
            )
        }
        val open = PendingIntent.getActivity(
            ctx, 0, ctx.packageManager.getLaunchIntentForPackage(ctx.packageName), PendingIntent.FLAG_IMMUTABLE,
        )
        // shortcut: launcher icon as status-bar icon, replace with a monochrome drawable if it renders as a blob
        val notification = NotificationCompat.Builder(ctx, TAG)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Lancar")
            .setContentText(body)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        @Suppress("MissingPermission") // checked above
        nm.notify(1, notification)
        return Result.success()
    }
}
