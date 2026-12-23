package com.example.weathertripplanner.data.repository

import com.example.weathertripplanner.domain.logic.AssistantContext
import com.example.weathertripplanner.domain.logic.LocalAnswer
import com.example.weathertripplanner.domain.logic.LocalAssistant
import com.example.weathertripplanner.domain.model.City
import java.time.Clock
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Көмекшіге керек деректерді жинайды: сақталған қалалар, олардың болжамы және сапарлар.
 *
 * Интернетке сұраныс жіберілмейді: жауап телефонда сақталған деректен шығады.
 */
class AssistantRepository(
    private val weatherRepository: WeatherRepository,
    private val tripRepository: TripRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {

    /** Чаттың үстінде көрсетілетін қалалар. */
    fun observeCities(): Flow<List<City>> =
        weatherRepository.observeSavedCities()
            .map { saved -> saved.map { it.city } }
            .distinctUntilChanged()

    /**
     * Сұраққа жауап береді. [selectedCityId] – чатта таңдалған қала.
     * Сұрақты талдау біраз уақыт алады, сондықтан ол негізгі ағында жүрмейді.
     */
    suspend fun answer(question: String, selectedCityId: String?): LocalAnswer {
        val context = AssistantContext(
            cities = weatherRepository.observeSavedCities().first(),
            trips = tripRepository.observeTrips().first(),
            selectedCityId = selectedCityId,
            now = clock.instant(),
            zone = clock.zone,
        )
        return withContext(dispatcher) { LocalAssistant.answer(question, context) }
    }
}
