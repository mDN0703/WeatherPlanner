package com.example.weathertripplanner.viewmodel

import com.example.weathertripplanner.data.repository.CitySearchRepository
import com.example.weathertripplanner.domain.model.City
import com.example.weathertripplanner.domain.model.WeatherError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.transformLatest

/** Қала іздеудің қазіргі күйі. */
class SearchState(
    val cities: List<City>,
    val isSearching: Boolean,
    val error: WeatherError? = null,
)

/**
 * Пайдаланушы теріп жатқанда қала іздейді. «Қала қосу» экраны да, карта да осыны қолданады.
 *
 * transformLatest: пайдаланушы жаңа әріп терсе, ескі іздеу тоқтатылады.
 * Әр әріп сайын интернетке сұраныс жібермеу үшін [TYPING_PAUSE] күтеміз.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun CitySearchRepository.searchWhileTyping(queries: Flow<String>): Flow<SearchState> =
    queries.transformLatest { text ->
        val needsInternet = needsInternet(text)

        // Қолданбаның ішіндегі қалалар бірден көрінеді.
        emit(SearchState(searchOffline(text), isSearching = needsInternet))

        if (needsInternet) {
            delay(TYPING_PAUSE)
            val result = search(text)
            emit(SearchState(result.cities, isSearching = false, error = result.error))
        }
    }

private const val TYPING_PAUSE = 400L
