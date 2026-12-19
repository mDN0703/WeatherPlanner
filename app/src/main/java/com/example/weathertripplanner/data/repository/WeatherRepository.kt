package com.example.weathertripplanner.data.repository

import com.example.weathertripplanner.data.local.WeatherDao
import com.example.weathertripplanner.data.mapper.toCityWeather
import com.example.weathertripplanner.data.mapper.toCurrentEntity
import com.example.weathertripplanner.data.mapper.toDailyEntities
import com.example.weathertripplanner.data.mapper.toEntity
import com.example.weathertripplanner.data.mapper.toForecast
import com.example.weathertripplanner.data.mapper.toHourlyEntities
import com.example.weathertripplanner.data.remote.WeatherApi
import com.example.weathertripplanner.data.remote.toWeatherError
import com.example.weathertripplanner.domain.model.City
import com.example.weathertripplanner.domain.model.CityWeather
import com.example.weathertripplanner.domain.model.WeatherError
import java.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

/** Жаңа ауа райын жүктеуге бір әрекеттің нәтижесі. */
sealed interface RefreshResult {
    data object Success : RefreshResult
    data class Failure(val error: WeatherError) : RefreshResult
}

/**
 * Қолданба қалалар мен ауа райын осы жерден ғана алады.
 *
 * Offline-first ережесі:
 *  - UI ауа райын ТЕК Room-нан оқиды (observe... функциялары);
 *  - интернет ТЕК Room-ға жаңа ауа райын жазу үшін керек (refresh... функциялары).
 *
 * Room өзгергенде, Flow бұл туралы UI-ға өзі хабарлайды.
 */
class WeatherRepository(
    private val api: WeatherApi,
    private val dao: WeatherDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: Clock = Clock.systemUTC(),
) {

    private val _refreshErrors = MutableStateFlow<Map<String, WeatherError>>(emptyMap())

    /**
     * СОҢҒЫ жаңартуы сәтсіз болған қалалар және оның себебі. Кілті – қаланың id-і.
     * Экрандар офлайн хабарламаны көрсету керек пе, соны осыдан біледі.
     */
    val refreshErrors: StateFlow<Map<String, WeatherError>> = _refreshErrors.asStateFlow()

    // ---------- Дерекқордан оқу ----------

    fun observeSavedCities(): Flow<List<CityWeather>> =
        dao.observeCitiesWithWeather()
            .map { rows -> rows.map { it.toCityWeather() } }
            .flowOn(ioDispatcher)

    /** Қала сақталмаған болса, null жібереді. */
    fun observeCityWeather(cityId: String): Flow<CityWeather?> =
        dao.observeCityWithWeather(cityId)
            .map { row -> row?.toCityWeather() }
            .flowOn(ioDispatcher)

    // ---------- Қалалар тізімін өзгерту ----------

    suspend fun addCity(city: City) = withContext(ioDispatcher) {
        dao.insertCity(city.toEntity(addedAt = clock.instant()))
    }

    /** Қаланы жояды. Оның болжамы мен сапарларын дерекқор өзі жояды (CASCADE). */
    suspend fun removeCity(cityId: String) = withContext(ioDispatcher) {
        dao.deleteCity(cityId)
    }

    // ---------- Жаңа ауа райын жүктеу ----------

    /** Сақталған бір қаланың ауа райын жүктейді. Қате болса, [RefreshResult.Failure] қайтарады. */
    suspend fun refreshCity(cityId: String): RefreshResult = withContext(ioDispatcher) {
        val result = try {
            downloadAndSave(cityId)
        } catch (e: CancellationException) {
            // Пайдаланушы экранды жапты. Бұл қате емес, корутинаға бұл exception керек.
            throw e
        } catch (e: Exception) {
            RefreshResult.Failure(e.toWeatherError())
        }
        rememberResult(cityId, result)
        result
    }

    /** Бірнеше қаланың ауа райын бір уақытта жүктейді. Нәтиженің кілті – қаланың id-і. */
    suspend fun refreshCities(cityIds: Collection<String>): Map<String, RefreshResult> =
        coroutineScope {
            cityIds
                .map { id -> async { id to refreshCity(id) } }
                .awaitAll()
                .toMap()
        }

    /** Мұны фондық worker қолданады. */
    suspend fun refreshAllCities(): Map<String, RefreshResult> {
        val cityIds = withContext(ioDispatcher) { dao.getCities().map { it.id } }
        return refreshCities(cityIds)
    }

    private suspend fun downloadAndSave(cityId: String): RefreshResult {
        val city = dao.getCity(cityId)
            ?: return RefreshResult.Failure(WeatherError.CITY_NOT_SAVED)

        val forecast = api.getForecast(city.latitude, city.longitude).toForecast()
        val saved = dao.replaceWeather(
            current = forecast.toCurrentEntity(cityId, updatedAt = clock.instant()),
            hours = forecast.toHourlyEntities(cityId),
            days = forecast.toDailyEntities(cityId),
        )
        return if (saved) {
            RefreshResult.Success
        } else {
            RefreshResult.Failure(WeatherError.CITY_NOT_SAVED)
        }
    }

    private fun rememberResult(cityId: String, result: RefreshResult) {
        _refreshErrors.update { errors ->
            when (result) {
                is RefreshResult.Success -> errors - cityId
                is RefreshResult.Failure -> errors + (cityId to result.error)
            }
        }
    }
}
