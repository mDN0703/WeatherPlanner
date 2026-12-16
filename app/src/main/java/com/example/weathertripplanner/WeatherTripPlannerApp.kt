package com.example.weathertripplanner

import android.app.Application
import com.example.weathertripplanner.di.AppContainer

/** Android creates this object first, before any screen or background worker. */
class WeatherTripPlannerApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
