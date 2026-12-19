package com.example.weathertripplanner.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.weathertripplanner.data.repository.CitySearchRepository
import com.example.weathertripplanner.data.repository.WeatherRepository
import com.example.weathertripplanner.domain.model.City
import com.example.weathertripplanner.domain.model.PredefinedCities
import com.example.weathertripplanner.domain.model.WeatherError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch

/** Қалалар тізіміндегі бір жол. */
data class CitySearchItem(val city: City, val isSaved: Boolean)

data class CitySearchUiState(
    val items: List<CitySearchItem> = emptyList(),
    /** Интернеттегі іздеу жүріп жатыр. */
    val isSearching: Boolean = false,
    /** Интернеттегі іздеу сәтсіз болса, оның себебі. */
    val error: WeatherError? = null,
)

class CitySearchViewModel(
    private val weatherRepository: WeatherRepository,
    private val citySearchRepository: CitySearchRepository,
) : ViewModel() {

    /**
     * Іздеу өрісіндегі мәтін. Мәтін өрістері үшін Google StateFlow емес, Compose күйін ұсынады:
     * пайдаланушы тез тергенде StateFlow сәл кешігуі мүмкін.
     */
    var query by mutableStateOf("")
        private set

    val uiState: StateFlow<CitySearchUiState> = combine(
        searchCities(snapshotFlow { query }),
        weatherRepository.observeSavedCities(),
    ) { search, savedCities ->
        val savedIds = savedCities.map { it.city.id }.toSet()
        CitySearchUiState(
            items = search.cities.map { CitySearchItem(it, isSaved = it.id in savedIds) },
            isSearching = search.isSearching,
            error = search.error,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT),
        CitySearchUiState(),
    )

    fun onQueryChange(text: String) {
        query = text
    }

    /** Қаланы тек сақтайды. HomeViewModel жаңа қаланы көріп, оның ауа райын өзі жүктейді. */
    fun addCity(city: City) {
        viewModelScope.launch { weatherRepository.addCity(city) }
    }

    fun removeCity(cityId: String) {
        viewModelScope.launch { weatherRepository.removeCity(cityId) }
    }

    /**
     * transformLatest: пайдаланушы жаңа әріп терсе, ескі іздеу тоқтатылады.
     * Әр әріп сайын интернетке сұраныс жібермеу үшін [TYPING_PAUSE] күтеміз.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun searchCities(queries: Flow<String>): Flow<SearchState> =
        queries.transformLatest { text ->
            val needsInternet = citySearchRepository.needsInternet(text)

            // Дайын тізімдегі қалалар бірден көрінеді.
            emit(SearchState(PredefinedCities.search(text), isSearching = needsInternet))

            if (needsInternet) {
                delay(TYPING_PAUSE)
                val result = citySearchRepository.search(text)
                emit(SearchState(result.cities, isSearching = false, error = result.error))
            }
        }

    private class SearchState(
        val cities: List<City>,
        val isSearching: Boolean,
        val error: WeatherError? = null,
    )

    private companion object {
        const val TYPING_PAUSE = 400L
    }
}
