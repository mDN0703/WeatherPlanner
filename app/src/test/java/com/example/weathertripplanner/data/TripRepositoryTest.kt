package com.example.weathertripplanner.data

import com.example.weathertripplanner.data.mapper.toEntity
import com.example.weathertripplanner.data.repository.TripRepository
import com.example.weathertripplanner.domain.model.TripList
import com.example.weathertripplanner.testutil.FakeTripDao
import com.example.weathertripplanner.testutil.FakeWeatherDao
import com.example.weathertripplanner.testutil.TestData
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Сапарлардың тізімдері мен «Таңдаулы» белгісін жалған DAO арқылы тексереді. */
@OptIn(ExperimentalCoroutinesApi::class)
class TripRepositoryTest {

    private val weatherDao = FakeWeatherDao()

    private suspend fun TestScope.createRepository(): TripRepository {
        weatherDao.insertCity(TestData.almaty.toEntity(addedAt = Instant.EPOCH))
        return TripRepository(
            dao = FakeTripDao(weatherDao),
            ioDispatcher = UnconfinedTestDispatcher(testScheduler),
        )
    }

    private suspend fun TripRepository.addTrip(start: String): Long {
        val date = LocalDate.parse(start)
        return addTrip(TestData.almaty.id, date, date.plusDays(2), "")
    }

    @Test
    fun `new trip goes to the planned list`() = runTest {
        val repository = createRepository()
        val id = repository.addTrip("2026-05-01")

        val trip = repository.observeTrips(TripList.PLANNED).first().single()

        assertEquals(id, trip.id)
        assertEquals(TripList.PLANNED, trip.list)
        assertFalse(trip.isFavorite)
    }

    @Test
    fun `moved trip changes its list and keeps the favorite mark`() = runTest {
        val repository = createRepository()
        val id = repository.addTrip("2026-05-01")
        repository.setFavorite(id, true)

        repository.moveTrip(id, TripList.VISITED)

        assertTrue(repository.observeTrips(TripList.PLANNED).first().isEmpty())
        val trip = repository.observeTrips(TripList.VISITED).first().single()
        assertEquals(TripList.VISITED, trip.list)
        assertTrue(trip.isFavorite)
    }

    @Test
    fun `favorites are collected from all lists`() = runTest {
        val repository = createRepository()
        val planned = repository.addTrip("2026-05-01")
        val dream = repository.addTrip("2026-06-01")
        repository.addTrip("2026-07-01")
        repository.moveTrip(dream, TripList.DREAM)
        repository.setFavorite(planned, true)
        repository.setFavorite(dream, true)

        assertEquals(listOf(planned, dream), repository.observeFavorites().first().map { it.id })

        repository.setFavorite(planned, false)
        assertEquals(listOf(dream), repository.observeFavorites().first().map { it.id })
    }

    @Test
    fun `empty lists have a zero counter`() = runTest {
        val repository = createRepository()
        repository.addTrip("2026-05-01")
        repository.addTrip("2026-06-01")
        repository.moveTrip(repository.addTrip("2026-07-01"), TripList.POSTPONED)

        val counts = repository.observeListCounts().first()

        assertEquals(TripList.entries.toSet(), counts.keys)
        assertEquals(2, counts[TripList.PLANNED])
        assertEquals(1, counts[TripList.POSTPONED])
        assertEquals(0, counts[TripList.DREAM])
    }
}
