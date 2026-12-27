package com.example.weathertripplanner.domain

import com.example.weathertripplanner.domain.logic.TripListMover
import com.example.weathertripplanner.domain.logic.TripMove
import com.example.weathertripplanner.domain.model.CityWeather
import com.example.weathertripplanner.domain.model.Trip
import com.example.weathertripplanner.domain.model.TripList
import com.example.weathertripplanner.testutil.TestData
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Сапардың күніне қарай тізім ауыстыру ережелері. Сапар 10–12 қаңтарда. */
class TripListMoverTest {

    private fun trip(list: TripList, id: Long = 1) = Trip(
        id = id,
        startDate = LocalDate.parse("2026-01-10"),
        endDate = LocalDate.parse("2026-01-12"),
        note = "",
        destination = CityWeather(TestData.almaty, forecast = null, updatedAt = null),
        list = list,
    )

    private fun target(list: TripList, today: String): TripList? =
        TripListMover.targetList(trip(list), LocalDate.parse(today))

    @Test
    fun `planned trip waits for its first day`() {
        assertNull(target(TripList.PLANNED, "2026-01-09"))
        assertEquals(TripList.TRAVELLING, target(TripList.PLANNED, "2026-01-10"))
        assertEquals(TripList.TRAVELLING, target(TripList.PLANNED, "2026-01-12"))
    }

    @Test
    fun `trip is visited only after its last day`() {
        assertNull(target(TripList.TRAVELLING, "2026-01-12"))
        assertEquals(TripList.VISITED, target(TripList.TRAVELLING, "2026-01-13"))
    }

    @Test
    fun `planned trip goes straight to visited when the app was closed`() {
        assertEquals(TripList.VISITED, target(TripList.PLANNED, "2026-02-01"))
    }

    @Test
    fun `user who left early stays in travelling`() {
        assertNull(target(TripList.TRAVELLING, "2026-01-05"))
    }

    @Test
    fun `dream, postponed and visited trips never move`() {
        for (list in listOf(TripList.DREAM, TripList.POSTPONED, TripList.VISITED)) {
            for (day in listOf("2026-01-09", "2026-01-11", "2026-01-13")) {
                assertNull("$list $day", target(list, day))
            }
        }
    }

    @Test
    fun `only the trips that must move are returned`() {
        val trips = listOf(
            trip(TripList.PLANNED, id = 1),
            trip(TripList.TRAVELLING, id = 2),
            trip(TripList.DREAM, id = 3),
        )

        assertEquals(
            listOf(TripMove(1, TestData.almaty.name, TripList.TRAVELLING)),
            TripListMover.moves(trips, LocalDate.parse("2026-01-11")),
        )
    }
}
