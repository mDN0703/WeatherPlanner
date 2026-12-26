package com.example.weathertripplanner.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.weathertripplanner.R
import com.example.weathertripplanner.viewmodel.TripDetailsViewModel
import com.example.weathertripplanner.viewmodel.TripEditViewModel
import com.example.weathertripplanner.viewmodel.WeatherViewModel

/** Экрандардың мекенжайлары, сайттағы беттердің мекенжайы сияқты. */
object Routes {
    const val CITIES = "cities"
    const val MAP = "map"
    const val TRIPS = "trips"
    const val ASSISTANT = "assistant"
    const val SETTINGS = "settings"

    const val SEARCH = "search"
    const val COMPARE = "compare"
    const val WEATHER = "weather/{${WeatherViewModel.CITY_ID_KEY}}"
    const val TRIP = "trip/{${TripDetailsViewModel.TRIP_ID_KEY}}"

    /** "?" белгісінен кейінгі параметр міндетті емес. */
    const val TRIP_EDIT =
        "trip-edit?${TripEditViewModel.CITY_ID_KEY}={${TripEditViewModel.CITY_ID_KEY}}"

    fun weather(cityId: String) = "weather/$cityId"

    fun trip(tripId: Long) = "trip/$tripId"

    fun newTrip(cityId: String? = null) =
        if (cityId == null) "trip-edit" else "trip-edit?${TripEditViewModel.CITY_ID_KEY}=$cityId"
}

/** Төменгі мәзірдің бес қойындысы. */
enum class Tab(
    val route: String,
    @StringRes val titleRes: Int,
    @DrawableRes val iconRes: Int,
) {
    CITIES(Routes.CITIES, R.string.tab_cities, R.drawable.ic_tab_cities),
    MAP(Routes.MAP, R.string.tab_map, R.drawable.ic_tab_map),
    TRIPS(Routes.TRIPS, R.string.tab_trips, R.drawable.ic_tab_trips),
    ASSISTANT(Routes.ASSISTANT, R.string.tab_assistant, R.drawable.ic_tab_assistant),
    SETTINGS(Routes.SETTINGS, R.string.tab_settings, R.drawable.ic_tab_settings);

    companion object {
        fun fromRoute(route: String?): Tab? = entries.find { it.route == route }
    }
}
