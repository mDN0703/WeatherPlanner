package com.example.weathertripplanner.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.weathertripplanner.data.repository.OutfitRepository
import com.example.weathertripplanner.data.repository.PackingRepository
import com.example.weathertripplanner.data.repository.TripRepository
import com.example.weathertripplanner.data.repository.WeatherRepository
import com.example.weathertripplanner.domain.logic.BodyPart
import com.example.weathertripplanner.domain.logic.ClothingItem
import com.example.weathertripplanner.domain.logic.DayRating
import com.example.weathertripplanner.domain.logic.PackingChecklist
import com.example.weathertripplanner.domain.logic.PackingEntry
import com.example.weathertripplanner.domain.logic.TripAdvisor
import com.example.weathertripplanner.domain.model.DailyForecast
import com.example.weathertripplanner.domain.model.Trip
import com.example.weathertripplanner.domain.model.WeatherError
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Сапардың бір күні және оның бағасы. */
data class TripDay(val forecast: DailyForecast, val rating: DayRating)

sealed interface TripDetailsUiState {
    data object Loading : TripDetailsUiState

    data class Success(
        val trip: Trip,
        /** Болжам әлі шықпаса, тізімдер бос, ал [bestDay] null болады. */
        val days: List<TripDay>,
        val bestDay: DailyForecast?,
        /** Бастан аяққа дейінгі киім. Қосымша заттар [checklist] ішінде. */
        val clothes: List<ClothingItem>,
        /** Сөмкеге салынатын заттар. Болжам шықпаса, мұнда тек пайдаланушының өз заттары тұрады. */
        val checklist: PackingChecklist,
        /** Соңғы жаңарту сәтсіз болса, оның себебі. */
        val offlineReason: WeatherError?,
    ) : TripDetailsUiState

    /** Сапар жойылды. */
    data object NotFound : TripDetailsUiState
}

class TripDetailsViewModel(
    savedStateHandle: SavedStateHandle,
    private val tripRepository: TripRepository,
    private val weatherRepository: WeatherRepository,
    outfitRepository: OutfitRepository,
    private val packingRepository: PackingRepository,
) : ViewModel() {

    private val tripId: Long = checkNotNull(savedStateHandle[TRIP_ID_KEY])

    val uiState: StateFlow<TripDetailsUiState> = combine(
        tripRepository.observeTrip(tripId),
        weatherRepository.refreshErrors,
        outfitRepository.observeTripClothes(tripId),
        packingRepository.observeChecklist(tripId),
    ) { trip, errors, clothes, checklist ->
        if (trip == null) {
            TripDetailsUiState.NotFound
        } else {
            createTripState(trip, clothes, checklist, errors[trip.destination.city.id])
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT),
        TripDetailsUiState.Loading,
    )

    init {
        // Сапар ашылғанда баратын қаланың ауа райын жаңартамыз.
        viewModelScope.launch {
            val trip = tripRepository.observeTrip(tripId).first()
            if (trip != null) weatherRepository.refreshCity(trip.destination.city.id)
        }
    }

    /** Жойылғаннан кейін Flow null жібереді, күй NotFound болады және экран өзі жабылады. */
    fun removeTrip() {
        viewModelScope.launch { tripRepository.removeTrip(tripId) }
    }

    fun setPacked(entry: PackingEntry, isPacked: Boolean) {
        viewModelScope.launch { packingRepository.setPacked(tripId, entry, isPacked) }
    }

    fun addPackingItem(name: String) {
        viewModelScope.launch { packingRepository.addOwnItem(tripId, name) }
    }

    fun removePackingItem(itemId: Long) {
        viewModelScope.launch { packingRepository.removeOwnItem(itemId) }
    }

    companion object {
        const val TRIP_ID_KEY = "tripId"
    }
}

private fun createTripState(
    trip: Trip,
    clothes: List<ClothingItem>,
    checklist: PackingChecklist,
    error: WeatherError?,
): TripDetailsUiState.Success {
    val days = trip.forecastDays()
    return TripDetailsUiState.Success(
        trip = trip,
        days = days.map { TripDay(it, TripAdvisor.rate(it)) },
        bestDay = TripAdvisor.bestDay(days),
        // Қолшатыр сияқты заттар «Сөмкеге не салу керек» бөлімінде тұр, оларды екі рет көрсетпейміз.
        clothes = clothes.filter { it.bodyPart != BodyPart.EXTRA },
        checklist = checklist,
        offlineReason = error,
    )
}
