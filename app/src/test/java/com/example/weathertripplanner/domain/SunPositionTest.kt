package com.example.weathertripplanner.domain

import com.example.weathertripplanner.domain.logic.SunPosition
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

/** Глобустағы күн мен түннің шекарасы дұрыс тұруы үшін күннің орнын тексереміз. */
class SunPositionTest {

    @Test
    fun `in June the sun stands over the northern tropic`() {
        val sun = SunPosition.at(Instant.parse("2026-06-21T12:00:00Z"))

        assertEquals(23.4, sun.latitude, 0.5)
    }

    @Test
    fun `in December the sun stands over the southern tropic`() {
        val sun = SunPosition.at(Instant.parse("2026-12-21T12:00:00Z"))

        assertEquals(-23.4, sun.latitude, 0.5)
    }

    @Test
    fun `at noon UTC the sun is near Greenwich`() {
        val sun = SunPosition.at(Instant.parse("2026-03-21T12:00:00Z"))

        assertEquals(0.0, sun.latitude, 1.0)
        assertEquals(0.0, sun.longitude, 4.5)
    }

    @Test
    fun `the sun moves 15 degrees west every hour`() {
        val before = SunPosition.at(Instant.parse("2026-12-16T06:00:00Z"))
        val after = SunPosition.at(Instant.parse("2026-12-16T07:00:00Z"))

        assertEquals(15.0, before.longitude - after.longitude, 0.01)
    }
}
