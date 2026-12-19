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

/** Басты экран көрсете алатын барлық күй. */
sealed interface HomeUiState {
    /** Дерекқор әлі оқылған жоқ. */
    data object Loading : HomeUiState

    /** Пайдаланушы әлі қала сақтамаған. */
    data object Empty : HomeUiState

    /** Қалалар көрсетілді, соңғы жаңарту сәтті болды. */
    data class Success(val cities: List<CityWeather>) : HomeUiState

    /** Соңғы жаңарту сәтсіз болды, сондықтан сақталған ауа райы көрсетіледі. */
    data class Offline(val cities: List<CityWeather>, val reason: WeatherError) : HomeUiState
}

class HomeViewModel(private val weatherRepository: WeatherRepository) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        weatherRepository.observeSavedCities(),
        weatherRepository.refreshErrors,
    ) { cities, errors ->
        createHomeState(cities, errors)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), HomeUiState.Loading)

    /** Бірнеше жаңарту қатар жүруі мүмкін, сондықтан оларды санаймыз. */
    private val activeUpdates = MutableStateFlow(0)

    val isRefreshing: StateFlow<Boolean> = activeUpdates
        .map { it > 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), false)

    private var savedCityIds = emptySet<String>()

    init {
        updateNewCities()
    }

    /** Пайдаланушы тізімді төмен тартты немесе жаңарту батырмасын басты. */
    fun refresh() {
        if (activeUpdates.value > 0) return
        viewModelScope.launch { updateCities(savedCityIds) }
    }

    fun removeCity(cityId: String) {
        viewModelScope.launch { weatherRepository.removeCity(cityId) }
    }

    /**
     * Сақталған қалалар тізімін бақылап, жаңадан пайда болған әр қаланың ауа райын жүктейді.
     * Қолданба ашылғанда барлық қала «жаңа», сондықтан бәрі жаңарады.
     * Пайдаланушы басқа экранда қала қосса, тек сол қала жаңарады.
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
 * Экран жабылғаннан кейін Flow қанша миллисекунд жұмыс істей береді.
 * Экранды бұруға 5 секунд жеткілікті, сондықтан дерек қайта жүктелмейді.
 */
internal const val STOP_TIMEOUT = 5_000L
