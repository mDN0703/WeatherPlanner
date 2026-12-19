package com.example.weathertripplanner.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * DAO = Data Access Object. All database commands of the app are in this interface.
 * Room checks the SQL during the build and writes the code of these functions.
 */
@Dao
interface WeatherDao {

    // ---------- Reading. A Flow sends a new value every time the tables change. ----------

    @Transaction
    @Query("SELECT * FROM cities ORDER BY added_at, name")
    fun observeCitiesWithWeather(): Flow<List<CityWithWeather>>

    @Transaction
    @Query("SELECT * FROM cities WHERE id = :cityId")
    fun observeCityWithWeather(cityId: String): Flow<CityWithWeather?>

    @Query("SELECT * FROM cities ORDER BY added_at, name")
    suspend fun getCities(): List<CityEntity>

    @Query("SELECT * FROM cities WHERE id = :cityId")
    suspend fun getCity(cityId: String): CityEntity?

    // ---------- Cities ----------

    /** IGNORE: if the city is already saved, nothing changes and its forecast stays. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCity(city: CityEntity)

    @Query("DELETE FROM cities WHERE id = :cityId")
    suspend fun deleteCity(cityId: String)

    // ---------- Weather ----------

    /** Upsert = update the row if it exists, insert it if it does not. */
    @Upsert
    suspend fun upsertCurrentWeather(current: CurrentWeatherEntity)

    @Upsert
    suspend fun upsertDailyWeather(days: List<WeatherEntity>)

    @Upsert
    suspend fun upsertHourlyWeather(hours: List<HourlyWeatherEntity>)

    @Query("DELETE FROM hourly_weather WHERE city_id = :cityId")
    suspend fun deleteHourlyWeather(cityId: String)

    @Query("DELETE FROM daily_weather WHERE city_id = :cityId")
    suspend fun deleteDailyWeather(cityId: String)

    @Query("DELETE FROM current_weather WHERE city_id = :cityId")
    suspend fun deleteCurrentWeather(cityId: String)

    /**
     * Replaces the old forecast of a city with a new one.
     *
     * A transaction is "all or nothing": the UI never sees a half-saved forecast.
     * If the user deleted the city while the forecast was downloading, nothing is saved.
     *
     * @return true if the forecast was saved.
     */
    @Transaction
    suspend fun replaceWeather(
        current: CurrentWeatherEntity,
        days: List<WeatherEntity>,
        hours: List<HourlyWeatherEntity> = emptyList(),
    ): Boolean {
        if (getCity(current.cityId) == null) return false
        deleteDailyWeather(current.cityId)
        deleteHourlyWeather(current.cityId)
        upsertHourlyWeather(hours)
        upsertDailyWeather(days)
        upsertCurrentWeather(current)
        return true
    }
}
