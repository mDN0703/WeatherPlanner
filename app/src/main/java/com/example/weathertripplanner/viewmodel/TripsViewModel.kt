package com.example.weathertripplanner.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.weathertripplanner.data.repository.TripRepository
import com.example.weathertripplanner.domain.logic.TripAdvisor
import com.example.weathertripplanner.domain.logic.TripMove
import com.example.weathertripplanner.domain.model.DailyForecast
import com.example.weathertripplanner.domain.model.Trip
import com.example.weathertripplanner.domain.model.TripList
import com.example.weathertripplanner.domain.model.TripStatus
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Сапарлар тізіміндегі бір жол: сапар және ол туралы дайын кеңес. */
data class TripItem(
    val trip: Trip,
    val status: TripStatus,
    /** Болжам әлі шықпаса, null. */
    val bestDay: DailyForecast?,
    /** Сапар бітті: картада «Барып келдім» тізіміне жылжыту ұсынылады. */
    val suggestVisited: Boolean = false,
)

sealed interface TripsUiState {
    data object Loading : TripsUiState

    /** Ешбір тізімде сапар жоқ. */
    data object Empty : TripsUiState

    /** [trips] – [selectedTab] қойындысындағы сапарлар. Бұл қойынды бос болуы да мүмкін. */
    data class Success(
        val trips: List<TripItem>,
        val selectedTab: TripsTab = TripsTab.PLANNED,
        val counts: Map<TripsTab, Int> = emptyMap(),
    ) : TripsUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class TripsViewModel(
    private val tripRepository: TripRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {

    private val selectedTab = MutableStateFlow(TripsTab.PLANNED)

    /** Қойынды ауысқанда, алдыңғы тізімді тыңдау тоқтап, жаңасы басталады. */
    private val openedTab: Flow<OpenedTab> = selectedTab.flatMapLatest { tab ->
        val trips = when (val list = tab.list) {
            null -> tripRepository.observeFavorites()
            else -> tripRepository.observeTrips(list)
        }
        trips.map { OpenedTab(tab, it) }
    }

    private val counts: Flow<Map<TripsTab, Int>> = combine(
        tripRepository.observeListCounts(),
        tripRepository.observeFavorites(),
    ) { listCounts, favorites ->
        TripsTab.entries.associateWith { tab ->
            if (tab.list == null) favorites.size else listCounts[tab.list] ?: 0
        }
    }

    val uiState: StateFlow<TripsUiState> = combine(openedTab, counts, ::createTripsState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), TripsUiState.Loading)

    /** Күні келіп, өздігінен басқа тізімге ауысқан сапарлар. */
    val movedTrips: StateFlow<List<TripMove>> = tripRepository.movedTrips

    fun dismissMovedTrips() = tripRepository.dismissMovedTrips()

    fun selectTab(tab: TripsTab) {
        selectedTab.value = tab
    }

    fun moveTrip(tripId: Long, list: TripList) {
        viewModelScope.launch { tripRepository.moveTrip(tripId, list) }
    }

    fun setFavorite(tripId: Long, isFavorite: Boolean) {
        viewModelScope.launch { tripRepository.setFavorite(tripId, isFavorite) }
    }

    private fun createTripsState(opened: OpenedTab, counts: Map<TripsTab, Int>): TripsUiState {
        if (counts.values.all { it == 0 }) return TripsUiState.Empty

        val today = LocalDate.now(clock)
        val items = opened.trips.map { trip ->
            TripItem(
                trip = trip,
                status = trip.status(today),
                bestDay = TripAdvisor.bestDay(trip.forecastDays()),
                suggestVisited = trip.shouldSuggestVisited(today),
            )
        }
        // Аяқталған сапарлар тізімнің соңында тұрады.
        val (finished, active) = items.partition { it.status is TripStatus.Finished }
        return TripsUiState.Success(
            trips = active + finished,
            selectedTab = opened.tab,
            counts = counts,
        )
    }

    /** Қойынды мен оның сапарлары бірге жүреді, сондықтан экранда олар шатаспайды. */
    private data class OpenedTab(val tab: TripsTab, val trips: List<Trip>)
}
