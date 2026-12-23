package com.example.weathertripplanner.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.weathertripplanner.data.repository.CitySearchRepository
import com.example.weathertripplanner.data.repository.MapRepository
import com.example.weathertripplanner.data.repository.RefreshResult
import com.example.weathertripplanner.data.repository.WeatherRepository
import com.example.weathertripplanner.domain.logic.MapReading
import com.example.weathertripplanner.domain.logic.mapReading
import com.example.weathertripplanner.domain.model.City
import com.example.weathertripplanner.domain.model.CityWeather
import com.example.weathertripplanner.domain.model.Forecast
import com.example.weathertripplanner.domain.model.MapLayer
import com.example.weathertripplanner.domain.model.MapPoints
import com.example.weathertripplanner.domain.model.MapWeather
import com.example.weathertripplanner.domain.model.WeatherError
import com.example.weathertripplanner.domain.model.WorldCities
import java.time.Clock
import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Картадағы бір белгі. [rank] аз болған сайын белгі маңыздырақ: 0 – пайдаланушының өз қаласы. */
data class MapMarker(val city: City, val rank: Int, val reading: MapReading)

/** Картаның астында ашылған жер. */
data class SelectedPlace(
    val city: City,
    val forecast: Forecast?,
    val reading: MapReading?,
    /** Қала пайдаланушының тізімінде бар болса, оның сол жердегі id-і. */
    val savedCityId: String?,
    val error: WeatherError?,
) {
    /** Картадан басылған нүктенің аты жоқ, сондықтан оны тізімге қоспаймыз. */
    val canBeSaved: Boolean get() = !MapPoints.isPoint(city)
}

data class MapUiState(
    val markers: List<MapMarker> = emptyList(),
    val layer: MapLayer = MapLayer.TEMPERATURE,
    /** 0 – қазір, 1 – ертең... */
    val daysFromToday: Int = 0,
    val selected: SelectedPlace? = null,
    val warmest: MapMarker? = null,
    val coldest: MapMarker? = null,
    val isLoading: Boolean = true,
    val error: WeatherError? = null,
    /** Картаның деректері қашан жүктелген. */
    val updatedAt: Instant? = null,
)

/** Әлем картасы: қалалардың ауа райы, қабаттар, күндер және іздеу. */
class MapViewModel(
    private val mapRepository: MapRepository,
    private val weatherRepository: WeatherRepository,
    citySearchRepository: CitySearchRepository,
    private val clock: Clock = Clock.systemUTC(),
) : ViewModel() {

    private data class Choice(
        val layer: MapLayer = MapLayer.TEMPERATURE,
        val daysFromToday: Int = 0,
        val place: City? = null,
    )

    private data class Status(
        val isLoading: Boolean = false,
        val error: WeatherError? = null,
        val placeError: WeatherError? = null,
    )

    private val choice = MutableStateFlow(Choice())
    private val status = MutableStateFlow(Status(isLoading = true))

    /** Іздеу өрісіндегі мәтін. */
    var query by mutableStateOf("")
        private set

    val searchState: StateFlow<SearchState> =
        citySearchRepository.searchWhileTyping(snapshotFlow { query }).stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT),
            SearchState(emptyList(), isSearching = false),
        )

    val uiState: StateFlow<MapUiState> = combine(
        mapRepository.observeWeather(),
        weatherRepository.observeSavedCities(),
        choice,
        status,
        ::createState,
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), MapUiState())

    init {
        loadWorld(force = false)
    }

    /** Жаңарту батырмасы. */
    fun refresh() {
        if (!status.value.isLoading) loadWorld(force = true)
    }

    fun selectLayer(layer: MapLayer) {
        choice.update { it.copy(layer = layer) }
    }

    fun selectDay(daysFromToday: Int) {
        choice.update { it.copy(daysFromToday = daysFromToday) }
    }

    /** Белгі басылды немесе қала іздеуден таңдалды. */
    fun selectPlace(city: City) {
        query = ""
        choice.update { it.copy(place = city) }
        status.update { it.copy(placeError = null) }
        viewModelScope.launch {
            val result = mapRepository.refreshPlace(city)
            // Осы уақытта басқа жер таңдалса, ескі қате оған көрсетілмейді.
            if (result is RefreshResult.Failure && choice.value.place?.id == city.id) {
                status.update { it.copy(placeError = result.error) }
            }
        }
    }

    /** Қаласы жоқ жер басылды: сол нүктенің ауа райын көрсетеміз. */
    fun selectPoint(latitude: Double, longitude: Double) {
        selectPlace(MapPoints.at(latitude, longitude))
    }

    fun closePlace() {
        choice.update { it.copy(place = null) }
    }

    /** Картадағы қаланы басты экрандағы тізімге қосады. */
    fun saveSelectedCity() {
        val city = choice.value.place ?: return
        viewModelScope.launch { weatherRepository.addCity(city) }
    }

    fun onQueryChange(text: String) {
        query = text
    }

    private fun loadWorld(force: Boolean) {
        status.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            val result = mapRepository.refreshWorld(force)
            val error = (result as? RefreshResult.Failure)?.error
            status.update { it.copy(isLoading = false, error = error) }
        }
    }

    private fun createState(
        weather: Map<String, MapWeather>,
        saved: List<CityWeather>,
        choice: Choice,
        status: Status,
    ): MapUiState {
        val now = clock.instant()

        // Пайдаланушының қалалары бірінші тұрады, сондықтан олардың белгісі әрқашан көрінеді.
        val savedMarkers = saved.mapNotNull { (city, forecast, _) ->
            val reading = (forecast ?: weather[city.id]?.forecast)
                ?.mapReading(choice.daysFromToday, now)
            reading?.let { MapMarker(city, rank = 0, it) }
        }
        val worldMarkers = WorldCities.all
            .filter { place -> saved.none { it.city.isSamePlace(place.city) } }
            .mapNotNull { (city, rank) ->
                weather[city.id]?.forecast?.mapReading(choice.daysFromToday, now)
                    ?.let { MapMarker(city, rank, it) }
            }
        val markers = savedMarkers + worldMarkers

        return MapUiState(
            markers = markers,
            layer = choice.layer,
            daysFromToday = choice.daysFromToday,
            selected = choice.place?.let { city ->
                createSelectedPlace(city, weather, saved, choice.daysFromToday, now, status)
            },
            warmest = markers.maxByOrNull { it.reading.temperatureC },
            coldest = markers.minByOrNull { it.reading.temperatureC },
            isLoading = status.isLoading,
            error = status.error,
            updatedAt = WorldCities.all.mapNotNull { weather[it.city.id]?.updatedAt }.minOrNull(),
        )
    }

    private fun createSelectedPlace(
        city: City,
        weather: Map<String, MapWeather>,
        saved: List<CityWeather>,
        daysFromToday: Int,
        now: Instant,
        status: Status,
    ): SelectedPlace {
        val savedCity = saved.find { it.city.id == city.id || it.city.isSamePlace(city) }
        val forecast = weather[city.id]?.forecast ?: savedCity?.forecast
        return SelectedPlace(
            city = city,
            forecast = forecast,
            reading = forecast?.mapReading(daysFromToday, now),
            savedCityId = savedCity?.city?.id,
            error = status.placeError,
        )
    }
}
