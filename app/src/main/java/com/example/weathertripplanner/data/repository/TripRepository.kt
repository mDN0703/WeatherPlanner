package com.example.weathertripplanner.data.repository

import com.example.weathertripplanner.data.local.TripDao
import com.example.weathertripplanner.data.local.TripEntity
import com.example.weathertripplanner.data.mapper.toTrip
import com.example.weathertripplanner.domain.model.Trip
import com.example.weathertripplanner.domain.model.TripList
import java.time.LocalDate
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** Сапарларды сақтайды. Сапарлар тек телефонда тұрады, сондықтан интернет керек емес. */
class TripRepository(
    private val dao: TripDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {

    fun observeTrips(): Flow<List<Trip>> =
        dao.observeTrips()
            .map { rows -> rows.map { it.toTrip() } }
            .flowOn(ioDispatcher)

    /** Бір тізімдегі сапарлар: «Жоспарда», «Арман»... */
    fun observeTrips(list: TripList): Flow<List<Trip>> =
        dao.observeTripsInList(list)
            .map { rows -> rows.map { it.toTrip() } }
            .flowOn(ioDispatcher)

    /** «Таңдаулы» сапарлар, қай тізімде тұрса да. */
    fun observeFavorites(): Flow<List<Trip>> =
        dao.observeFavoriteTrips()
            .map { rows -> rows.map { it.toTrip() } }
            .flowOn(ioDispatcher)

    /** Әр тізімдегі сапарлар саны. Дерекқор бос тізімді қайтармайды, сондықтан оған 0 қоямыз. */
    fun observeListCounts(): Flow<Map<TripList, Int>> =
        dao.observeListCounts()
            .map { rows ->
                val counts = rows.associate { it.list to it.count }
                TripList.entries.associateWith { counts[it] ?: 0 }
            }
            .flowOn(ioDispatcher)

    /** Сапар жойылған болса, null жібереді. */
    fun observeTrip(tripId: Long): Flow<Trip?> =
        dao.observeTrip(tripId)
            .map { row -> row?.toTrip() }
            .flowOn(ioDispatcher)

    suspend fun addTrip(
        cityId: String,
        startDate: LocalDate,
        endDate: LocalDate,
        note: String,
    ): Long {
        require(startDate <= endDate) { "The trip must not end before it starts" }
        return withContext(ioDispatcher) {
            dao.insertTrip(
                TripEntity(
                    cityId = cityId,
                    startDate = startDate.toString(),
                    endDate = endDate.toString(),
                    note = note.trim(),
                ),
            )
        }
    }

    /** Сапарды басқа тізімге жылжытады. «Таңдаулы» белгісі өзгермейді. */
    suspend fun moveTrip(id: Long, list: TripList) = withContext(ioDispatcher) {
        dao.updateList(id, list)
    }

    suspend fun setFavorite(id: Long, value: Boolean) = withContext(ioDispatcher) {
        dao.updateFavorite(id, value)
    }

    suspend fun removeTrip(tripId: Long) = withContext(ioDispatcher) {
        dao.deleteTrip(tripId)
    }
}
