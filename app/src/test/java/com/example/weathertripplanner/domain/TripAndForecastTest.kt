package com.example.weathertripplanner.domain

import com.example.weathertripplanner.data.mapper.toForecast
import com.example.weathertripplanner.domain.model.CityWeather
import com.example.weathertripplanner.domain.model.Trip
import com.example.weathertripplanner.domain.model.TripList
import com.example.weathertripplanner.domain.model.TripStatus
import com.example.weathertripplanner.testutil.TestData
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Күн мен сағатқа байланысты есептеулерді тексереді. Болжам 2026 жылғы 10–16 қаңтарға берілген. */
class TripAndForecastTest {

    private val forecast = TestData.forecastDto().toForecast()

    private fun trip(start: String, end: String) = Trip(
        id = 1,
        startDate = LocalDate.parse(start),
        endDate = LocalDate.parse(end),
        note = "",
        destination = CityWeather(TestData.almaty, forecast, updatedAt = null),
    )

    @Test
    fun `trip uses only the days that are inside its dates`() {
        val days = trip("2026-01-15", "2026-01-20").forecastDays()

        assertEquals(listOf("2026-01-15", "2026-01-16"), days.map { it.date.toString() })
        assertTrue(trip("2026-03-01", "2026-03-02").forecastDays().isEmpty())
    }

    @Test
    fun `status depends on today`() {
        val trip = trip("2026-01-15", "2026-01-20")

        assertEquals(TripStatus.Upcoming(daysLeft = 5), trip.status(LocalDate.of(2026, 1, 10)))
        assertEquals(TripStatus.Ongoing, trip.status(LocalDate.of(2026, 1, 15)))
        assertEquals(TripStatus.Ongoing, trip.status(LocalDate.of(2026, 1, 20)))
        assertEquals(TripStatus.Finished, trip.status(LocalDate.of(2026, 1, 21)))
    }

    @Test
    fun `first day of the trip enters the 7-day forecast 6 days before`() {
        assertEquals(
            LocalDate.of(2026, 1, 14),
            trip("2026-01-20", "2026-01-22").forecastAvailableFrom(),
        )
    }

    @Test
    fun `visited list is suggested only for a finished trip that is still planned`() {
        val trip = trip("2026-01-15", "2026-01-20")
        val nextDay = LocalDate.of(2026, 1, 21)

        assertFalse(trip.shouldSuggestVisited(LocalDate.of(2026, 1, 20)))
        assertTrue(trip.shouldSuggestVisited(nextDay))
        assertFalse(trip.copy(list = TripList.VISITED).shouldSuggestVisited(nextDay))
        assertFalse(trip.copy(list = TripList.POSTPONED).shouldSuggestVisited(nextDay))
    }

}