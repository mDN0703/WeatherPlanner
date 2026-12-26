package com.example.weathertripplanner.data

import com.example.weathertripplanner.data.repository.CompareRepository
import com.example.weathertripplanner.data.repository.WeatherRepository
import com.example.weathertripplanner.domain.logic.CityComparisonResult
import com.example.weathertripplanner.domain.logic.ComparePeriod
import com.example.weathertripplanner.testutil.FakeWeatherApi
import com.example.weathertripplanner.testutil.FakeWeatherDao
import com.example.weathertripplanner.testutil.TestData
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Салыстыру сақталған ауа райынан алынатынын тексереді. «Бүгін» – 2026 жылғы 10 қаңтар, сенбі. */
@OptIn(ExperimentalCoroutinesApi::class)
class CompareRepositoryTest {

    private val almaty = TestData.almaty
    private val tokyo = TestData.tokyo
    private val dispatcher = UnconfinedTestDispatcher()
    private val api = FakeWeatherApi { TestData.forecastDto() }
    private val weather = WeatherRepository(api, FakeWeatherDao(), ioDispatcher = dispatcher)
    private val repository = CompareRepository(
        weatherRepository = weather,
        clock = Clock.fixed(Instant.parse("2026-01-10T06:00:00Z"), ZoneOffset.UTC),
    )

    @Test
    fun `cities move to the ranking after their weather is downloaded`() = runTest(dispatcher) {
        val results = mutableListOf<CityComparisonResult>()
        backgroundScope.launch { repository.observeComparison(ComparePeriod.TODAY).collect(results::add) }
        weather.addCity(almaty)
        weather.addCity(tokyo)
        assertEquals(listOf(almaty, tokyo), results.last().withoutForecast)

        weather.refreshCity(almaty.id)

        assertEquals(listOf(almaty), results.last().ranked.map { it.city })
        assertEquals(listOf(tokyo), results.last().withoutForecast)
    }

    @Test
    fun `every period uses its own days`() = runTest(dispatcher) {
        weather.addCity(almaty)
        weather.refreshCity(almaty.id)

        val dayCounts = ComparePeriod.entries.map { period ->
            repository.observeComparison(period).first().ranked.single().days.size
        }

        assertEquals(listOf(1, 2, 7), dayCounts)
    }

    @Test
    fun `comparison sends no requests and works offline`() = runTest(dispatcher) {
        weather.addCity(almaty)
        weather.refreshCity(almaty.id)
        api.answer = { throw IOException("offline") }

        val result = repository.observeComparison(ComparePeriod.WEEK).first()

        assertTrue(result.ranked.isNotEmpty())
        assertEquals(1, api.requestCount)
    }
}
