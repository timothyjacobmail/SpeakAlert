package com.ghostgramlabs.speakalert.transit

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.os.SystemClock
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ghostgramlabs.speakalert.alarm.NotificationHelper
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BusCountdownNotificationTest {
    @Test fun scheduledBusPostsDepartureAsTheLiveCountdownTarget() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = context.getSystemService(NotificationManager::class.java)
        assumeTrue(manager.areNotificationsEnabled())
        val id = 987_645_321
        val before = Instant.now()
        val departure = M2Timetable.nextScheduled(before.plusMillis(1))
        // Avoid racing a real timetable boundary in the middle of the test.
        assumeTrue(departure.toEpochMilli() - before.toEpochMilli() > 10_000L)
        try {
            assertTrue(NotificationHelper(context).showNotification(
                reminderId = id.toLong(),
                title = "Bus countdown test",
                message = null,
                reminderText = M2Timetable.TOKEN,
                autoplayOnTap = false,
                dndBypassEnabled = false,
                silentAlert = true
            ))
            val posted = (1..20).firstNotNullOfOrNull {
                manager.activeNotifications.firstOrNull { it.id == id }?.notification
                    ?: run { SystemClock.sleep(50); null }
            } ?: error("Bus notification was not posted")
            assertEquals(departure.toEpochMilli(), posted.`when`)
            assertTrue(posted.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER))
            assertTrue(posted.extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN))
            assertTrue(posted.extras.getCharSequence(Notification.EXTRA_TEXT).toString().startsWith("M2 "))
            assertTrue(posted.timeoutAfter in 1..(departure.toEpochMilli() - before.toEpochMilli()))
        } finally {
            manager.cancel(id)
        }
    }
}
