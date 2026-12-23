package com.example.weathertripplanner.viewmodel

import com.example.weathertripplanner.data.repository.AssistantRepository
import com.example.weathertripplanner.data.repository.TripRepository
import com.example.weathertripplanner.data.repository.WeatherRepository
import com.example.weathertripplanner.domain.logic.LocalAnswer
import com.example.weathertripplanner.testutil.FakeTripDao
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Көмекшінің чатын тексереді. «Бүгін» – 2026 жылғы 10 қаңтар. */
@OptIn(ExperimentalCoroutinesApi::class)
class AssistantViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val weatherDao = FakeWeatherDao()
    private val weatherRepository = WeatherRepository(
        api = FakeWeatherApi { TestData.forecastDto() },
        dao = weatherDao,
        ioDispatcher = mainDispatcherRule.dispatcher,
    )

    private suspend fun TestScope.openChat(): AssistantViewModel {
        weatherRepository.addCity(TestData.almaty)
        weatherRepository.addCity(TestData.tokyo)
        weatherRepository.refreshCity(TestData.almaty.id)
        val viewModel = AssistantViewModel(
            AssistantRepository(
                weatherRepository = weatherRepository,
                tripRepository = TripRepository(FakeTripDao(weatherDao), mainDispatcherRule.dispatcher),
                clock = Clock.fixed(Instant.parse("2026-01-10T04:15:00Z"), ZoneOffset.UTC),
                dispatcher = mainDispatcherRule.dispatcher,
            ),
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()
        return viewModel
    }

    @Test
    fun `question and answer appear in the chat`() = runTest {
        val viewModel = openChat()
        assertEquals("almaty", viewModel.uiState.value.selectedCityId)

        viewModel.send("  Бүгін не киемін?  ")
        advanceUntilIdle()

        val (question, answer) = viewModel.uiState.value.messages
        assertEquals("Бүгін не киемін?", (question as ChatMessage.User).text)
        assertTrue((answer as ChatMessage.Answer).answer is LocalAnswer.Clothes)
        assertFalse(viewModel.uiState.value.isThinking)
    }

    @Test
    fun `selected city is used when the question names no city`() = runTest {
        val viewModel = openChat()

        viewModel.selectCity("tokyo")
        viewModel.send("Бүгін не киемін?")
        advanceUntilIdle()

        assertEquals("tokyo", viewModel.uiState.value.selectedCityId)
        // Токионың болжамы әлі жүктелмеген.
        val answer = viewModel.uiState.value.messages.last() as ChatMessage.Answer
        assertEquals(LocalAnswer.NoForecast(TestData.tokyo), answer.answer)
    }

    @Test
    fun `empty question is not sent and the chat can be cleared`() = runTest {
        val viewModel = openChat()

        viewModel.send("   ")
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.messages.isEmpty())

        viewModel.send("Сәлем!")
        advanceUntilIdle()
        val answer = viewModel.uiState.value.messages.last() as ChatMessage.Answer
        assertEquals(LocalAnswer.Help, answer.answer)

        viewModel.clearChat()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.messages.isEmpty())
    }

    @Test
    fun `removed city is replaced by the first one`() = runTest {
        val viewModel = openChat()
        viewModel.selectCity("tokyo")

        weatherRepository.removeCity("tokyo")
        advanceUntilIdle()

        assertEquals(listOf("almaty"), viewModel.uiState.value.cities.map { it.id })
        assertEquals("almaty", viewModel.uiState.value.selectedCityId)
    }
}
