package com.example.weathertripplanner.viewmodel

import com.example.weathertripplanner.data.repository.WeatherRepository
import com.example.weathertripplanner.domain.model.WeatherError
import com.example.weathertripplanner.testutil.FakeWeatherApi
import com.example.weathertripplanner.testutil.FakeWeatherDao
import com.example.weathertripplanner.testutil.MainDispatcherRule
import com.example.weathertripplanner.testutil.TestData
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Басты экранның күйлері: Loading, Empty, Success, Offline. */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val api = FakeWeatherApi { TestData.forecastDto() }
    private val repository = WeatherRepository(
        api = api,
        dao = FakeWeatherDao(),
        ioDispatcher = mainDispatcherRule.dispatcher,
    )

    private fun TestScope.openScreen(): HomeViewModel {
        val viewModel = HomeViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        return viewModel
    }

    @Test
    fun `first state is Loading and an empty list becomes Empty`() = runTest {
        val viewModel = HomeViewModel(repository)
        assertEquals(HomeUiState.Loading, viewModel.uiState.value)

        val openedViewModel = openScreen()
        advanceUntilIdle()
        assertEquals(HomeUiState.Empty, openedViewModel.uiState.value)
        assertEquals(0, api.requestCount)
    }

    @Test
    fun `weather of saved cities is loaded when the app starts`() = runTest {
        repository.addCity(TestData.almaty)
        repository.addCity(TestData.tokyo)

        val viewModel = openScreen()
        advanceUntilIdle()

        val state = viewModel.uiState.value as HomeUiState.Success
        assertEquals(listOf(TestData.almaty, TestData.tokyo), state.cities.map { it.city })
        state.cities.forEach { assertNotNull(it.city.name, it.forecast) }
        assertEquals(2, api.requestCount)
    }

    @Test
    fun `only the new city is loaded when the user adds a city`() = runTest {
        repository.addCity(TestData.almaty)
        val viewModel = openScreen()
        advanceUntilIdle()

        repository.addCity(TestData.tokyo)
        advanceUntilIdle()

        val state = viewModel.uiState.value as HomeUiState.Success
        assertEquals(2, state.cities.size)
        assertNotNull(state.cities.last().forecast)
        assertEquals(2, api.requestCount)
    }

    @Test
    fun `failed refresh keeps the cities and shows Offline`() = runTest {
        repository.addCity(TestData.almaty)
        val viewModel = openScreen()
        advanceUntilIdle()

        api.answer = { throw IOException() }
        viewModel.refresh()
        advanceUntilIdle()

        val state = viewModel.uiState.value as HomeUiState.Offline
        assertEquals(WeatherError.NO_INTERNET, state.reason)
        assertNotNull(state.cities.single().forecast)
    }

    @Test
    fun `removed city disappears from the list`() = runTest {
        repository.addCity(TestData.almaty)
        val viewModel = openScreen()
        advanceUntilIdle()

        viewModel.removeCity(TestData.almaty.id)
        advanceUntilIdle()

        assertEquals(HomeUiState.Empty, viewModel.uiState.value)
        assertTrue(repository.refreshErrors.value.isEmpty())
    }
}
