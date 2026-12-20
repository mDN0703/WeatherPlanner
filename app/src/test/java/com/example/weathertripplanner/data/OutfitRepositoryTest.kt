package com.example.weathertripplanner.data

import com.example.weathertripplanner.data.repository.OutfitRepository
import com.example.weathertripplanner.data.repository.TripRepository
import com.example.weathertripplanner.data.repository.WeatherRepository
import com.example.weathertripplanner.domain.logic.ClothingItem
import com.example.weathertripplanner.domain.logic.OutfitAdvisor
import com.example.weathertripplanner.testutil.FakeTripDao
import com.example.weathertripplanner.testutil.FakeWeatherApi
import com.example.weathertripplanner.testutil.FakeWeatherDao
import com.example.weathertripplanner.testutil.TestData
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Киім кеңесі сақталған ауа райынан алынатынын тексереді. «Бүгін» – 2026 жылғы 10 қаңтар. */
@OptIn(ExperimentalCoroutinesApi::class)
class OutfitRepositoryTest {

    private val almaty = TestData.almaty
    private val dispatcher = UnconfinedTestDispatcher()
    private val api = FakeWeatherApi { TestData.forecastDto() }
    private val weatherDao = FakeWeatherDao()
    private val weatherRepository = WeatherRepository(api, weatherDao, ioDispatcher = dispatcher)
    private val tripRepository = TripRepository(FakeTripDao(weatherDao), dispatcher)
    private val repository = OutfitRepository(
        weatherRepository = weatherRepository,
        tripRepository = tripRepository,
        clock = Clock.fixed(Instant.parse("2026-01-10T06:00:00Z"), ZoneOffset.UTC),
    )

    private suspend fun addTrip(start: String, end: String): Long =
        tripRepository.addTrip(almaty.id, LocalDate.parse(start), LocalDate.parse(end), "")

    @Test
    fun `there is no outfit until the weather is downloaded`() = runTest(dispatcher) {
        weatherRepository.addCity(almaty)

        assertNull(repository.observeOutfitNow(almaty.id).first())
        assertNull(repository.observeOutfitNow("unknown-city").first())
    }

    @Test
    fun `outfit uses the saved weather and the forecast for today`() = runTest(dispatcher) {
        weatherRepository.addCity(almaty)
        weatherRepository.refreshCity(almaty.id)

        val outfit = repository.observeOutfitNow(almaty.id).first()!!

        // Тест дерегінде: −3,4 °C, −7,9 °C сияқты сезіледі, бүгін жауын-шашын ықтималдығы 88 %.
        assertEquals(-7.9, outfit.weather.coldestFeelsLikeC, 0.001)
        assertEquals(88, outfit.weather.precipitationPercent)
        assertTrue(ClothingItem.WINTER_BOOTS in outfit.items)
        assertEquals(1, api.requestCount)
    }

    @Test
    fun `trip clothes appear after the forecast is downloaded`() = runTest(dispatcher) {
        weatherRepository.addCity(almaty)
        val id = addTrip("2026-01-12", "2026-01-13")
        assertTrue(repository.observeTripClothes(id).first().isEmpty())

        weatherRepository.refreshCity(almaty.id)

        val days = tripRepository.observeTrip(id).first()!!.forecastDays()
        assertEquals(2, days.size)
        assertEquals(OutfitAdvisor.forTrip(days), repository.observeTripClothes(id).first())
    }

    @Test
    fun `distant or deleted trip has no clothes`() = runTest(dispatcher) {
        weatherRepository.addCity(almaty)
        weatherRepository.refreshCity(almaty.id)
        val distant = addTrip("2026-03-01", "2026-03-05")

        assertTrue(repository.observeTripClothes(distant).first().isEmpty())
        tripRepository.removeTrip(distant)
        assertTrue(repository.observeTripClothes(distant).first().isEmpty())
    }
}
