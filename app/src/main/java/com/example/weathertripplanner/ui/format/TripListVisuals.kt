package com.example.weathertripplanner.ui.format

import androidx.annotation.StringRes
import com.example.weathertripplanner.R
import com.example.weathertripplanner.domain.model.TripList
import com.example.weathertripplanner.viewmodel.TripsTab

/* Сапар тізімдері мен қойындыларды мәтінге айналдырады. */

@get:StringRes
val TripList.labelRes: Int
    get() = when (this) {
        TripList.PLANNED -> R.string.trip_list_planned
        TripList.TRAVELLING -> R.string.trip_list_travelling
        TripList.VISITED -> R.string.trip_list_visited
        TripList.DREAM -> R.string.trip_list_dream
        TripList.POSTPONED -> R.string.trip_list_postponed
    }

@get:StringRes
val TripsTab.labelRes: Int
    get() = list?.labelRes ?: R.string.trip_list_favorites

@get:StringRes
val TripsTab.emptyTitleRes: Int
    get() = when (this) {
        TripsTab.PLANNED -> R.string.trips_planned_empty_title
        TripsTab.TRAVELLING -> R.string.trips_travelling_empty_title
        TripsTab.VISITED -> R.string.trips_visited_empty_title
        TripsTab.DREAM -> R.string.trips_dream_empty_title
        TripsTab.POSTPONED -> R.string.trips_postponed_empty_title
        TripsTab.FAVORITES -> R.string.trips_favorites_empty_title
    }

@get:StringRes
val TripsTab.emptyMessageRes: Int
    get() = when (this) {
        TripsTab.PLANNED -> R.string.trips_planned_empty_message
        TripsTab.TRAVELLING -> R.string.trips_travelling_empty_message
        TripsTab.VISITED -> R.string.trips_visited_empty_message
        TripsTab.DREAM -> R.string.trips_dream_empty_message
        TripsTab.POSTPONED -> R.string.trips_postponed_empty_message
        TripsTab.FAVORITES -> R.string.trips_favorites_empty_message
    }
