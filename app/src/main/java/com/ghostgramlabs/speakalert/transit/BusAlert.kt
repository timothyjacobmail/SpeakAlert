package com.ghostgramlabs.speakalert.transit

import com.google.gson.Gson
import androidx.annotation.Keep
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.*

@Keep
data class BusStop(val id: String, val name: String, val address: String,
    val latitude: Double? = null, val longitude: Double? = null, val arabicName: String = "", val placeId: String? = null) {
    val codeLabel: String get() = if (id.startsWith("custom-")) "Custom stop" else "Stop $id"
    fun valid() = id.isNotBlank() && id.length <= 80 && name.isNotBlank() && name.length <= 180 && (address.isNotBlank() || validPlaceId(placeId)) && address.length <= 300 &&
        (placeId == null || validPlaceId(placeId)) &&
        ((latitude == null && longitude == null) || (latitude != null && longitude != null &&
            latitude.isFinite() && longitude.isFinite() && latitude in -90.0..90.0 && longitude in -180.0..180.0))
    companion object {
        fun validPlaceId(value: String?) = value != null && value.matches(Regex("[A-Za-z0-9_-]{1,2048}"))
    }
}

@Keep
data class BusJourney(val stop: BusStop, val line: String, val destination: String,
    val enabled: Boolean = true, val offlineM2: Boolean = false, val destinationPlace: BusStop? = null,
    val connectedRoute: Boolean = false) {
    val linesInOrder get() = line.split(',').map { it.trim() }
    val title get() = if (connectedRoute) "Bus route" + if (line.isBlank()) "" else " · ${linesInOrder.joinToString(" → ")}" else "Bus $line"
    fun valid() = stop.valid() && (if (connectedRoute) destinationPlace != null && line.length <= 120 &&
        (line.isEmpty() || (linesInOrder.size <= 8 && linesInOrder.all { it.length in 1..24 }))
        else line.isNotBlank() && line.length <= 24) &&
        destination.isNotBlank() && destination.length <= 240 &&
        (destinationPlace == null || (destinationPlace.valid() && destination == destinationPlace.name))
    fun hasTimetable() = destinationPlace == null && offlineM2 && stop == BusAlert.defaultStop && line.equals("M2", true) &&
        destination == BusAlert.defaultDestination
}

