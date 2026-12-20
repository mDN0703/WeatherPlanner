package com.example.weathertripplanner.testutil

import com.example.weathertripplanner.data.local.TripDao
import com.example.weathertripplanner.data.local.TripEntity
import com.example.weathertripplanner.data.local.TripListCount
import com.example.weathertripplanner.data.local.TripWithCity
import com.example.weathertripplanner.domain.model.TripList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeTripDao(private val weatherDao: FakeWeatherDao) : TripDao {
    private val trips = MutableStateFlow<List<TripEntity>>(emptyList())
    private var lastId = 0L

    override fun observeTrips(): Flow<List<TripWithCity>> =
        combine(trips, weatherDao.rows) { saved, cities ->
            saved.sortedWith(compareBy({ it.startDate }, { it.id })).mapNotNull { trip ->
                cities.find { it.city.id == trip.cityId }?.let { TripWithCity(trip, it) }
            }
        }

    override fun observeTrip(tripId: Long): Flow<TripWithCity?> =
        observeTrips().map { list -> list.find { it.trip.id == tripId } }

    override fun observeTripsInList(list: TripList): Flow<List<TripWithCity>> =
        observeTrips().map { rows -> rows.filter { it.trip.list == list } }

    override fun observeFavoriteTrips(): Flow<List<TripWithCity>> =
        observeTrips().map { rows -> rows.filter { it.trip.isFavorite } }

    override fun observeListCounts(): Flow<List<TripListCount>> =
        trips.map { saved ->
            saved.groupingBy { it.list }.eachCount().map { (list, count) -> TripListCount(list, count) }
        }

    override suspend fun updateList(tripId: Long, list: TripList) =
        updateTrip(tripId) { it.copy(list = list) }

    override suspend fun updateFavorite(tripId: Long, isFavorite: Boolean) =
        updateTrip(tripId) { it.copy(isFavorite = isFavorite) }

    private fun updateTrip(tripId: Long, change: (TripEntity) -> TripEntity) {
        trips.update { saved -> saved.map { if (it.id == tripId) change(it) else it } }
    }

    override suspend fun insertTrip(trip: TripEntity): Long {
        lastId++
        trips.update { it + trip.copy(id = lastId) }
        return lastId
    }

    override suspend fun deleteTrip(tripId: Long) {
        trips.update { list -> list.filterNot { it.id == tripId } }
    }
}
