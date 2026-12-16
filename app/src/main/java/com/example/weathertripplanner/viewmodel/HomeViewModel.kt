package com.example.weathertripplanner.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.weathertripplanner.data.repository.WeatherRepository
import com.example.weathertripplanner.domain.model.CityWeather
import com.example.weathertripplanner.domain.model.WeatherError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Everything that the Home screen can show. */
sealed interface HomeUiState {
    /** The database is not read yet. */
    data object Loading : HomeUiState

    /** The user has no saved cities. */
    data object Empty : HomeUiState

    /** Cities are shown and the last update worked. */
    data class Success(val cities: List<CityWeather>) : HomeUiState

    /** Saved weather is shown, because the last update failed. */
    data class Offline(val cities: List<CityWeather>, val reason: WeatherError) : HomeUiState
}

class HomeViewModel(private val weatherRepository: WeatherRepository) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        weatherRepository.observeSavedCities(),
        weatherRepository.refreshErrors,
    ) { cities, errors ->
        createHomeState(cities, errors)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), HomeUiState.Loading)

    /** Several updates can run at the same time, so we count them. */
    private val activeUpdates = MutableStateFlow(0)

    val isRefreshing: StateFlow<Boolean> = activeUpdates
        .map { it > 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), false)

    private var savedCityIds = emptySet<String>()

    init {
        updateNewCities()
    }

    /** The user pulled the list down or pressed the refresh button. */
    fun refresh() {
        if (activeUpdates.value > 0) return
        viewModelScope.launch { updateCities(savedCityIds) }
    }

    fun removeCity(cityId: String) {
        viewModelScope.launch { weatherRepository.removeCity(cityId) }
    }

    /**
     * Watches the list of saved cities and downloads weather for every city that appears in it.
     * When the app starts, all saved cities are "new", so all of them are updated.
     * When the user adds a city on another screen, only that city is updated.
     */
    private fun updateNewCities() {
        viewModelScope.launch {
            weatherRepository.observeSavedCities()
                .map { cities -> cities.map { it.city.id }.toSet() }
                .distinctUntilChanged()
                .collect { ids ->
                    val newIds = ids - savedCityIds
                    savedCityIds = ids
                    if (newIds.isNotEmpty()) launch { updateCities(newIds) }
                }
        }
    }

    private suspend fun updateCities(cityIds: Set<String>) {
        activeUpdates.update { it + 1 }
        try {
            weatherRepository.refreshCities(cityIds)
        } finally {
            activeUpdates.update { it - 1 }
        }
    }
}

private fun createHomeState(
    cities: List<CityWeather>,
    errors: Map<String, WeatherError>,
): HomeUiState {
    if (cities.isEmpty()) return HomeUiState.Empty
    val firstError = cities.firstNotNullOfOrNull { errors[it.city.id] }
    return if (firstError == null) {
        HomeUiState.Success(cities)
    } else {
        HomeUiState.Offline(cities, firstError)
    }
}

/**
 * How long (in milliseconds) a Flow keeps working after the screen disappears.
 * 5 seconds is enough for a screen rotation, so the data is not loaded again.
 */
internal const val STOP_TIMEOUT = 5_000L