@Keep
data class BusAlert(val journeys: List<BusJourney>, val readTime: Boolean = true,
    val readMinutes: Boolean = false, val readStop: Boolean = true, val readDirection: Boolean = false,
    val readBusNumber: Boolean? = null, val announceTimingSource: Boolean = false) {
    // Older reminders always read the bus number and have no saved flag.
    val speaksBusNumber get() = readBusNumber != false
    internal val speaksTimingSource get() = announceTimingSource && (readTime || readMinutes)
    internal val spokenFieldCount get() = listOf(speaksBusNumber, readTime, readMinutes, readStop, readDirection).count { it }
    fun valid() = journeys.size in 1..8 && journeys.all { it.valid() } && journeys.any { it.enabled } &&
        spokenFieldCount > 0
    companion object {
        private const val PREFIX = "Bus alerts · "
        private const val MARKER = "\n[SpeakAlertBus:1]\n"
        private val payloadMarker = Regex("""\r?\n[ \t]*\[SpeakAlertBus:(\d+)]\s*""")
        private val inlinePayloadMarker = Regex("""\s+\[SpeakAlertBus:(\d+)]\s*(?=\{)""")
        val defaultStop = BusStop("11700", "Al Hayal St / Tawjeeh Integrated Services",
            "Al Hayal St / Tawjeeh Integrated Services bus stop, Mussafah, Abu Dhabi, UAE", 24.3799795, 54.5104999)
        const val defaultDestination = "Mazyad Mall, Mohamed Bin Zayed City, Abu Dhabi, UAE"
        fun default() = BusAlert(listOf(BusJourney(defaultStop, "M2", defaultDestination, offlineM2 = true)))
        private fun markerIn(text: String): MatchResult? {
            if (!text.trimStart().startsWith(PREFIX)) return null
            return payloadMarker.find(text) ?: inlinePayloadMarker.find(text)
        }

        fun isToken(text: String?) = text?.trim() == M2Timetable.TOKEN ||
            (text != null && markerIn(text) != null)
        fun decode(text: String?): BusAlert? {
            if (text?.trim() == M2Timetable.TOKEN) return default()
            if (text == null || text.length > 32000) return null
            val marker = markerIn(text) ?: return null
            if (marker.groupValues[1] != "1") return null
            return runCatching {
                Gson().fromJson(text.substring(marker.range.last + 1), BusAlert::class.java).takeIf { it.valid() }
            }.getOrNull()
        }
        fun encode(alert: BusAlert): String {
            require(alert.valid())
            val summary = alert.journeys.filter { it.enabled }.joinToString("; ") { if (it.connectedRoute) "${it.title} from ${it.stop.name} to ${it.destination}" else "${it.line} at ${it.stop.name}" }
            return PREFIX + summary + MARKER + Gson().toJson(alert)
        }
        fun display(text: String?): String? = text?.let {
            markerIn(it)?.let { marker -> it.substring(0, marker.range.first).trim() } ?: it
        }

        fun matchesStop(stop: BusStop, name: String, latitude: Double?, longitude: Double?): Boolean {
            fun normalized(s: String) = s.lowercase(Locale.ROOT).replace(Regex("\\bstreet\\b"), "st")
                .replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()
            val nameMatches = normalized(name) == normalized(stop.name) ||
                (stop == defaultStop && "al hayal" in normalized(name) &&
                    listOf("tawjeeh", "as salami", "al salami").any { it in normalized(name) })
            if (!nameMatches) return false
            if (stop.latitude != null && stop.longitude != null && latitude != null && longitude != null) {
                val radians = Math.PI / 180
                val dy = (latitude - stop.latitude) * radians
                val dx = (longitude - stop.longitude) * radians * cos(stop.latitude * radians)
                return sqrt(dx * dx + dy * dy) * 6_371_000 < 90
            }
            return true
        }

        fun announcement(journey: BusJourney, departure: Instant?, now: Instant, options: BusAlert,
            zone: ZoneId = M2Timetable.zone): String {
            val estimate = departure?.takeIf { it >= now }
            val next = estimate ?: if (journey.hasTimetable()) M2Timetable.nextScheduled(now) else null
            val details = listOfNotNull(
                if (options.speaksBusNumber) {
                    if (journey.line.isBlank()) "bus number unavailable" else "Bus ${journey.line}"
                } else null,
                if (options.readStop) journey.stop.name.take(90) else null,
                if (options.readDirection) "toward ${journey.destination.take(90)}" else null
            ) + when {
                next != null -> options.spokenTiming(next, now, zone)
                options.readTime || options.readMinutes -> listOf("departure time unavailable")
                else -> emptyList()
            }
            val source = if (next != null && options.speaksTimingSource) {
                if (estimate != null) "Google Maps estimates: " else "The timetable lists: "
            } else ""
            return source + details.joinToString(", ", postfix = ".")
        }
    }
}

internal fun BusAlert.spokenTiming(at: Instant, now: Instant, zone: ZoneId = M2Timetable.zone): List<String> {
    val localTime = at.atZone(zone)
    val nextDay = localTime.toLocalDate() > now.atZone(zone).toLocalDate()
    val minutes = ((at.epochSecond - now.epochSecond + 59) / 60).coerceAtLeast(0)
    return listOfNotNull(
        if (readTime) DateTimeFormatter.ofPattern("h:mm a", Locale.US).format(localTime) +
            if (nextDay) " tomorrow" else "" else null,
        if (readMinutes) {
            if (minutes == 0L) "now" else "in $minutes ${if (minutes == 1L) "minute" else "minutes"}"
        } else null
    )
}
