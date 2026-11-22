package com.ghostgramlabs.speakalert.domain

import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderPauseTest {
    @Test
    fun `today ends at midnight in the phone time zone`() {
        val now = Instant.parse("2026-11-22T19:45:00Z").toEpochMilli()
        val midnight = Instant.parse("2026-11-22T20:00:00Z").toEpochMilli()
        assertEquals(midnight, nextLocalMidnight(now, ZoneId.of("Asia/Dubai")))
    }

    @Test
    fun `today ends at local midnight across daylight saving changes`() {
        val now = Instant.parse("2026-03-08T05:00:00Z").toEpochMilli()
        val midnight = Instant.parse("2026-03-09T04:00:00Z").toEpochMilli()
        assertEquals(midnight, nextLocalMidnight(now, ZoneId.of("America/New_York")))
    }
}
