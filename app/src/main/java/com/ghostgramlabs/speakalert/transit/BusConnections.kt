package com.ghostgramlabs.speakalert.transit

import com.google.gson.JsonObject
import java.time.Duration
import java.time.Instant
import java.util.Locale

internal data class BusRide(val line: String, val board: String, val depart: Instant,
    val alight: String, val arrive: Instant, val walkBefore: Duration)

internal data class BusConnection(val rides: List<BusRide>, val finish: Instant) {
    fun announcement(
        alert: BusAlert,
        journey: BusJourney,
        now: Instant,
        includeWalkingDirections: Boolean = false
    ): String {
        fun time(at: Instant): String {
            return alert.spokenTiming(at, now).mapIndexed { index, value ->
                if (index == 0 && alert.readTime) "at $value" else value
            }.joinToString(", ")
        }
        return buildString {
            if (alert.speaksTimingSource) append("Google Maps estimates. ")
            if (alert.readDirection) append("Toward ${journey.destination}. ")
            rides.forEachIndexed { index, ride ->
                if (includeWalkingDirections && index > 0 && !ride.walkBefore.isZero) {
                    val minutes = (ride.walkBefore.seconds + 59) / 60
                    append("Walk about $minutes ${if (minutes == 1L) "minute" else "minutes"} to connect. ")
                }
                val board = listOfNotNull(
                    if (alert.speaksBusNumber) "bus ${ride.line}" else null,
                    if (alert.readStop) "at ${ride.board}" else null,
                    time(ride.depart).takeIf { it.isNotEmpty() }
                )
                if (board.isNotEmpty()) {
                    append(if (index == 0) "Board " else "Then board ")
                    append(board.joinToString(" "))
                    append(". ")
                }
                val alight = listOfNotNull(
                    if (alert.readStop) "at ${ride.alight}" else null,
                    time(ride.arrive).takeIf { it.isNotEmpty() }
                )
                if (alight.isNotEmpty()) append("Get off ${alight.joinToString(" ")}. ")
            }
        }.trim()
    }
}

internal object BusConnections {
    fun select(reply: JsonObject, journey: BusJourney, now: Instant): BusConnection? {
        val alternatives = reply.getAsJsonArray("routes") ?: return null
        return alternatives.mapNotNull { runCatching { parse(it.asJsonObject, journey, now) }.getOrNull() }
            .minWithOrNull(compareBy<BusConnection> { it.finish }.thenBy { it.rides.size }.thenBy { it.rides.first().depart })
    }

    private fun parse(route: JsonObject, journey: BusJourney, now: Instant): BusConnection? {
        val rides = mutableListOf<BusRide>()
        var ready = now
        var walk = Duration.ZERO
        val steps = route.getAsJsonArray("legs").single().asJsonObject.getAsJsonArray("steps")
        for (item in steps) {
            val step = item.asJsonObject
            when (step.get("travelMode")?.asString) {
                "WALK" -> {
                    val seconds = step.get("staticDuration")?.asString ?: return null
                    val duration = Duration.parse("PT" + seconds.uppercase(Locale.ROOT))
                    if (duration.isNegative) return null
                    ready = ready.plus(duration)
                    walk = walk.plus(duration)
                }
                "TRANSIT" -> {
                    val transit = step.getAsJsonObject("transitDetails")
                    val line = transit.getAsJsonObject("transitLine")
                    if (line.getAsJsonObject("vehicle").get("type").asString !in
                        setOf("BUS", "INTERCITY_BUS", "TROLLEYBUS")) return null
                    val name = (line.get("nameShort") ?: line.get("name"))?.asString?.trim().orEmpty()
                    val details = transit.getAsJsonObject("stopDetails")
                    val board = details.getAsJsonObject("departureStop").get("name").asString
                    val alight = details.getAsJsonObject("arrivalStop").get("name").asString
                    val depart = Instant.parse(details.get("departureTime").asString)
                    val arrive = Instant.parse(details.get("arrivalTime").asString)
                    if (name.isBlank() || board.isBlank() || alight.isBlank() || depart < ready || arrive <= depart ||
                        (rides.isEmpty() && depart >= now.plusSeconds(3 * 3600L))) return null
                    rides.add(BusRide(name, board, depart, alight, arrive, walk))
                    ready = arrive
                    walk = Duration.ZERO
                }
                else -> return null
            }
        }
        if (rides.isEmpty()) return null
        if (journey.line.isNotBlank() && journey.linesInOrder.map { it.uppercase(Locale.ROOT) } !=
            rides.map { it.line.uppercase(Locale.ROOT) }) return null
        return BusConnection(rides, ready)
    }
}
