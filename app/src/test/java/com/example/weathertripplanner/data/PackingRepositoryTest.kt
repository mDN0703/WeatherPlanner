package com.example.weathertripplanner.data

import com.example.weathertripplanner.data.repository.PackingRepository
import com.example.weathertripplanner.data.repository.TripRepository
import com.example.weathertripplanner.data.repository.WeatherRepository
import com.example.weathertripplanner.domain.logic.PackingEntry
import com.example.weathertripplanner.domain.logic.PackingItem
import com.example.weathertripplanner.testutil.FakePackingDao
import com.example.weathertripplanner.testutil.FakeTripDao
import com.example.weathertripplanner.testutil.FakeWeatherApi
import com.example.weathertripplanner.testutil.FakeWeatherDao
import com.example.weathertripplanner.testutil.TestData
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Жинау тізімі болжамды, белгілерді және өз заттарын біріктіретінін тексереді. */
@OptIn(ExperimentalCoroutinesApi::class)
class PackingRepositoryTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val weatherDao = FakeWeatherDao()
    private val weatherRepository = WeatherRepository(
        api = FakeWeatherApi { TestData.forecastDto() },
        dao = weatherDao,
        ioDispatcher = dispatcher,
    )
    private val tripRepository = TripRepository(FakeTripDao(weatherDao), dispatcher)
    private val repository = PackingRepository(FakePackingDao(), tripRepository, dispatcher)

    private suspend fun addTrip(): Long {
        weatherRepository.addCity(TestData.almaty)
        return tripRepository.addTrip(
            TestData.almaty.id, LocalDate.of(2026, 1, 10), LocalDate.of(2026, 1, 11), "",
        )
    }

    private suspend fun entries(tripId: Long) = repository.observeChecklist(tripId).first().entries

    @Test
    fun `suggestions appear after the forecast is saved and can be marked`() = runTest(dispatcher) {
        val trip = addTrip()
        assertTrue(entries(trip).isEmpty())

        weatherRepository.refreshCity(TestData.almaty.id)
        val jacket = PackingEntry.Suggested(PackingItem.WARM_JACKET, isPacked = false)
        assertTrue(jacket in entries(trip))

        repository.setPacked(trip, jacket, isPacked = true)
        assertTrue(jacket.copy(isPacked = true) in entries(trip))

        repository.setPacked(trip, jacket, isPacked = false)
        assertTrue(jacket in entries(trip))
    }

    @Test
    fun `own items work without a forecast`() = runTest(dispatcher) {
        val trip = addTrip()

        assertTrue(repository.addOwnItem(trip, "  Паспорт "))
        val passport = entries(trip).single() as PackingEntry.Own
        assertEquals("Паспорт", passport.name)

        repository.setPacked(trip, passport, isPacked = true)
        assertTrue(repository.observeChecklist(trip).first().isComplete)

        repository.removeOwnItem(passport.id)
        assertTrue(entries(trip).isEmpty())
    }

    @Test
    fun `empty and repeated items are not added`() = runTest(dispatcher) {
        val trip = addTrip()

        assertFalse(repository.addOwnItem(trip, "   "))
        assertTrue(repository.addOwnItem(trip, "Паспорт"))
        assertFalse(repository.addOwnItem(trip, "паспорт"))

        assertEquals(1, entries(trip).size)
    }

    @Test
    fun `every trip has its own list`() = runTest(dispatcher) {
        val first = addTrip()
        val second = addTrip()

        repository.addOwnItem(first, "Паспорт")

        assertEquals(1, entries(first).size)
        assertTrue(entries(second).isEmpty())
    }
}
