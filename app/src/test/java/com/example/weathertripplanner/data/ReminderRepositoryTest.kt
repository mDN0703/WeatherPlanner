package com.example.weathertripplanner.data

import com.example.weathertripplanner.data.repository.PackingRepository
import com.example.weathertripplanner.data.repository.ReminderRepository
import com.example.weathertripplanner.data.repository.TripRepository
import com.example.weathertripplanner.data.repository.WeatherRepository
import com.example.weathertripplanner.domain.model.TripList
import com.example.weathertripplanner.testutil.FakePackingDao
import com.example.weathertripplanner.testutil.FakeTripDao
import com.example.weathertripplanner.testutil.FakeWeatherApi
import com.example.weathertripplanner.testutil.FakeWeatherDao
import com.example.weathertripplanner.testutil.TestData
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Еске салу сапарды, болжамды және жинау тізімін біріктіретінін тексереді. */
@OptIn(ExperimentalCoroutinesApi::class)
class ReminderRepositoryTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val weatherDao = FakeWeatherDao()
    private val weather = WeatherRepository(
        api = FakeWeatherApi { TestData.forecastDto() },
        dao = weatherDao,
        ioDispatcher = dispatcher,
    )
    private val trips = TripRepository(FakeTripDao(weatherDao), dispatcher)
    private val packing = PackingRepository(FakePackingDao(), trips, dispatcher)
    private val repository = ReminderRepository(trips, packing)

    private val startDate = LocalDate.of(2026, 1, 11)
    private val eveningBefore = LocalDateTime.parse("2026-01-10T19:00")

    private suspend fun addTrip(): Long {
        weather.addCity(TestData.almaty)
        return trips.addTrip(TestData.almaty.id, startDate, startDate.plusDays(1), "")
    }

    @Test
    fun `reminder has the forecast and the packing list`() = runTest(dispatcher) {
        val trip = addTrip()
        weather.refreshCity(TestData.almaty.id)
        packing.addOwnItem(trip, "Паспорт")

        val reminder = repository.getReminders(eveningBefore).single()

        assertEquals(trip, reminder.trip.id)
        assertEquals(startDate, reminder.firstDay?.date)
        assertTrue(reminder.checklist.hasOwn("Паспорт"))
        assertEquals(reminder.checklist.entries.size, reminder.notPackedCount)
        assertFalse(reminder.startsToday)
    }

    @Test
    fun `reminder works without a saved forecast`() = runTest(dispatcher) {
        addTrip()

        val reminder = repository.getReminders(eveningBefore).single()

        assertNull(reminder.firstDay)
        assertEquals(0, reminder.notPackedCount)
    }

    @Test
    fun `late reminder says that the trip starts today`() = runTest(dispatcher) {
        addTrip()

        assertTrue(repository.getReminders(eveningBefore.plusHours(8)).single().startsToday)
    }

    @Test
    fun `moved or removed trip is not reminded`() = runTest(dispatcher) {
        val moved = addTrip()
        val removed = addTrip()
        trips.moveTrip(moved, TripList.POSTPONED)
        trips.removeTrip(removed)

        assertTrue(repository.getReminders(eveningBefore).isEmpty())
    }
}
