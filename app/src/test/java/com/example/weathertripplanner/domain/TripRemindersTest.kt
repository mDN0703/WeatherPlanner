package com.example.weathertripplanner.domain

import com.example.weathertripplanner.domain.logic.PackingChecklist
import com.example.weathertripplanner.domain.logic.PackingEntry
import com.example.weathertripplanner.domain.logic.TripReminder
import com.example.weathertripplanner.domain.logic.TripReminders
import com.example.weathertripplanner.domain.model.CityWeather
import com.example.weathertripplanner.domain.model.Trip
import com.example.weathertripplanner.domain.model.TripList
import com.example.weathertripplanner.testutil.TestData
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Еске салу ережелерін тексереді. «Бүгін» – 2026 жылғы 10 қаңтар. */
class TripRemindersTest {

    private val evening = LocalDateTime.parse("2026-01-10T19:00")

    private fun trip(start: String, list: TripList = TripList.PLANNED) = Trip(
        id = LocalDate.parse(start).toEpochDay(),
        startDate = LocalDate.parse(start),
        endDate = LocalDate.parse(start).plusDays(2),
        note = "",
        destination = CityWeather(TestData.almaty, null, null),
        list = list,
    )

    private fun starts(trips: List<Trip>, now: LocalDateTime) =
        TripReminders.tripsToRemind(trips, now).map { it.startDate.toString() }

    @Test
    fun `only a trip that starts tomorrow is reminded in the evening`() {
        val trips = listOf("2026-01-09", "2026-01-10", "2026-01-11", "2026-01-12").map { trip(it) }

        assertEquals(listOf("2026-01-11"), starts(trips, evening))
    }

    @Test
    fun `reminder that is late until the night does not lose the trip`() {
        val trips = listOf(trip("2026-01-12"), trip("2026-01-11"))

        assertEquals(
            listOf("2026-01-11", "2026-01-12"),
            starts(trips, LocalDateTime.parse("2026-01-11T02:30")),
        )
        assertEquals(listOf("2026-01-12"), starts(trips, LocalDateTime.parse("2026-01-11T12:00")))
    }

    @Test
    fun `only planned trips are reminded`() {
        val trips = TripList.entries.map { trip("2026-01-11", it) }

        assertEquals(
            listOf(TripList.PLANNED),
            TripReminders.tripsToRemind(trips, evening).map { it.list },
        )
    }

    @Test
    fun `next reminder is at 19 today or tomorrow`() {
        val today = ZonedDateTime.parse("2026-01-10T19:00:00+05:00[Asia/Almaty]")

        assertEquals(today, TripReminders.nextRun(today.minusMinutes(1)))
        assertEquals(today.plusDays(1), TripReminders.nextRun(today))
    }

    @Test
    fun `reminder counts the items that are not packed`() {
        val reminder = TripReminder(
            trip = trip("2026-01-11"),
            startsToday = false,
            checklist = PackingChecklist(
                listOf(
                    PackingEntry.Own(1, "Паспорт", isPacked = true),
                    PackingEntry.Own(2, "Билет", isPacked = false),
                ),
            ),
        )

        assertEquals(1, reminder.notPackedCount)
        assertNull(reminder.firstDay)
    }
}
