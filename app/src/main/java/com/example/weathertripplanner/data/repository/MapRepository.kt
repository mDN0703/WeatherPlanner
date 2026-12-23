package com.example.weathertripplanner.data.repository

import com.example.weathertripplanner.data.local.MapWeatherDao
import com.example.weathertripplanner.data.mapper.InvalidWeatherDataException
import com.example.weathertripplanner.data.mapper.toForecast
import com.example.weathertripplanner.data.mapper.toMapCurrentEntity
import com.example.weathertripplanner.data.mapper.toMapDailyEntities
import com.example.weathertripplanner.data.mapper.toMapWeather
import com.example.weathertripplanner.data.remote.ForecastResponseDto
import com.example.weathertripplanner.data.remote.WeatherApi
import com.example.weathertripplanner.data.remote.toWeatherError
import com.example.weathertripplanner.domain.model.City
import com.example.weathertripplanner.domain.model.Forecast
import com.example.weathertripplanner.domain.model.MapWeather
import com.example.weathertripplanner.domain.model.WorldCities
import java.time.Clock
import java.time.Duration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Ауа райы картасының деректері. Мұнда да сол offline-first ережесі:
 * экран тек Room-нан оқиды, ал интернет Room-ды ғана толтырады.
 */
class MapRepository(
    private val api: WeatherApi,
    private val dao: MapWeatherDao,
    private val cities: List<City> = WorldCities.all.map { it.city },
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: Clock = Clock.systemUTC(),
) {

    /** Кілті – жердің id-і. */
    fun observeWeather(): Flow<Map<String, MapWeather>> =
        dao.observePlaces()
            .map { rows -> rows.associate { it.current.placeId to it.toMapWeather() } }
            .flowOn(ioDispatcher)

    /**
     * Картадағы барлық қаланы жаңартады.
     *
     * Open-Meteo тегін, бірақ күніне 10 000 сұранысқа дейін. Сондықтан бір сағаттан жаңа деректі
     * қайта жүктемейміз. Жаңарту батырмасы басылса, [force] = true болады.
     */
    suspend fun refreshWorld(force: Boolean = false): RefreshResult = runRefresh {
        if (!force && isFresh(cities)) return@runRefresh
        cities.chunked(BATCH_SIZE).forEach { downloadAndSave(it) }
        dao.deleteOlderThan(clock.instant().minus(KEEP_POINTS).toEpochMilli())
    }

    /** Іздеуден табылған немесе картадан басылған бір жер. */
    suspend fun refreshPlace(place: City): RefreshResult = runRefresh {
        if (!isFresh(listOf(place))) downloadAndSave(listOf(place))
    }

    private suspend fun isFresh(places: List<City>): Boolean {
        val time = clock.instant().minus(FRESH_TIME).toEpochMilli()
        return dao.countUpdatedSince(time, places.map { it.id }) == places.size
    }

    private suspend fun runRefresh(block: suspend () -> Unit): RefreshResult =
        withContext(ioDispatcher) {
            try {
                block()
                RefreshResult.Success
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                RefreshResult.Failure(e.toWeatherError())
            }
        }

    private suspend fun downloadAndSave(places: List<City>) {
        val answers = download(places)
        if (answers.size != places.size) {
            throw InvalidWeatherDataException("Expected ${places.size} places, got ${answers.size}")
        }
        // Бір қаланың дерегі бұзылса, қалған қалаларды бәрібір көрсетеміз.
        val forecasts = places.zip(answers).mapNotNull { (place, answer) ->
            answer?.toForecastOrNull()?.let { place.id to it }
        }
        if (forecasts.isEmpty()) throw InvalidWeatherDataException("No usable forecasts")

        val updatedAt = clock.instant()
        dao.replacePlaces(
            places = forecasts.map { (id, forecast) -> forecast.toMapCurrentEntity(id, updatedAt) },
            days = forecasts.flatMap { (id, forecast) -> forecast.toMapDailyEntities(id) },
        )
    }

    private suspend fun download(places: List<City>): List<ForecastResponseDto?> {
        val single = places.singleOrNull()
        if (single != null) return listOf(api.getForecast(single.latitude, single.longitude))
        return api.getForecasts(
            latitudes = places.joinToString(",") { it.latitude.toString() },
            longitudes = places.joinToString(",") { it.longitude.toString() },
        )
    }

    private fun ForecastResponseDto.toForecastOrNull(): Forecast? =
        try {
            toForecast()
        } catch (_: InvalidWeatherDataException) {
            null
        }

    private companion object {
        /** Мекенжай тым ұзын болмауы үшін қалаларды топ-топқа бөлеміз. */
        const val BATCH_SIZE = 50
        val FRESH_TIME: Duration = Duration.ofHours(1)
        val KEEP_POINTS: Duration = Duration.ofDays(1)
    }
}
