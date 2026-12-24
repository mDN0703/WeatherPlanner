package com.example.weathertripplanner.testutil

import com.example.weathertripplanner.data.local.OwnPackingItemEntity
import com.example.weathertripplanner.data.local.PackedSuggestionEntity
import com.example.weathertripplanner.data.local.PackingDao
import com.example.weathertripplanner.domain.logic.PackingItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** Room-сыз жұмыс істейтін жинау тізімі. */
class FakePackingDao : PackingDao {

    private val packed = MutableStateFlow<Set<PackedSuggestionEntity>>(emptySet())
    private val own = MutableStateFlow<List<OwnPackingItemEntity>>(emptyList())
    private var lastId = 0L

    override fun observePackedSuggestions(tripId: Long): Flow<List<PackingItem>> =
        packed.map { rows -> rows.filter { it.tripId == tripId }.map { it.item } }

    override fun observeOwnItems(tripId: Long): Flow<List<OwnPackingItemEntity>> =
        own.map { rows -> rows.filter { it.tripId == tripId } }

    override suspend fun insertPackedSuggestion(suggestion: PackedSuggestionEntity) =
        packed.update { it + suggestion }

    override suspend fun deletePackedSuggestion(tripId: Long, item: PackingItem) =
        packed.update { it - PackedSuggestionEntity(tripId, item) }

    override suspend fun insertOwnItem(item: OwnPackingItemEntity): Long {
        lastId++
        own.update { it + item.copy(id = lastId) }
        return lastId
    }

    override suspend fun updateOwnItem(itemId: Long, isPacked: Boolean) =
        own.update { rows -> rows.map { if (it.id == itemId) it.copy(isPacked = isPacked) else it } }

    override suspend fun deleteOwnItem(itemId: Long) =
        own.update { rows -> rows.filterNot { it.id == itemId } }
}
