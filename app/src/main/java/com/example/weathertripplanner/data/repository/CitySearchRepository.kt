package com.example.weathertripplanner.data.repository

import com.example.weathertripplanner.data.mapper.toCities
import com.example.weathertripplanner.data.remote.GeocodingApi
import com.example.weathertripplanner.data.remote.toWeatherError
import com.example.weathertripplanner.domain.model.City
import com.example.weathertripplanner.domain.model.PredefinedCities
import com.example.weathertripplanner.domain.model.WeatherError
import com.example.weathertripplanner.domain.model.WorldCities
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** [error] null болмаса, интернеттегі іздеу сәтсіз болды және тізімде тек дайын қалалар бар. */
data class CitySearchResult(val cities: List<City>, val error: WeatherError? = null)

/**
 * Қалаларды алдымен қолданбаның ішіндегі тізімнен (дайын қалалар және карта қалалары),
 * содан кейін бүкіл әлемнен (Open-Meteo) іздейді.
 */
class CitySearchRepository(
    private val api: GeocodingApi,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {

    suspend fun search(query: String): CitySearchResult = withContext(ioDispatcher) {
        val local = searchOffline(query)
        if (!needsInternet(query)) return@withContext CitySearchResult(local)

        try {
            val found = api.searchCities(query.trim()).toCities().map { city ->
                // Дайын тізімде бар қаланы қайталамаймыз, соның өзін аламыз.
                WorldCities.all.find { it.city.isSamePlace(city) }?.city ?: city
            }
            CitySearchResult((local + found).distinctBy { it.id })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            CitySearchResult(local, e.toWeatherError())
        }
    }

    /** Интернетсіз табылатын қалалар: олар іздеу кезінде бірден көрінеді. */
    fun searchOffline(query: String): List<City> =
        (PredefinedCities.search(query) + WorldCities.search(query)).distinctBy { it.id }

    /** Сервис кемінде 2 әріп күтеді. */
    fun needsInternet(query: String): Boolean = query.trim().length >= MIN_QUERY_LENGTH

    private companion object {
        const val MIN_QUERY_LENGTH = 2
    }
}
