package com.example.weathertripplanner.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/** Ауа райы картасына арналған командалар. */
@Dao
interface MapWeatherDao {

    @Transaction
    @Query("SELECT * FROM map_current_weather")
    fun observePlaces(): Flow<List<MapPlaceWeather>>

    /** Берілген жерлердің нешеуі [time] уақытынан кейін жаңарған. */
    @Query(
        "SELECT COUNT(*) FROM map_current_weather " +
            "WHERE updated_at >= :time AND place_id IN (:placeIds)",
    )
    suspend fun countUpdatedSince(time: Long, placeIds: List<String>): Int

    @Insert
    suspend fun insertCurrent(places: List<MapCurrentEntity>)

    @Insert
    suspend fun insertDaily(days: List<MapDailyEntity>)

    /** Күндік болжамды дерекқор өзі жояды (CASCADE). */
    @Query("DELETE FROM map_current_weather WHERE place_id IN (:placeIds)")
    suspend fun deletePlaces(placeIds: List<String>)

    /** Картадан кездейсоқ басылған жерлер осылай біртіндеп тазарады. */
    @Query("DELETE FROM map_current_weather WHERE updated_at < :time")
    suspend fun deleteOlderThan(time: Long)

    /** Ескі ауа райын жаңасымен ауыстырады: не бәрі, не ештеңе. */
    @Transaction
    suspend fun replacePlaces(places: List<MapCurrentEntity>, days: List<MapDailyEntity>) {
        deletePlaces(places.map { it.placeId })
        insertCurrent(places)
        insertDaily(days)
    }
}
