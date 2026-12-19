package com.example.weathertripplanner.testutil

import com.example.weathertripplanner.data.local.CityEntity
import com.example.weathertripplanner.data.local.CityWithWeather
import com.example.weathertripplanner.data.local.CurrentWeatherEntity
import com.example.weathertripplanner.data.local.HourlyWeatherEntity
import com.example.weathertripplanner.data.local.WeatherDao
import com.example.weathertripplanner.data.local.WeatherEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * A simple database in memory for tests of the repository and ViewModels.
 * It follows the same rules as the real one. The real Room database is tested in WeatherDaoTest.
 */
class FakeWeatherDao : WeatherDao {

    private val rows = MutableStateFlow<List<CityWithWeather>>(emptyList())

    override fun observeCitiesWithWeather(): Flow<List<CityWithWeather>> = rows

    override fun observeCityWithWeather(cityId: String): Flow<CityWithWeather?> =
        rows.map { list -> list.find { it.city.id == cityId } }

    override suspend fun getCities(): List<CityEntity> = rows.value.map { it.city }

    override suspend fun getCity(cityId: String): CityEntity? =
        getCities().find { it.id == cityId }

    override suspend fun insertCity(city: CityEntity) {
        if (getCity(city.id) != null) return
        rows.update { it + CityWithWeather(city, current = null, daily = emptyList()) }
    }

    override suspend fun deleteCity(cityId: String) {
        rows.update { list -> list.filterNot { it.city.id == cityId } }
    }

    override suspend fun upsertCurrentWeather(current: CurrentWeatherEntity) {
        change(current.cityId) { it.copy(current = current) }
    }

    override suspend fun upsertDailyWeather(days: List<WeatherEntity>) {
        days.forEach { day ->
            change(day.cityId) { row ->
                row.copy(daily = row.daily.filterNot { it.date == day.date } + day)
            }
        }
    }

    override suspend fun upsertHourlyWeather(hours: List<HourlyWeatherEntity>) {
        hours.forEach { hour ->
            change(hour.cityId) { row ->
                row.copy(hourly = row.hourly.filterNot { it.time == hour.time } + hour)
            }
        }
    }

    override suspend fun deleteHourlyWeather(cityId: String) {
        change(cityId) { it.copy(hourly = emptyList()) }
    }

    override suspend fun deleteDailyWeather(cityId: String) {
        change(cityId) { it.copy(daily = emptyList()) }
    }

    override suspend fun deleteCurrentWeather(cityId: String) {
        change(cityId) { it.copy(current = null) }
    }

    private fun change(cityId: String, action: (CityWithWeather) -> CityWithWeather) {
        rows.update { list -> list.map { if (it.city.id == cityId) action(it) else it } }
    }
}
