package com.example.weathertripplanner.viewmodel

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.weathertripplanner.WeatherTripPlannerApp
import com.example.weathertripplanner.di.AppContainer

/** Tells Android how to create our ViewModels, because they need objects from AppContainer. */
val AppViewModelFactory = viewModelFactory {
    initializer {
        HomeViewModel(weatherRepository = container().weatherRepository)
    }
    initializer {
        CitySearchViewModel(weatherRepository = container().weatherRepository)
    }
    initializer {
        WeatherViewModel(
            savedStateHandle = createSavedStateHandle(),
            weatherRepository = container().weatherRepository,
        )
    }
    initializer {
        SettingsViewModel(
            settingsRepository = container().settingsRepository,
            scheduler = container().workManagerScheduler,
        )
    }
}

private fun CreationExtras.container(): AppContainer =
    (this[APPLICATION_KEY] as WeatherTripPlannerApp).container
