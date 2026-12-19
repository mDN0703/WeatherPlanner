package com.example.weathertripplanner.viewmodel

import androidx.compose.runtime.snapshots.Snapshot
import com.example.weathertripplanner.data.repository.CitySearchRepository
import com.example.weathertripplanner.data.repository.WeatherRepository
import com.example.weathertripplanner.domain.model.WeatherError
import com.example.weathertripplanner.testutil.FakeGeocodingApi
import com.example.weathertripplanner.testutil.FakeWeatherApi
import com.example.weathertripplanner.testutil.FakeWeatherDao
import com.example.weathertripplanner.testutil.MainDispatcherRule
import com.example.weathertripplanner.testutil.TestData
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Қала іздеу экранын тексереді: күту, қайталанбау, қате және қосылған қалалар. */
@OptIn(ExperimentalCoroutinesApi::class)
class CitySearchViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val geocodingApi = FakeGeocodingApi { TestData.citiesDto() }
    private val weatherRepository = WeatherRepository(
        api = FakeWeatherApi { TestData.forecastDto() },
        dao = FakeWeatherDao(),
        ioDispatcher = mainDispatcherRule.dispatcher,
    )

    private fun TestScope.openScreen(): CitySearchViewModel {
        val viewModel = CitySearchViewModel(
            weatherRepository = weatherRepository,
            citySearchRepository = CitySearchRepository(
                api = geocodingApi,
                ioDispatcher = mainDispatcherRule.dispatcher,
            ),
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()
        return viewModel
    }

    private fun CitySearchViewModel.type(text: String) {
        onQueryChange(text)
        // Нағыз қолданбада мұны Compose өзі жасайды: мәтіннің өзгергенін хабарлайды.
        Snapshot.sendApplyNotifications()
    }

    @Test
    fun `empty query shows all predefined cities without internet`() = runTest {
        val viewModel = openScreen()

        assertEquals(8, viewModel.uiState.value.items.size)
        assertTrue(geocodingApi.searchedNames.isEmpty())
    }

    @Test
    fun `fast typing sends only one request`() = runTest {
        val viewModel = openScreen()

        listOf("ал", "алм", "алма").forEach { text ->
            viewModel.type(text)
            runCurrent()
            advanceTimeBy(100)
        }
        assertTrue(viewModel.uiState.value.isSearching)
        advanceUntilIdle()

        assertEquals(listOf("алма"), geocodingApi.searchedNames)
        assertFalse(viewModel.uiState.value.isSearching)
        assertEquals(
            listOf("almaty", "geo-1514588"),
            viewModel.uiState.value.items.map { it.city.id },
        )
    }

    @Test
    fun `added city is marked as saved`() = runTest {
        val viewModel = openScreen()

        viewModel.addCity(TestData.almaty)
        advanceUntilIdle()

        val savedIds = viewModel.uiState.value.items.filter { it.isSaved }.map { it.city.id }
        assertEquals(listOf("almaty"), savedIds)

        viewModel.removeCity("almaty")
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.items.none { it.isSaved })
    }

    @Test
    fun `predefined cities stay visible when the search fails`() = runTest {
        geocodingApi.answer = { throw IOException() }
        val viewModel = openScreen()

        viewModel.type("токио")
        advanceUntilIdle()

        assertEquals(WeatherError.NO_INTERNET, viewModel.uiState.value.error)
        assertEquals(listOf("tokyo"), viewModel.uiState.value.items.map { it.city.id })
    }
}
