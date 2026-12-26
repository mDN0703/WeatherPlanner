package com.example.weathertripplanner.viewmodel

import com.example.weathertripplanner.data.repository.CompareRepository
import com.example.weathertripplanner.data.repository.WeatherRepository
import com.example.weathertripplanner.domain.logic.ComparePeriod
import com.example.weathertripplanner.testutil.FakeWeatherApi
import com.example.weathertripplanner.testutil.FakeWeatherDao
import com.example.weathertripplanner.testutil.MainDispatcherRule
import com.example.weathertripplanner.testutil.TestData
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Салыстыру экранының күйлері. «Бүгін» – 2026 жылғы 10 қаңтар, сенбі. */
@OptIn(ExperimentalCoroutinesApi::class)
class CompareViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val weather = WeatherRepository(
        api = FakeWeatherApi { TestData.forecastDto() },
        dao = FakeWeatherDao(),
        ioDispatcher = mainDispatcherRule.dispatcher,
    )
    private val repository = CompareRepository(
        weatherRepository = weather,
        clock = Clock.fixed(Instant.parse("2026-01-10T06:00:00Z"), ZoneOffset.UTC),
    )

    private fun TestScope.openScreen(): CompareViewModel {
        val viewModel = CompareViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        return viewModel
    }

    @Test
    fun `screen starts with loading and today`() = runTest {
        val state = CompareViewModel(repository).uiState.value

        assertEquals(ComparePeriod.TODAY, state.period)
        assertNull(state.result)
        assertTrue(state.winners.isEmpty())
    }

    @Test
    fun `another period changes the compared days`() = runTest {
        weather.addCity(TestData.almaty)
        weather.refreshCity(TestData.almaty.id)
        val viewModel = openScreen()
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.winners.single().days.size)

        viewModel.selectPeriod(ComparePeriod.WEEKEND)
        advanceUntilIdle()

        assertEquals(ComparePeriod.WEEKEND, viewModel.uiState.value.period)
        assertEquals(2, viewModel.uiState.value.winners.single().days.size)
    }

    @Test
    fun `cities with the same score win together`() = runTest {
        listOf(TestData.almaty, TestData.tokyo).forEach {
            weather.addCity(it)
            weather.refreshCity(it.id)
        }

        val viewModel = openScreen()
        advanceUntilIdle()

        assertEquals(
            listOf(TestData.almaty, TestData.tokyo),
            viewModel.uiState.value.winners.map { it.city },
        )
    }
}
