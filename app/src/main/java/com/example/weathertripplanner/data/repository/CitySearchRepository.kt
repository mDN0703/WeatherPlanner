package com.example.weathertripplanner.data.repository

import com.example.weathertripplanner.data.mapper.toCities
import com.example.weathertripplanner.data.remote.GeocodingApi
import com.example.weathertripplanner.data.remote.toWeatherError
import com.example.weathertripplanner.domain.model.City
import com.example.weathertripplanner.domain.model.PredefinedCities
import com.example.weathertripplanner.domain.model.WeatherError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** [error] null болмаса, интернеттегі іздеу сәтсіз болды және тізімде тек дайын қалалар бар. */
data class CitySearchResult(val cities: List<City>, val error: WeatherError? = null)

/** Қалаларды алдымен дайын тізімнен, содан кейін бүкіл әлемнен (Open-Meteo) іздейді. */
class CitySearchRepository(
    private val api: GeocodingApi,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {

    suspend fun search(query: String): CitySearchResult = withContext(ioDispatcher) {
        val local = PredefinedCities.search(query)
        if (!needsInternet(query)) return@withContext CitySearchResult(local)

        try {
            val found = api.searchCities(query.trim()).toCities().map { city ->
                // Дайын тізімде бар қаланы қайталамаймыз, соның өзін аламыз.
                PredefinedCities.all.find { it.isSamePlace(city) } ?: city
            }
            CitySearchResult((local + found).distinctBy { it.id })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            CitySearchResult(local, e.toWeatherError())
        }
    }

    /** Сервис кемінде 2 әріп күтеді. */
    fun needsInternet(query: String): Boolean = query.trim().length >= MIN_QUERY_LENGTH

    private companion object {
        const val MIN_QUERY_LENGTH = 2
    }
}
