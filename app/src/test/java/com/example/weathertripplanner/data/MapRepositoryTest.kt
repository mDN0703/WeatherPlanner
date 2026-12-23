package com.example.weathertripplanner.data

import com.example.weathertripplanner.data.repository.MapRepository
import com.example.weathertripplanner.data.repository.RefreshResult
import com.example.weathertripplanner.domain.model.City
import com.example.weathertripplanner.domain.model.MapPoints
import com.example.weathertripplanner.domain.model.WeatherError
import com.example.weathertripplanner.domain.model.WorldCities
import com.example.weathertripplanner.testutil.FakeMapWeatherDao
import com.example.weathertripplanner.testutil.FakeWeatherApi
import com.example.weathertripplanner.testutil.MainDispatcherRule
import com.example.weathertripplanner.testutil.TestData
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Карта деректерін жүктеуді, топтауды және сақтауды тексереді. */
class MapRepositoryTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    /** Тест уақытты өзі алға жылжытады. */
    private class MovingClock(var time: Instant) : Clock() {
        override fun instant(): Instant = time
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId): Clock = this
    }

    private val clock = MovingClock(Instant.parse("2026-01-10T04:15:00Z"))
    private val api = FakeWeatherApi { TestData.forecastDto() }
    private val dao = FakeMapWeatherDao()

    private fun repository(cities: List<City> = WorldCities.all.map { it.city }) =
        MapRepository(api, dao, cities, mainDispatcherRule.dispatcher, clock)

    @Test
    fun `world is downloaded in batches and saved`() = runTest {
        val repository = repository()

        assertEquals(RefreshResult.Success, repository.refreshWorld())

        assertEquals(WorldCities.all.size, api.batchSizes.sum())
        assertTrue(api.batchSizes.all { it in 2..50 })
        val weather = repository.observeWeather().first()
        assertEquals(WorldCities.all.size, weather.size)
        assertEquals(-3.4, weather.getValue("paris").forecast.current.temperatureC, 0.0)
        assertEquals(clock.time, weather.getValue("paris").updatedAt)
    }

    @Test
    fun `fresh map is not downloaded again without the button`() = runTest {
        val repository = repository()
        repository.refreshWorld()
        val requests = api.batchSizes.size

        repository.refreshWorld()
        assertEquals(requests, api.batchSizes.size)

        repository.refreshWorld(force = true)
        assertEquals(requests * 2, api.batchSizes.size)

        clock.time += Duration.ofMinutes(61)
        repository.refreshWorld()
        assertEquals(requests * 3, api.batchSizes.size)
    }

    @Test
    fun `saved map stays when there is no internet`() = runTest {
        val repository = repository()
        repository.refreshWorld()
        clock.time += Duration.ofDays(3)
        api.batchAnswer = { throw IOException() }

        val result = repository.refreshWorld()

        assertEquals(RefreshResult.Failure(WeatherError.NO_INTERNET), result)
        assertEquals(WorldCities.all.size, repository.observeWeather().first().size)
    }

    @Test
    fun `one broken city does not hide the others`() = runTest {
        api.batchAnswer = { size ->
            List(size) { index -> TestData.forecastDto().takeIf { index > 0 } }
        }
        val repository = repository(listOf(TestData.almaty, TestData.tokyo))

        assertEquals(RefreshResult.Success, repository.refreshWorld())
        assertEquals(setOf("tokyo"), repository.observeWeather().first().keys)
    }

    @Test
    fun `answer with a wrong number of cities is not saved`() = runTest {
        api.batchAnswer = { listOf(TestData.forecastDto()) }
        val repository = repository(listOf(TestData.almaty, TestData.tokyo))

        val result = repository.refreshWorld()

        assertEquals(RefreshResult.Failure(WeatherError.INVALID_DATA), result)
        assertTrue(repository.observeWeather().first().isEmpty())
    }

    @Test
    fun `touched point is saved and removed after a day`() = runTest {
        val repository = repository(listOf(TestData.almaty, TestData.tokyo))
        val point = MapPoints.at(10.0, 20.0)

        assertEquals(RefreshResult.Success, repository.refreshPlace(point))
        // Бір жер үшін тізім емес, кәдімгі сұраныс жіберіледі.
        assertEquals(1, api.requestCount)
        assertTrue(point.id in repository.observeWeather().first())

        clock.time += Duration.ofDays(2)
        repository.refreshWorld()
        assertEquals(setOf("almaty", "tokyo"), repository.observeWeather().first().keys)
    }
}
