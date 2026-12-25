package com.example.weathertripplanner.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.weathertripplanner.domain.model.TemperatureUnit
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/** Creates one small settings file for the whole app. */
private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore("settings")

/** Saves small settings. DataStore also uses Flow, so the UI updates automatically. */
class SettingsRepository(context: Context) {

    private val dataStore = context.applicationContext.settingsDataStore

    /** If the settings file cannot be read, the app continues with default settings. */
    private val preferences: Flow<Preferences> = dataStore.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    val temperatureUnit: Flow<TemperatureUnit> = preferences.map { values ->
        TemperatureUnit.entries.find { it.name == values[TEMPERATURE_UNIT] }
            ?: TemperatureUnit.CELSIUS
    }

    /** Time of the last successful background update, or null if there was none. */
    val lastBackgroundUpdate: Flow<Instant?> = preferences.map { values ->
        values[LAST_BACKGROUND_UPDATE]?.let(Instant::ofEpochMilli)
    }

    /** Should the app remind about trips? Off until the user turns it on. */
    val tripRemindersEnabled: Flow<Boolean> = preferences.map { values ->
        values[TRIP_REMINDERS] ?: false
    }

    suspend fun setTemperatureUnit(unit: TemperatureUnit) {
        dataStore.edit { values -> values[TEMPERATURE_UNIT] = unit.name }
    }

    suspend fun setLastBackgroundUpdate(time: Instant) {
        dataStore.edit { values -> values[LAST_BACKGROUND_UPDATE] = time.toEpochMilli() }
    }

    suspend fun setTripRemindersEnabled(isEnabled: Boolean) {
        dataStore.edit { values -> values[TRIP_REMINDERS] = isEnabled }
    }

    private companion object {
        val TEMPERATURE_UNIT = stringPreferencesKey("temperature_unit")
        val LAST_BACKGROUND_UPDATE = longPreferencesKey("last_background_update")
        val TRIP_REMINDERS = booleanPreferencesKey("trip_reminders")
    }
}
