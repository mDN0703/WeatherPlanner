package com.example.weathertripplanner.data

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.weathertripplanner.data.local.CityEntity
import com.example.weathertripplanner.data.local.TripEntity
import com.example.weathertripplanner.data.local.WeatherDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Сапарлар кестесін нағыз Room дерекқорында тексереді. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class TripDaoTest {

    private lateinit var database: WeatherDatabase

    @Before
    fun createDatabase() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            WeatherDatabase::class.java,
        ).build()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun `trip is saved together with its city`() = runTest {
        val city = saveCity("tokyo")

        val id = database.tripDao().insertTrip(trip("tokyo", "2026-05-01", "2026-05-03"))

        val saved = database.tripDao().observeTrip(id).first()!!
        assertEquals(trip("tokyo", "2026-05-01", "2026-05-03").copy(id = id), saved.trip)
        assertEquals(city, saved.city.city)
    }

    @Test
    fun `trips are sorted by start date`() = runTest {
        saveCity("tokyo")
        database.tripDao().insertTrip(trip("tokyo", "2026-07-01", "2026-07-02"))
        database.tripDao().insertTrip(trip("tokyo", "2026-05-01", "2026-05-02"))

        val starts = database.tripDao().observeTrips().first().map { it.trip.startDate }

        assertEquals(listOf("2026-05-01", "2026-07-01"), starts)
    }

    @Test
    fun `deleted trip disappears and the city stays`() = runTest {
        saveCity("tokyo")
        val id = database.tripDao().insertTrip(trip("tokyo", "2026-05-01", "2026-05-03"))

        database.tripDao().deleteTrip(id)

        assertNull(database.tripDao().observeTrip(id).first())
        assertTrue(database.weatherDao().getCities().isNotEmpty())
    }

    private suspend fun saveCity(id: String): CityEntity {
        val city = CityEntity(
            id = id,
            name = id,
            country = "Country",
            latitude = 35.0,
            longitude = 139.0,
            addedAt = 1,
        )
        database.weatherDao().insertCity(city)
        return city
    }

    private fun trip(cityId: String, start: String, end: String) =
        TripEntity(cityId = cityId, startDate = start, endDate = end, note = "note")
}
