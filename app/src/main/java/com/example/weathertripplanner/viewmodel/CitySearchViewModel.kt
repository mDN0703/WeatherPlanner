package com.example.weathertripplanner.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.weathertripplanner.data.repository.WeatherRepository
import com.example.weathertripplanner.domain.model.City
import com.example.weathertripplanner.domain.model.PredefinedCities
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** One row in the list of cities. */
data class CitySearchItem(val city: City, val isSaved: Boolean)

class CitySearchViewModel(private val weatherRepository: WeatherRepository) : ViewModel() {

    /**
     * Text in the search field. For text fields Google recommends Compose state
     * instead of StateFlow, because StateFlow can be a little late when the user types fast.
     */
    var query by mutableStateOf("")
        private set

    /** Null means that the saved cities are not loaded from the database yet. */
    val cities: StateFlow<List<CitySearchItem>?> = combine(
        snapshotFlow { query },
        weatherRepository.observeSavedCities(),
    ) { text, savedCities ->
        val savedIds = savedCities.map { it.city.id }.toSet()
        PredefinedCities.search(text).map { city ->
            CitySearchItem(city = city, isSaved = city.id in savedIds)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), null)

    fun onQueryChange(text: String) {
        query = text
    }

    /** Only saves the city. HomeViewModel sees the new city and downloads its weather. */
    fun addCity(city: City) {
        viewModelScope.launch { weatherRepository.addCity(city) }
    }

    fun removeCity(cityId: String) {
        viewModelScope.launch { weatherRepository.removeCity(cityId) }
    }
}
