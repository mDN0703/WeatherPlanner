package com.example.weathertripplanner.data

import com.example.weathertripplanner.data.repository.AssistantRepository
import com.example.weathertripplanner.data.repository.TripRepository
import com.example.weathertripplanner.data.repository.WeatherRepository
import com.example.weathertripplanner.domain.logic.LocalAnswer
import com.example.weathertripplanner.domain.model.TripList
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
import org.junit.Assert.assertTrue
import org.junit.Test

/** Көмекші сақталған қалаларды, болжамды және сапарларды пайдаланатынын тексереді. «Бүгін» – 10 қаңтар. */
@OptIn(ExperimentalCoroutinesApi::class)
class AssistantRepositoryTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val api = FakeWeatherApi { TestData.forecastDto() }
    private val weatherDao = FakeWeatherDao()
    private val weatherRepository = WeatherRepository(api, weatherDao, ioDispatcher = dispatcher)
    private val tripRepository = TripRepository(FakeTripDao(weatherDao), dispatcher)
    private val repository = AssistantRepository(
        weatherRepository = weatherRepository,
        tripRepository = tripRepository,
        clock = Clock.fixed(Instant.parse("2026-01-10T06:00:00Z"), ZoneOffset.UTC),
        dispatcher = dispatcher,
    )

    @Test
    fun `without cities the assistant asks to add one`() = runTest(dispatcher) {
        assertEquals(LocalAnswer.NoCities, repository.answer("Бүгін не киемін?", null))
        assertTrue(repository.observeCities().first().isEmpty())
    }

    @Test
    fun `answer uses the saved forecast of the selected city`() = runTest(dispatcher) {
        weatherRepository.addCity(TestData.almaty)
        weatherRepository.addCity(TestData.tokyo)
        weatherRepository.refreshCity(TestData.tokyo.id)

        val answer = repository.answer("Бүгін не киемін?", TestData.tokyo.id)

        val clothes = answer as LocalAnswer.Clothes
        assertEquals(TestData.tokyo, clothes.city)
        assertEquals(LocalDate.of(2026, 1, 10), clothes.day.date)
        assertEquals(listOf(TestData.almaty, TestData.tokyo), repository.observeCities().first())
        // Жауап үшін жаңа сұраныс жіберілмейді.
        assertEquals(1, api.requestCount)
    }

    @Test
    fun `city without a downloaded forecast gets its own answer`() = runTest(dispatcher) {
        weatherRepository.addCity(TestData.almaty)

        assertEquals(
            LocalAnswer.NoForecast(TestData.almaty),
            repository.answer("Ертең жаңбыр жауа ма?", TestData.almaty.id),
        )
    }

    @Test
    fun `packing list ignores trips from the dream list`() = runTest(dispatcher) {
        weatherRepository.addCity(TestData.almaty)
        weatherRepository.refreshCity(TestData.almaty.id)
        val dream = tripRepository.addTrip(
            TestData.almaty.id, LocalDate.of(2026, 1, 11), LocalDate.of(2026, 1, 12), "",
        )
        tripRepository.moveTrip(dream, TripList.DREAM)
        assertEquals(LocalAnswer.NoTrips, repository.answer("Сапарға не алайын?", null))

        tripRepository.moveTrip(dream, TripList.PLANNED)
        val packing = repository.answer("Сапарға не алайын?", null) as LocalAnswer.Packing

        assertEquals(dream, packing.trip.id)
        assertTrue(packing.items.isNotEmpty())
    }
}
