package com.example.weathertripplanner.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.weathertripplanner.data.repository.TripRepository
import com.example.weathertripplanner.domain.logic.TripAdvisor
import com.example.weathertripplanner.domain.model.DailyForecast
import com.example.weathertripplanner.domain.model.Trip
import com.example.weathertripplanner.domain.model.TripStatus
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Сапарлар тізіміндегі бір жол: сапар және ол туралы дайын кеңес. */
data class TripItem(
    val trip: Trip,
    val status: TripStatus,
    /** Болжам әлі шықпаса, null. */
    val bestDay: DailyForecast?,
)

sealed interface TripsUiState {
    data object Loading : TripsUiState
    data object Empty : TripsUiState
    data class Success(val trips: List<TripItem>) : TripsUiState
}

class TripsViewModel(
    tripRepository: TripRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {

    val uiState: StateFlow<TripsUiState> = tripRepository.observeTrips()
        .map(::createTripsState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), TripsUiState.Loading)

    private fun createTripsState(trips: List<Trip>): TripsUiState {
        if (trips.isEmpty()) return TripsUiState.Empty

        val today = LocalDate.now(clock)
        val items = trips.map { trip ->
            TripItem(
                trip = trip,
                status = trip.status(today),
                bestDay = TripAdvisor.bestDay(trip.forecastDays()),
            )
        }
        // Аяқталған сапарлар тізімнің соңында тұрады.
        val (finished, active) = items.partition { it.status is TripStatus.Finished }
        return TripsUiState.Success(active + finished)
    }
}
