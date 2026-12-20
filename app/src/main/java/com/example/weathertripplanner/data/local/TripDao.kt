package com.example.weathertripplanner.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.example.weathertripplanner.domain.model.TripList
import kotlinx.coroutines.flow.Flow

/** Сапарларға арналған командалар. */
@Dao
interface TripDao {

    /** Сапар, қала немесе ауа райы өзгерсе, Flow жаңа тізім жібереді. */
    @Transaction
    @Query("SELECT * FROM trips ORDER BY start_date, id")
    fun observeTrips(): Flow<List<TripWithCity>>

    @Transaction
    @Query("SELECT * FROM trips WHERE id = :tripId")
    fun observeTrip(tripId: Long): Flow<TripWithCity?>

    /** Бір тізімдегі сапарлар. */
    @Transaction
    @Query("SELECT * FROM trips WHERE list = :list ORDER BY start_date, id")
    fun observeTripsInList(list: TripList): Flow<List<TripWithCity>>

    /** «Таңдаулы» сапарлар. Олар әртүрлі тізімде тұруы мүмкін. */
    @Transaction
    @Query("SELECT * FROM trips WHERE is_favorite = 1 ORDER BY start_date, id")
    fun observeFavoriteTrips(): Flow<List<TripWithCity>>

    @Query("SELECT list, COUNT(*) AS trip_count FROM trips GROUP BY list")
    fun observeListCounts(): Flow<List<TripListCount>>

    /** @return Room берген жаңа нөмір. */
    @Insert
    suspend fun insertTrip(trip: TripEntity): Long

    @Query("UPDATE trips SET list = :list WHERE id = :tripId")
    suspend fun updateList(tripId: Long, list: TripList)

    @Query("UPDATE trips SET is_favorite = :isFavorite WHERE id = :tripId")
    suspend fun updateFavorite(tripId: Long, isFavorite: Boolean)

    @Query("DELETE FROM trips WHERE id = :tripId")
    suspend fun deleteTrip(tripId: Long)
}
