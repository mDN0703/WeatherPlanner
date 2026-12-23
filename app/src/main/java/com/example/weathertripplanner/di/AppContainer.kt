package com.example.weathertripplanner.di

import android.content.Context
import com.example.weathertripplanner.BuildConfig
import com.example.weathertripplanner.data.local.WeatherDatabase
import com.example.weathertripplanner.data.remote.RetrofitClient
import com.example.weathertripplanner.data.repository.WeatherRepository
import com.example.weathertripplanner.data.repository.CitySearchRepository
import com.example.weathertripplanner.data.repository.AssistantRepository
import com.example.weathertripplanner.data.repository.OutfitRepository
import com.example.weathertripplanner.data.repository.TripRepository
import com.example.weathertripplanner.data.settings.SettingsRepository
import com.example.weathertripplanner.ui.earth.EarthMap
import com.example.weathertripplanner.worker.WorkManagerScheduler

/**
 * Manual dependency injection: all long-living objects are created here, in one place.
 * Other classes receive the objects they need and do not create them themselves.
 *
 * "by lazy" means: create the object when somebody needs it for the first time.
 */
class AppContainer(private val context: Context) {

    private val database by lazy { WeatherDatabase.create(context) }
    private val httpClient by lazy { RetrofitClient.createHttpClient(enableLogging = BuildConfig.DEBUG) }
    val earthMap by lazy { EarthMap(context.resources) }

    val weatherRepository: WeatherRepository by lazy {
        WeatherRepository(
            api = RetrofitClient.createWeatherApi(httpClient),
            dao = database.weatherDao(),
        )
    }

    val tripRepository by lazy { TripRepository(database.tripDao()) }
    val outfitRepository by lazy { OutfitRepository(weatherRepository, tripRepository) }
    val assistantRepository by lazy { AssistantRepository(weatherRepository, tripRepository) }
    val citySearchRepository by lazy {
        CitySearchRepository(RetrofitClient.createGeocodingApi(httpClient))
    }

    val settingsRepository: SettingsRepository by lazy { SettingsRepository(context) }

    val workManagerScheduler: WorkManagerScheduler by lazy { WorkManagerScheduler(context) }
}
