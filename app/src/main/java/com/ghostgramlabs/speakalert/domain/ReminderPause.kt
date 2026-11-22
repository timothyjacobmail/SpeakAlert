package com.ghostgramlabs.speakalert.domain

import java.time.Instant
import java.time.ZoneId

// Stored alongside timed pauses so every alarm uses the same delivery gate.
internal const val PAUSE_UNTIL_RESUMED = Long.MAX_VALUE

internal fun nextLocalMidnight(
    now: Long = System.currentTimeMillis(),
    zone: ZoneId = ZoneId.systemDefault()
): Long = Instant.ofEpochMilli(now).atZone(zone).toLocalDate().plusDays(1)
    .atStartOfDay(zone).toInstant().toEpochMilli()
