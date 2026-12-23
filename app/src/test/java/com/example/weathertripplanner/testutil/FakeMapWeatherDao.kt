package com.example.weathertripplanner.testutil

import com.example.weathertripplanner.data.local.MapCurrentEntity
import com.example.weathertripplanner.data.local.MapDailyEntity
import com.example.weathertripplanner.data.local.MapPlaceWeather
import com.example.weathertripplanner.data.local.MapWeatherDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Картаның екі кестесі. Жер жойылса, оның күндері де жойылады (CASCADE). */
class FakeMapWeatherDao : MapWeatherDao {

    val rows = MutableStateFlow<List<MapPlaceWeather>>(emptyList())

    override fun observePlaces(): Flow<List<MapPlaceWeather>> = rows

    override suspend fun countUpdatedSince(time: Long, placeIds: List<String>): Int =
        rows.value.count { it.current.placeId in placeIds && it.current.updatedAt >= time }

    override suspend fun insertCurrent(places: List<MapCurrentEntity>) {
        rows.update { list -> list + places.map { MapPlaceWeather(it, emptyList()) } }
    }

    override suspend fun insertDaily(days: List<MapDailyEntity>) {
        rows.update { list ->
            list.map { row ->
                row.copy(daily = row.daily + days.filter { it.placeId == row.current.placeId })
            }
        }
    }

    override suspend fun deletePlaces(placeIds: List<String>) {
        rows.update { list -> list.filterNot { it.current.placeId in placeIds } }
    }

    override suspend fun deleteOlderThan(time: Long) {
        rows.update { list -> list.filterNot { it.current.updatedAt < time } }
    }
}
