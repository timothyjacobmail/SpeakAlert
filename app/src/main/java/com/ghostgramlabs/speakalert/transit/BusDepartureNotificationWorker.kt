package com.ghostgramlabs.speakalert.transit

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.ghostgramlabs.speakalert.R
import com.ghostgramlabs.speakalert.VoiceReminderApp
import com.ghostgramlabs.speakalert.util.AppLocale
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Resolves transit outside the alarm receiver's broadcast deadline, even without autoplay. */
class BusDepartureNotificationWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val id = inputData.getLong(REMINDER_ID, -1L)
        val token = inputData.getString(LOOKUP_TOKEN) ?: return Result.success()
        val context = applicationContext
        val manager = context.getSystemService(NotificationManager::class.java)
        fun currentNotification(): Notification? = manager.activeNotifications.firstOrNull {
            it.id == id.toInt() && it.tag == null && it.notification.extras.getString(LOOKUP_TOKEN) == token
        }?.notification

        val original = currentNotification() ?: return Result.success()
        val app = context as VoiceReminderApp
        val text = app.container.reminderRepository.getReminder(id)?.reminderText
        if (text == null || original.extras.getInt(TEXT_HASH) != text.hashCode()) return Result.success()
        val alert = BusAlert.decode(text) ?: return Result.success()
        val departures = BusGoogleLookup.resolve(context, alert)

        return withContext(Dispatchers.Main.immediate) {
            // A swipe, Done, Snooze or a new alert may have removed/replaced it during lookup.
            val current = currentNotification() ?: return@withContext Result.success()
            val now = Instant.now()
            val timing = busDepartureNotification(departures, now)
            val strings = AppLocale.localizedContext(context)
            val fallback = strings.getString(R.string.bus_notification_time_unavailable)
            val builder = Notification.Builder.recoverBuilder(context, current)
                .setContentText(timing?.compactText ?: fallback)
                .setStyle(Notification.BigTextStyle().bigText(timing?.expandedText ?: fallback))
                .setOnlyAlertOnce(true)
                .setFullScreenIntent(null, false)
            if (timing != null) {
                val remaining = timing.expiresAt.toEpochMilli() - System.currentTimeMillis()
                if (remaining <= 0) {
                    manager.cancel(id.toInt())
                    return@withContext Result.success()
                }
                builder.setWhen(timing.expiresAt.toEpochMilli())
                    .setShowWhen(true)
                    .setUsesChronometer(true)
                    .setChronometerCountDown(true)
                    .setSubText(strings.getString(
                        if (timing.departureCount > 1) R.string.bus_countdown_last_departure else R.string.bus_countdown_departure
                    ))
                    .setOngoing(false)
                    .setTimeoutAfter(remaining)
            } else {
                builder.setShowWhen(false).setUsesChronometer(false).setSubText(null).setTimeoutAfter(0)
            }
            manager.notify(id.toInt(), builder.build())
            Result.success()
        }
    }

    companion object {
        internal const val LOOKUP_TOKEN = "speakalert.bus.lookup"
        internal const val TEXT_HASH = "speakalert.bus.textHash"
        private const val REMINDER_ID = "reminderId"

        internal fun enqueue(context: Context, reminderId: Long, token: String) {
            val request = OneTimeWorkRequestBuilder<BusDepartureNotificationWorker>()
                .setInputData(workDataOf(REMINDER_ID to reminderId, LOOKUP_TOKEN to token))
            if (Build.VERSION.SDK_INT >= 31) {
                request.setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            }
            WorkManager.getInstance(context).enqueue(request.build())
        }
    }
}
