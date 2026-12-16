package com.example.weathertripplanner.data.repository

import com.example.weathertripplanner.data.local.WeatherDao
import com.example.weathertripplanner.data.mapper.toCityWeather
import com.example.weathertripplanner.data.mapper.toCurrentEntity
import com.example.weathertripplanner.data.mapper.toDailyEntities
import com.example.weathertripplanner.data.mapper.toEntity
import com.example.weathertripplanner.data.mapper.toForecast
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

/** The result of one attempt to download new weather. */
sealed interface RefreshResult {
    data object Success : RefreshResult
    data class Failure(val error: WeatherError) : RefreshResult
}

/**
 * The single place where the app gets its data from.
 *
 * Offline-first rule:
 *  - the UI reads weather ONLY from Room (the observe... functions);
 *  - the internet is used ONLY to put new weather into Room (the refresh... functions).
 *
 * When Room changes, Flow tells the UI about it automatically.
 */
class WeatherRepository(
    private val api: WeatherApi,
    private val dao: WeatherDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: Clock = Clock.systemUTC(),
) {

    private val _refreshErrors = MutableStateFlow<Map<String, WeatherError>>(emptyMap())

    /**
     * Cities whose LAST update failed, and the reason. The key is a city id.
     * All screens use this to decide if they must show the "offline" message.
     */
    val refreshErrors: StateFlow<Map<String, WeatherError>> = _refreshErrors.asStateFlow()

    // ---------- Reading from the database ----------

    fun observeSavedCities(): Flow<List<CityWeather>> =
        dao.observeCitiesWithWeather()
            .map { rows -> rows.map { it.toCityWeather() } }
            .flowOn(ioDispatcher)

    /** Sends null if the city is not saved. */
    fun observeCityWeather(cityId: String): Flow<CityWeather?> =
        dao.observeCityWithWeather(cityId)
            .map { row -> row?.toCityWeather() }
            .flowOn(ioDispatcher)

    // ---------- Changing the list of cities ----------

    suspend fun addCity(city: City) = withContext(ioDispatcher) {
        dao.insertCity(city.toEntity(addedAt = clock.instant()))
    }

    /** Deletes the city. Its forecast is deleted by the database (CASCADE). */
    suspend fun removeCity(cityId: String) = withContext(ioDispatcher) {
        dao.deleteCity(cityId)
    }

    // ---------- Downloading new weather ----------

    /** Downloads the weather of one saved city. A problem is returned as [RefreshResult.Failure]. */
    suspend fun refreshCity(cityId: String): RefreshResult = withContext(ioDispatcher) {
        val result = try {
            downloadAndSave(cityId)
        } catch (e: CancellationException) {
            // The user closed the screen. This is not an error, coroutines need this exception.
            throw e
        } catch (e: Exception) {
            RefreshResult.Failure(e.toWeatherError())
        }
        rememberResult(cityId, result)
        result
    }

    /** Downloads the weather of several cities at the same time. The key of the map is a city id. */
    suspend fun refreshCities(cityIds: Collection<String>): Map<String, RefreshResult> =
        coroutineScope {
            cityIds
                .map { id -> async { id to refreshCity(id) } }
                .awaitAll()
                .toMap()
        }

    /** Used by the background worker. */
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
