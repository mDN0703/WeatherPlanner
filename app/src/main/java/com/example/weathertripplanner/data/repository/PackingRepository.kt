package com.example.weathertripplanner.data.repository

import com.example.weathertripplanner.data.local.OwnPackingItemEntity
import com.example.weathertripplanner.data.local.PackedSuggestionEntity
import com.example.weathertripplanner.data.local.PackingDao
import com.example.weathertripplanner.domain.logic.PackingChecklist
import com.example.weathertripplanner.domain.logic.PackingEntry
import com.example.weathertripplanner.domain.logic.TripAdvisor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Сапардың жинау тізімі: болжамнан шыққан ұсыныстар мен пайдаланушының өз заттары.
 * Бәрі телефонда сақталады, сондықтан тізім интернетсіз де жұмыс істейді.
 */
class PackingRepository(
    private val dao: PackingDao,
    private val tripRepository: TripRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {

    /** Болжам, белгі немесе өз заты өзгерсе, Flow жаңа тізім жібереді. */
    fun observeChecklist(tripId: Long): Flow<PackingChecklist> = combine(
        tripRepository.observeTrip(tripId),
        dao.observePackedSuggestions(tripId),
        observeOwnEntries(tripId),
    ) { trip, packed, own ->
        PackingChecklist.create(
            suggested = TripAdvisor.packingList(trip?.forecastDays().orEmpty()),
            packedSuggestions = packed.toSet(),
            own = own,
        )
    }.distinctUntilChanged().flowOn(ioDispatcher)

    suspend fun setPacked(tripId: Long, entry: PackingEntry, isPacked: Boolean) =
        withContext(ioDispatcher) {
            when (entry) {
                is PackingEntry.Own -> dao.updateOwnItem(entry.id, isPacked)
                is PackingEntry.Suggested -> if (isPacked) {
                    dao.insertPackedSuggestion(PackedSuggestionEntity(tripId, entry.item))
                } else {
                    dao.deletePackedSuggestion(tripId, entry.item)
                }
            }
        }

    /**
     * Өз затын қосады. Бос мәтін мен тізімде бар зат қосылмайды.
     * @return зат қосылса, true.
     */
    suspend fun addOwnItem(tripId: Long, name: String): Boolean = withContext(ioDispatcher) {
        val cleanName = name.trim().take(MAX_NAME_LENGTH)
        val saved = PackingChecklist(observeOwnEntries(tripId).first())
        if (cleanName.isEmpty() || saved.hasOwn(cleanName)) return@withContext false
        dao.insertOwnItem(OwnPackingItemEntity(tripId = tripId, name = cleanName))
        true
    }

    suspend fun removeOwnItem(itemId: Long) = withContext(ioDispatcher) {
        dao.deleteOwnItem(itemId)
    }

    private fun observeOwnEntries(tripId: Long): Flow<List<PackingEntry.Own>> =
        dao.observeOwnItems(tripId).map { items ->
            items.map { PackingEntry.Own(it.id, it.name, it.isPacked) }
        }

    private companion object {
        const val MAX_NAME_LENGTH = 60
    }
}
