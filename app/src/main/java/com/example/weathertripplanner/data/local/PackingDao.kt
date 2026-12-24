package com.example.weathertripplanner.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.weathertripplanner.domain.logic.PackingItem
import kotlinx.coroutines.flow.Flow

/** Жинау тізіміне арналған командалар. */
@Dao
interface PackingDao {

    @Query("SELECT item FROM packed_suggestions WHERE trip_id = :tripId")
    fun observePackedSuggestions(tripId: Long): Flow<List<PackingItem>>

    /** Заттар қосылған ретімен тұрады. */
    @Query("SELECT * FROM own_packing_items WHERE trip_id = :tripId ORDER BY id")
    fun observeOwnItems(tripId: Long): Flow<List<OwnPackingItemEntity>>

    /** Зат бұрын белгіленген болса, ештеңе өзгермейді. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPackedSuggestion(suggestion: PackedSuggestionEntity)

    @Query("DELETE FROM packed_suggestions WHERE trip_id = :tripId AND item = :item")
    suspend fun deletePackedSuggestion(tripId: Long, item: PackingItem)

    @Insert
    suspend fun insertOwnItem(item: OwnPackingItemEntity): Long

    @Query("UPDATE own_packing_items SET is_packed = :isPacked WHERE id = :itemId")
    suspend fun updateOwnItem(itemId: Long, isPacked: Boolean)

    @Query("DELETE FROM own_packing_items WHERE id = :itemId")
    suspend fun deleteOwnItem(itemId: Long)
}
