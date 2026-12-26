package com.example.weathertripplanner.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.weathertripplanner.data.repository.CompareRepository
import com.example.weathertripplanner.domain.logic.CityComparisonResult
import com.example.weathertripplanner.domain.logic.CityRank
import com.example.weathertripplanner.domain.logic.ComparePeriod
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** [result] null болса, дерекқор әлі оқылған жоқ. */
data class CompareUiState(
    val period: ComparePeriod = ComparePeriod.TODAY,
    val result: CityComparisonResult? = null,
) {
    /** Ұпайы ең жоғары қала. Ұпай тең болса, бірнеше қала болады. */
    val winners: List<CityRank>
        get() {
            val ranked = result?.ranked.orEmpty()
            return ranked.filter { it.score == ranked.first().score }
        }
}

/** Қалаларды салыстыру экраны: кезең таңдалады, нәтижені CompareRepository береді. */
class CompareViewModel(private val compareRepository: CompareRepository) : ViewModel() {

    private val period = MutableStateFlow(ComparePeriod.TODAY)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<CompareUiState> = period
        .flatMapLatest { period ->
            compareRepository.observeComparison(period).map { CompareUiState(period, it) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), CompareUiState())

    fun selectPeriod(newPeriod: ComparePeriod) {
        period.value = newPeriod
    }
}
