package com.example.weathertripplanner.viewmodel

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.weathertripplanner.WeatherTripPlannerApp
import com.example.weathertripplanner.di.AppContainer

/** ViewModel-дерге AppContainer объектілері керек, сондықтан Android-қа оларды қалай жасауды айтамыз. */
val AppViewModelFactory = viewModelFactory {
    initializer {
        HomeViewModel(weatherRepository = container().weatherRepository)
    }
    initializer {
        CompareViewModel(compareRepository = container().compareRepository)
    }
    initializer {
        CitySearchViewModel(
            weatherRepository = container().weatherRepository,
            citySearchRepository = container().citySearchRepository,
        )
    }
    initializer {
        WeatherViewModel(
            savedStateHandle = createSavedStateHandle(),
            weatherRepository = container().weatherRepository,
            outfitRepository = container().outfitRepository,
        )
    }
    initializer {
        TripsViewModel(tripRepository = container().tripRepository)
    }
    initializer {
        TripEditViewModel(
            savedStateHandle = createSavedStateHandle(),
            weatherRepository = container().weatherRepository,
            tripRepository = container().tripRepository,
        )
    }
    initializer {
        TripDetailsViewModel(
            savedStateHandle = createSavedStateHandle(),
            tripRepository = container().tripRepository,
            weatherRepository = container().weatherRepository,
            outfitRepository = container().outfitRepository,
            packingRepository = container().packingRepository,
        )
    }
    initializer {
        MapViewModel(
            mapRepository = container().mapRepository,
            weatherRepository = container().weatherRepository,
            citySearchRepository = container().citySearchRepository,
        )
    }
    initializer {
        AssistantViewModel(assistantRepository = container().assistantRepository)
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
