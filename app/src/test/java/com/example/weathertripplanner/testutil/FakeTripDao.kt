package com.example.weathertripplanner.testutil

import com.example.weathertripplanner.data.local.TripDao
import com.example.weathertripplanner.data.local.TripEntity
import com.example.weathertripplanner.data.local.TripWithCity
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

    override suspend fun insertTrip(trip: TripEntity): Long {
        lastId++
        trips.update { it + trip.copy(id = lastId) }
        return lastId
    }

    override suspend fun deleteTrip(tripId: Long) {
        trips.update { list -> list.filterNot { it.id == tripId } }
    }
}
