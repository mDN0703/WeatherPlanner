package com.example.weathertripplanner.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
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

    /** @return Room берген жаңа нөмір. */
    @Insert
    suspend fun insertTrip(trip: TripEntity): Long

    @Query("DELETE FROM trips WHERE id = :tripId")
    suspend fun deleteTrip(tripId: Long)
}
