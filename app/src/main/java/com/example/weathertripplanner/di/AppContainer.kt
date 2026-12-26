package com.example.weathertripplanner.di

import android.content.Context
import com.example.weathertripplanner.BuildConfig
import com.example.weathertripplanner.data.local.WeatherDatabase
import com.example.weathertripplanner.data.remote.RetrofitClient
import com.example.weathertripplanner.data.repository.WeatherRepository
import com.example.weathertripplanner.data.repository.CitySearchRepository
import com.example.weathertripplanner.data.repository.CompareRepository
import com.example.weathertripplanner.data.repository.AssistantRepository
import com.example.weathertripplanner.data.repository.MapRepository
import com.example.weathertripplanner.data.repository.OutfitRepository
import com.example.weathertripplanner.data.repository.PackingRepository
import com.example.weathertripplanner.data.repository.ReminderRepository
import com.example.weathertripplanner.data.repository.TripRepository
import com.example.weathertripplanner.data.settings.SettingsRepository
import com.example.weathertripplanner.ui.earth.EarthMap
import com.example.weathertripplanner.worker.ReminderNotifier
import com.example.weathertripplanner.worker.WorkManagerScheduler

/**
 * Manual dependency injection: all long-living objects are created here, in one place.
 * Other classes receive the objects they need and do not create them themselves.
 *
 * "by lazy" means: create the object when somebody needs it for the first time.
 */
class AppContainer(
    private val context: Context,
    /** The UI layer shows reminders. Without it a reminder does nothing. */
    val reminderNotifier: ReminderNotifier = ReminderNotifier { _, _ -> },
) {

    private val database by lazy { WeatherDatabase.create(context) }
    private val httpClient by lazy { RetrofitClient.createHttpClient(enableLogging = BuildConfig.DEBUG) }
    val earthMap by lazy { EarthMap(context.resources) }

    private val weatherApi by lazy { RetrofitClient.createWeatherApi(httpClient) }

    val weatherRepository: WeatherRepository by lazy {
        WeatherRepository(
            api = weatherApi,
            dao = database.weatherDao(),
        )
    }

    /** Ауа райы картасы: картадағы қалалардың болжамы бөлек кестелерде сақталады. */
    val mapRepository: MapRepository by lazy {
        MapRepository(api = weatherApi, dao = database.mapWeatherDao())
    }

    val tripRepository by lazy { TripRepository(database.tripDao()) }
    val packingRepository by lazy { PackingRepository(database.packingDao(), tripRepository) }
    val reminderRepository by lazy { ReminderRepository(tripRepository, packingRepository) }
    val outfitRepository by lazy { OutfitRepository(weatherRepository, tripRepository) }
    val compareRepository by lazy { CompareRepository(weatherRepository) }
    val assistantRepository by lazy { AssistantRepository(weatherRepository, tripRepository) }
    val citySearchRepository by lazy {
        CitySearchRepository(RetrofitClient.createGeocodingApi(httpClient))
    }

    val settingsRepository: SettingsRepository by lazy { SettingsRepository(context) }

    val workManagerScheduler: WorkManagerScheduler by lazy { WorkManagerScheduler(context) }
}
