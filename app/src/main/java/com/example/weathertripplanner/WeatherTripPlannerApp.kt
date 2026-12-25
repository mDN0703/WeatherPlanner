package com.example.weathertripplanner

import android.app.Application
import com.example.weathertripplanner.di.AppContainer
import com.example.weathertripplanner.ui.notification.TripReminderNotifications

/** Android creates this object first, before any screen or background worker. */
class WeatherTripPlannerApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this, reminderNotifier = TripReminderNotifications(this))
    }
}
