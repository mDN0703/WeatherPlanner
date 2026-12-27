package com.example.weathertripplanner.qa

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.weathertripplanner.data.local.WeatherDatabase
import com.example.weathertripplanner.data.repository.PackingRepository
import com.example.weathertripplanner.data.repository.TripRepository
import com.example.weathertripplanner.data.repository.WeatherRepository
import com.example.weathertripplanner.domain.model.Trip
import com.example.weathertripplanner.domain.model.TripList
import com.example.weathertripplanner.testutil.FakeWeatherApi
import com.example.weathertripplanner.testutil.TestData
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** QA: сапардың жоспардан «Барып келдім» тізіміне дейінгі бүкіл жолын нағыз Room-мен тексереді. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class TripListEndToEndTest {

    private lateinit var database: WeatherDatabase
    private lateinit var trips: TripRepository

    private val start = LocalDate.of(2026, 1, 11)
    private val end = LocalDate.of(2026, 1, 13)

    @Before
    fun openApp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            WeatherDatabase::class.java,
        ).build()
        trips = TripRepository(database.tripDao())
    }

    @After
    fun closeApp() {
        database.close()
    }

    private suspend fun addTrip(): Long {
        val weather = WeatherRepository(
            api = FakeWeatherApi { TestData.forecastDto() },
            dao = database.weatherDao(),
        )
        weather.addCity(TestData.almaty)
        return trips.addTrip(TestData.almaty.id, start, end, "Ескертпе")
    }

    private suspend fun trip(id: Long): Trip = checkNotNull(trips.observeTrip(id).first())

    @Test
    fun `trip goes through the lists day by day`() = runTest {
        val id = addTrip()

        val lists = (10..14).map { day ->
            trips.moveTripsByDate(LocalDate.of(2026, 1, day))
            trip(id).list
        }

        assertEquals(
            listOf(
                TripList.PLANNED,
                TripList.TRAVELLING,
                TripList.TRAVELLING,
                TripList.TRAVELLING,
                TripList.VISITED,
            ),
            lists,
        )
    }

    @Test
    fun `move keeps the note, the star, the dates and the bag`() = runTest {
        val id = addTrip()
        val packing = PackingRepository(database.packingDao(), trips)
        packing.addOwnItem(id, "Паспорт")
        trips.setFavorite(id, true)
        val before = trip(id)

        trips.moveTripsByDate(start)

        assertEquals(before.copy(list = TripList.TRAVELLING), trip(id))
        assertTrue(packing.observeChecklist(id).first().hasOwn("Паспорт"))
    }

    @Test
    fun `postponed trip stays where the user put it`() = runTest {
        val id = addTrip()
        trips.moveTrip(id, TripList.POSTPONED)

        trips.moveTripsByDate(end.plusDays(30))

        assertEquals(TripList.POSTPONED, trip(id).list)
        assertTrue(trips.movedTrips.value.isEmpty())
    }
}
