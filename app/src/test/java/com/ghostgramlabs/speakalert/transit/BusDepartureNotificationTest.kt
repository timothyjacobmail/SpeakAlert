package com.ghostgramlabs.speakalert.transit

import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BusDepartureNotificationTest {
    private val now = Instant.parse("2026-11-22T12:50:00Z")
    private val m2 = BusAlert.default().journeys.single()

    @Test fun `offline timetable displays the local departure and uses it as the expiry`() {
        val result = requireNotNull(busDepartureNotification(listOf(m2 to BusGoogleLookup.Result("")), now))
        assertEquals("M2 5:03 PM", result.compactText)
        assertTrue(result.expandedText.contains("Scheduled"))
        assertEquals(Instant.parse("2026-11-22T13:03:00Z"), result.expiresAt)
    }

    @Test fun `a live estimate replaces the timetable departure`() {
        val estimate = Instant.parse("2026-11-22T13:02:00Z")
        val result = requireNotNull(busDepartureNotification(listOf(m2 to BusGoogleLookup.Result("", estimate)), now))
        assertEquals("M2 5:02 PM", result.compactText)
        assertEquals(estimate, result.expiresAt)
    }

    @Test fun `a connection expires when the first bus departs rather than at the transfer or arrival`() {
        val first = BusRide("M1", "First stop", now.plusSeconds(300), "Transfer", now.plusSeconds(600), Duration.ZERO)
        val second = BusRide("M2", "Transfer", now.plusSeconds(900), "Destination", now.plusSeconds(1200), Duration.ZERO)
        val route = m2.copy(connectedRoute = true, offlineM2 = false)
        val connection = BusConnection(listOf(first, second), second.arrive)
        val result = requireNotNull(busDepartureNotification(listOf(route to BusGoogleLookup.Result("", connection = connection)), now))
        assertEquals("M1 4:55 PM", result.compactText)
        assertEquals(first.depart, result.expiresAt)
    }

    @Test fun `multiple routes stay visible until the last displayed departure`() {
        val early = now.plusSeconds(300)
        val late = now.plusSeconds(600)
        val other = m2.copy(line = "M1", offlineM2 = false)
        val results = listOf(
            m2 to BusGoogleLookup.Result("", late),
            other to BusGoogleLookup.Result("", early)
        )
        val notification = requireNotNull(busDepartureNotification(results, now))
        assertEquals("M1 4:55 PM · M2 5:00 PM", notification.compactText)
        assertEquals(late, notification.expiresAt)
    }

    @Test fun `a past estimate without a timetable supplies no displayed departure`() {
        val other = m2.copy(line = "M1", offlineM2 = false)
        assertNull(busDepartureNotification(listOf(other to BusGoogleLookup.Result("", now.minusSeconds(1))), now))
    }
}
