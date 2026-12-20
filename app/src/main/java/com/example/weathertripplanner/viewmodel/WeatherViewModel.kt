package com.example.weathertripplanner.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.weathertripplanner.data.repository.OutfitRepository
import com.example.weathertripplanner.data.repository.WeatherRepository
import com.example.weathertripplanner.domain.logic.Outfit
import com.example.weathertripplanner.domain.model.CityWeather
import com.example.weathertripplanner.domain.model.WeatherError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Қаланың ауа райы экраны көрсете алатын барлық күй. */
sealed interface WeatherUiState {
    /** Сақталған ауа райы әлі жоқ, жүктеу жүріп жатыр. */
    data object Loading : WeatherUiState

    /** Жаңа ауа райы. */
    data class Success(val weather: CityWeather) : WeatherUiState

    /** Соңғы жаңарту сәтсіз болды, пайдаланушы бұрын сақталған ауа райын көреді. */
    data class Offline(val weather: CityWeather, val reason: WeatherError) : WeatherUiState

    /** Жаңарту сәтсіз болды және көрсететін сақталған ештеңе жоқ. */
    data class Error(val reason: WeatherError) : WeatherUiState
}

class WeatherViewModel(
    savedStateHandle: SavedStateHandle,
    private val weatherRepository: WeatherRepository,
    outfitRepository: OutfitRepository,
) : ViewModel() {

    /** "details/{cityId}" навигация мекенжайынан келеді. */
    private val cityId: String = checkNotNull(savedStateHandle[CITY_ID_KEY])

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    /** Room, қате немесе жүктеу белгісі өзгерсе, күй қайта есептеледі. */
    val uiState: StateFlow<WeatherUiState> = combine(
        weatherRepository.observeCityWeather(cityId),
        weatherRepository.refreshErrors,
        _isRefreshing,
    ) { weather, errors, isRefreshing ->
        createWeatherState(weather, errors[cityId], isRefreshing)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), WeatherUiState.Loading)

    /** Қазір не киген дұрыс. Ауа райы әлі жүктелмесе, null. */
    val outfit: StateFlow<Outfit?> = outfitRepository.observeOutfitNow(cityId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), null)

    init {
        // Сақталған ауа райы бірден көрсетіледі, сол уақытта жаңасын жүктейміз.
        refresh()
    }

    fun refresh() {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                weatherRepository.refreshCity(cityId)
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    companion object {
        const val CITY_ID_KEY = "cityId"
    }
}

private fun createWeatherState(
    weather: CityWeather?,
    error: WeatherError?,
    isRefreshing: Boolean,
): WeatherUiState {
    if (weather?.forecast != null) {
        return if (error == null) {
            WeatherUiState.Success(weather)
        } else {
            WeatherUiState.Offline(weather, error)
        }
    }
    return if (error != null && !isRefreshing) WeatherUiState.Error(error) else WeatherUiState.Loading
}
