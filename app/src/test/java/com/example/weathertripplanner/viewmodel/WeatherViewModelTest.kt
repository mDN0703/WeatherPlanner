package com.example.weathertripplanner.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.example.weathertripplanner.data.repository.OutfitRepository
import com.example.weathertripplanner.data.repository.TripRepository
import com.example.weathertripplanner.data.repository.WeatherRepository
import com.example.weathertripplanner.domain.logic.ClothingItem
import com.example.weathertripplanner.domain.model.WeatherError
import com.example.weathertripplanner.testutil.FakeTripDao
import com.example.weathertripplanner.testutil.FakeWeatherApi
import com.example.weathertripplanner.testutil.FakeWeatherDao
import com.example.weathertripplanner.testutil.MainDispatcherRule
import com.example.weathertripplanner.testutil.TestData
import java.io.IOException
import java.net.UnknownHostException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Қаланың ауа райы экранының күйлері: Loading, Success, Error, Offline. */
@OptIn(ExperimentalCoroutinesApi::class)
class WeatherViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val almaty = TestData.almaty
    private val api = FakeWeatherApi { TestData.forecastDto() }
    private val weatherDao = FakeWeatherDao()
    private val repository = WeatherRepository(
        api = api,
        dao = weatherDao,
        ioDispatcher = mainDispatcherRule.dispatcher,
    )
    private val outfitRepository = OutfitRepository(
        weatherRepository = repository,
        tripRepository = TripRepository(FakeTripDao(weatherDao), mainDispatcherRule.dispatcher),
    )

    /** ViewModel жасап, «экранды ашады»: uiState біреу оны тыңдап тұрғанда ғана жұмыс істейді. */
    private fun TestScope.openScreen(cityId: String = almaty.id): WeatherViewModel {
        val viewModel = WeatherViewModel(
            savedStateHandle = SavedStateHandle(mapOf(WeatherViewModel.CITY_ID_KEY to cityId)),
            weatherRepository = repository,
            outfitRepository = outfitRepository,
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.outfit.collect {}
        }
        return viewModel
    }

    @Test
    fun `shows Loading until the first answer comes and then Success`() = runTest {
        repository.addCity(almaty)
        val answer = CompletableDeferred<Unit>()
        api.answer = {
            answer.await()
            TestData.forecastDto()
        }

        val viewModel = openScreen()
        advanceUntilIdle()
        assertEquals(WeatherUiState.Loading, viewModel.uiState.value)
        assertTrue(viewModel.isRefreshing.value)

        answer.complete(Unit)
        advanceUntilIdle()
        val state = viewModel.uiState.value as WeatherUiState.Success
        assertEquals(almaty, state.weather.city)
        assertEquals(7, state.weather.forecast!!.daily.size)
        assertFalse(viewModel.isRefreshing.value)
    }

    @Test
    fun `shows Error when the download fails and nothing is saved`() = runTest {
        repository.addCity(almaty)
        api.answer = { throw UnknownHostException() }

        val viewModel = openScreen()
        advanceUntilIdle()

        assertEquals(WeatherUiState.Error(WeatherError.NO_INTERNET), viewModel.uiState.value)
    }

    @Test
    fun `shows saved weather as Offline when the download fails`() = runTest {
        repository.addCity(almaty)
        repository.refreshCity(almaty.id)
        api.answer = { throw IOException("No connection") }

        val viewModel = openScreen()
        advanceUntilIdle()

        val state = viewModel.uiState.value as WeatherUiState.Offline
        assertEquals(WeatherError.NO_INTERNET, state.reason)
        assertEquals(7, state.weather.forecast!!.daily.size)
    }

    @Test
    fun `shows saved weather immediately while new weather is loading`() = runTest {
        repository.addCity(almaty)
        repository.refreshCity(almaty.id)
        api.answer = { CompletableDeferred<Nothing>().await() } // Ешқашан жауап бермейді.

        val viewModel = openScreen()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value is WeatherUiState.Success)
        assertTrue(viewModel.isRefreshing.value)
    }

    @Test
    fun `Try again button loads the weather after an error`() = runTest {
        repository.addCity(almaty)
        api.answer = { throw IOException() }
        val viewModel = openScreen()
        advanceUntilIdle()

        api.answer = { TestData.forecastDto() }
        viewModel.refresh()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value is WeatherUiState.Success)
        assertEquals(2, api.requestCount)
    }

    @Test
    fun `outfit appears together with the weather and stays offline`() = runTest {
        repository.addCity(almaty)
        api.answer = { throw IOException() }
        val viewModel = openScreen()
        advanceUntilIdle()
        assertNull(viewModel.outfit.value)

        api.answer = { TestData.forecastDto() }
        viewModel.refresh()
        advanceUntilIdle()
        assertTrue(ClothingItem.WINTER_BOOTS in viewModel.outfit.value!!.items)

        api.answer = { throw IOException() }
        viewModel.refresh()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value is WeatherUiState.Offline)
        assertTrue(ClothingItem.WINTER_BOOTS in viewModel.outfit.value!!.items)
    }

    @Test
    fun `a city that is not saved shows Error`() = runTest {
        val viewModel = openScreen(cityId = "unknown-city")
        advanceUntilIdle()

        assertEquals(WeatherUiState.Error(WeatherError.CITY_NOT_SAVED), viewModel.uiState.value)
    }
}
