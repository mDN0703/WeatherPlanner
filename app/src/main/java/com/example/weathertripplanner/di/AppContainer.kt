package com.example.weathertripplanner.di

import android.content.Context
import com.example.weathertripplanner.BuildConfig
import com.example.weathertripplanner.data.local.WeatherDatabase
import com.example.weathertripplanner.data.remote.RetrofitClient
import com.example.weathertripplanner.data.repository.WeatherRepository
import com.example.weathertripplanner.data.settings.SettingsRepository
import com.example.weathertripplanner.worker.WorkManagerScheduler

/**
 * Manual dependency injection: all long-living objects are created here, in one place.
 * Other classes receive the objects they need and do not create them themselves.
 *
 * "by lazy" means: create the object when somebody needs it for the first time.
 */
class AppContainer(private val context: Context) {

    val weatherRepository: WeatherRepository by lazy {
        val httpClient = RetrofitClient.createHttpClient(enableLogging = BuildConfig.DEBUG)
        WeatherRepository(
            api = RetrofitClient.createWeatherApi(httpClient),
            dao = WeatherDatabase.create(context).weatherDao(),
        )
    }

    val settingsRepository: SettingsRepository by lazy { SettingsRepository(context) }

    val workManagerScheduler: WorkManagerScheduler by lazy { WorkManagerScheduler(context) }
}
