package com.example.weathertripplanner.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.weathertripplanner.data.repository.TripRepository
import com.example.weathertripplanner.data.repository.WeatherRepository
import com.example.weathertripplanner.domain.model.City
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TripEditUiState(
    /** Сапарды тек сақталған қалаларға жоспарлауға болады. Null – тізім әлі оқылған жоқ. */
    val cities: List<City>? = null,
    val selectedCityId: String? = null,
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    val note: String = "",
    /** Сапар сақталды, экранды жабуға болады. */
    val isSaved: Boolean = false,
) {
    val canSave: Boolean
        get() = selectedCityId != null && startDate != null && endDate != null && !isSaved
}

class TripEditViewModel(
    savedStateHandle: SavedStateHandle,
    private val weatherRepository: WeatherRepository,
    private val tripRepository: TripRepository,
) : ViewModel() {

    /** Экран қаланың ауа райынан ашылса, сол қала бірден таңдалып тұрады. */
    private val _uiState = MutableStateFlow(
        TripEditUiState(selectedCityId = savedStateHandle[CITY_ID_KEY]),
    )
    val uiState: StateFlow<TripEditUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            weatherRepository.observeSavedCities().collect { saved ->
                val cities = saved.map { it.city }
                _uiState.update { state ->
                    state.copy(
                        cities = cities,
                        // Бір ғана қала болса, оны бірден таңдаймыз.
                        selectedCityId = state.selectedCityId ?: cities.singleOrNull()?.id,
                    )
                }
            }
        }
    }

    fun selectCity(cityId: String) {
        _uiState.update { it.copy(selectedCityId = cityId) }
    }

    fun setDates(startDate: LocalDate, endDate: LocalDate) {
        _uiState.update { it.copy(startDate = startDate, endDate = endDate) }
    }

    fun setNote(text: String) {
        _uiState.update { it.copy(note = text.take(MAX_NOTE_LENGTH)) }
    }

    fun save() {
        val state = _uiState.value
        if (!state.canSave) return
        val cityId = state.selectedCityId ?: return
        val startDate = state.startDate ?: return
        val endDate = state.endDate ?: return

        viewModelScope.launch {
            tripRepository.addTrip(cityId, startDate, endDate, state.note)
            _uiState.update { it.copy(isSaved = true) }
        }
    }

    companion object {
        const val CITY_ID_KEY = "cityId"
        private const val MAX_NOTE_LENGTH = 200
    }
}
