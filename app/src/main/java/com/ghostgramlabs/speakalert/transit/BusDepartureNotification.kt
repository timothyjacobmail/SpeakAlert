package com.ghostgramlabs.speakalert.transit

import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale

internal data class BusDepartureNotification(
    val compactText: String,
    val expandedText: String,
    val expiresAt: Instant,
    val departureCount: Int
)

internal fun busDepartureNotification(
    results: List<Pair<BusJourney, BusGoogleLookup.Result>>,
    now: Instant
): BusDepartureNotification? {
    val departures = results.mapNotNull { (journey, result) ->
        val firstRide = result.connection?.rides?.firstOrNull()
        val estimate = if (journey.connectedRoute) firstRide?.depart else result.estimate
        val live = estimate?.takeIf { it > now }
        val time = live ?: if (journey.hasTimetable()) M2Timetable.nextScheduled(now.plusMillis(1)) else null
        time?.let { BusNotificationDeparture(it, firstRide?.line ?: journey.line, firstRide?.board ?: journey.stop.name, live != null) }
    }.sortedBy { it.time }
    if (departures.isEmpty()) return null

    val zone = M2Timetable.zone
    val clock = DateTimeFormatter.ofPattern("h:mm a", Locale.US).withZone(zone)
    val dayAndTime = DateTimeFormatter.ofPattern("EEE h:mm a", Locale.US).withZone(zone)
    fun displayTime(time: Instant): String = if (time.atZone(zone).toLocalDate() == now.atZone(zone).toLocalDate()) {
        clock.format(time)
    } else dayAndTime.format(time)

    return BusDepartureNotification(
        compactText = departures.joinToString(" · ") { "${it.line} ${displayTime(it.time)}" },
        expandedText = departures.joinToString("\n") {
            val source = if (it.live) "Google Maps estimate" else "Scheduled"
            "Bus ${it.line} at ${displayTime(it.time)}\n${it.stop} · $source"
        },
        expiresAt = departures.last().time,
        departureCount = departures.size
    )
}

private data class BusNotificationDeparture(val time: Instant, val line: String, val stop: String, val live: Boolean)
