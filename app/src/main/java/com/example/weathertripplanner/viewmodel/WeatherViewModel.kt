package com.example.weathertripplanner.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.weathertripplanner.data.repository.WeatherRepository
import com.example.weathertripplanner.domain.model.CityWeather
import com.example.weathertripplanner.domain.model.WeatherError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Everything that the weather details screen can show. */
sealed interface WeatherUiState {
    /** There is no saved weather yet and the download is running. */
    data object Loading : WeatherUiState

    /** Fresh weather. */
    data class Success(val weather: CityWeather) : WeatherUiState

    /** The last update failed, so the user sees the weather saved earlier. */
    data class Offline(val weather: CityWeather, val reason: WeatherError) : WeatherUiState

    /** The update failed and there is nothing saved to show. */
    data class Error(val reason: WeatherError) : WeatherUiState
}

class WeatherViewModel(
    savedStateHandle: SavedStateHandle,
    private val weatherRepository: WeatherRepository,
) : ViewModel() {

    /** Comes from the navigation route "details/{cityId}". */
    private val cityId: String = checkNotNull(savedStateHandle[CITY_ID_KEY])

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    /** The state is calculated again when Room, the error or the loading flag changes. */
    val uiState: StateFlow<WeatherUiState> = combine(
        weatherRepository.observeCityWeather(cityId),
        weatherRepository.refreshErrors,
        _isRefreshing,
    ) { weather, errors, isRefreshing ->
        createWeatherState(weather, errors[cityId], isRefreshing)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), WeatherUiState.Loading)

    init {
        // Saved weather is shown immediately, and at the same time we download new weather.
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
