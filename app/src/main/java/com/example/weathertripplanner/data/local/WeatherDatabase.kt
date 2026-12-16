package com.example.weathertripplanner.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/** The local database of the app. It is a file on the phone, so it works without internet. */
@Database(
    entities = [CityEntity::class, WeatherEntity::class, CurrentWeatherEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class WeatherDatabase : RoomDatabase() {

    abstract fun weatherDao(): WeatherDao

    companion object {
        /** Called only once, from AppContainer, so the app has exactly one database object. */
        fun create(context: Context): WeatherDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                WeatherDatabase::class.java,
                "weather_trip_planner.db",
            ).build()
    }
}
