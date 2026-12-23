package com.example.weathertripplanner.viewmodel

import androidx.compose.runtime.snapshots.Snapshot
import com.example.weathertripplanner.data.repository.CitySearchRepository
import com.example.weathertripplanner.data.repository.MapRepository
import com.example.weathertripplanner.data.repository.WeatherRepository
import com.example.weathertripplanner.domain.model.MapLayer
import com.example.weathertripplanner.domain.model.WeatherError
import com.example.weathertripplanner.domain.model.WorldCities
import com.example.weathertripplanner.testutil.FakeGeocodingApi
import com.example.weathertripplanner.testutil.FakeMapWeatherDao
import com.example.weathertripplanner.testutil.FakeWeatherApi
import com.example.weathertripplanner.testutil.FakeWeatherDao
import com.example.weathertripplanner.testutil.MainDispatcherRule
import com.example.weathertripplanner.testutil.TestData
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Карта экранының күйін тексереді: белгілер, күндер, таңдалған жер, офлайн. */
@OptIn(ExperimentalCoroutinesApi::class)
class MapViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val clock = Clock.fixed(Instant.parse("2026-01-10T04:15:00Z"), ZoneOffset.UTC)
    private val api = FakeWeatherApi { TestData.forecastDto() }
    private val geocodingApi = FakeGeocodingApi { TestData.citiesDto() }
    private val weatherRepository = WeatherRepository(
        api = api,
        dao = FakeWeatherDao(),
        ioDispatcher = mainDispatcherRule.dispatcher,
        clock = clock,
    )
    private val paris = WorldCities.all.first { it.city.id == "paris" }.city

    private fun TestScope.openMap(): MapViewModel {
        val viewModel = MapViewModel(
            mapRepository = MapRepository(
                api = api,
                dao = FakeMapWeatherDao(),
                ioDispatcher = mainDispatcherRule.dispatcher,
                clock = clock,
            ),
            weatherRepository = weatherRepository,
            citySearchRepository = CitySearchRepository(
                api = geocodingApi,
                ioDispatcher = mainDispatcherRule.dispatcher,
            ),
            clock = clock,
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.searchState.collect {}
        }
        advanceUntilIdle()
        return viewModel
    }

    @Test
    fun `all world cities get a marker`() = runTest {
        val state = openMap().uiState.value

        assertEquals(WorldCities.all.size, state.markers.size)
        assertFalse(state.isLoading)
        assertNull(state.error)
        assertNotNull(state.updatedAt)
        assertNotNull(state.warmest)
    }

    @Test
    fun `day and layer are changed without a new download`() = runTest {
        val viewModel = openMap()
        val requests = api.batchSizes.size

        viewModel.selectDay(1)
        viewModel.selectLayer(MapLayer.WIND)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(MapLayer.WIND, state.layer)
        val tomorrow = TestData.forecastDto().daily!!.maxTemperatures!![1]!!
        assertEquals(tomorrow, state.markers.first().reading.temperatureC, 0.0)
        assertEquals(requests, api.batchSizes.size)
    }

    @Test
    fun `selected city can be added to the list`() = runTest {
        val viewModel = openMap()

        viewModel.selectPlace(paris)
        advanceUntilIdle()
        val selected = viewModel.uiState.value.selected!!
        assertNotNull(selected.reading)
        assertTrue(selected.canBeSaved)
        assertNull(selected.savedCityId)

        viewModel.saveSelectedCity()
        advanceUntilIdle()
        assertEquals("paris", viewModel.uiState.value.selected?.savedCityId)
        // Сақталған қала екі белгі емес, бір белгі болып, тізімнің басына шығады.
        val markers = viewModel.uiState.value.markers
        assertEquals("paris", markers.first().city.id)
        assertEquals(1, markers.count { it.city.id == "paris" })

        viewModel.closePlace()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.selected)
    }

    @Test
    fun `weather is shown for any touched place`() = runTest {
        val viewModel = openMap()

        viewModel.selectPoint(latitude = 0.04, longitude = -30.02)
        advanceUntilIdle()

        val selected = viewModel.uiState.value.selected!!
        assertNotNull(selected.reading)
        assertFalse(selected.canBeSaved)
    }

    @Test
    fun `offline map without saved data shows the reason`() = runTest {
        api.batchAnswer = { throw IOException() }
        api.answer = { throw IOException() }
        val viewModel = openMap()

        assertEquals(WeatherError.NO_INTERNET, viewModel.uiState.value.error)
        assertTrue(viewModel.uiState.value.markers.isEmpty())

        viewModel.selectPlace(paris)
        advanceUntilIdle()
        assertEquals(WeatherError.NO_INTERNET, viewModel.uiState.value.selected?.error)
    }

    @Test
    fun `search finds cities and is cleared after the choice`() = runTest {
        val viewModel = openMap()

        viewModel.onQueryChange("париж")
        Snapshot.sendApplyNotifications()
        advanceUntilIdle()
        assertTrue(paris in viewModel.searchState.value.cities)

        viewModel.selectPlace(paris)
        assertEquals("", viewModel.query)
    }
}
