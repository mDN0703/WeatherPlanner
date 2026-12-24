package com.example.weathertripplanner.data

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.weathertripplanner.data.local.OwnPackingItemEntity
import com.example.weathertripplanner.data.local.PackedSuggestionEntity
import com.example.weathertripplanner.data.local.TripEntity
import com.example.weathertripplanner.data.local.WeatherDatabase
import com.example.weathertripplanner.data.mapper.toEntity
import com.example.weathertripplanner.domain.logic.PackingItem
import com.example.weathertripplanner.testutil.TestData
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Жинау тізімінің кестелерін нағыз Room дерекқорында тексереді. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class PackingDaoTest {

    private lateinit var database: WeatherDatabase
    private val dao get() = database.packingDao()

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

    private suspend fun addTrip(): Long {
        if (database.weatherDao().getCities().isEmpty()) {
            database.weatherDao().insertCity(TestData.tokyo.toEntity(Instant.EPOCH))
        }
        return database.tripDao().insertTrip(
            TripEntity(cityId = "tokyo", startDate = "2026-05-01", endDate = "2026-05-03", note = ""),
        )
    }

    @Test
    fun `suggestion can be marked twice and unmarked`() = runTest {
        val trip = addTrip()
        val umbrella = PackedSuggestionEntity(trip, PackingItem.UMBRELLA)

        dao.insertPackedSuggestion(umbrella)
        dao.insertPackedSuggestion(umbrella)
        assertEquals(listOf(PackingItem.UMBRELLA), dao.observePackedSuggestions(trip).first())

        dao.deletePackedSuggestion(trip, PackingItem.UMBRELLA)
        assertTrue(dao.observePackedSuggestions(trip).first().isEmpty())
    }

    @Test
    fun `own items keep their order, mark and trip`() = runTest {
        val trip = addTrip()
        val otherTrip = addTrip()
        val passport = dao.insertOwnItem(OwnPackingItemEntity(tripId = trip, name = "Паспорт"))
        val charger = dao.insertOwnItem(OwnPackingItemEntity(tripId = trip, name = "Зарядтағыш"))
        dao.insertOwnItem(OwnPackingItemEntity(tripId = otherTrip, name = "Билет"))

        dao.updateOwnItem(charger, isPacked = true)
        assertEquals(
            listOf("Паспорт" to false, "Зарядтағыш" to true),
            dao.observeOwnItems(trip).first().map { it.name to it.isPacked },
        )

        dao.deleteOwnItem(passport)
        assertEquals(listOf(charger), dao.observeOwnItems(trip).first().map { it.id })
    }

    @Test
    fun `packing list is deleted together with the trip`() = runTest {
        val trip = addTrip()
        dao.insertPackedSuggestion(PackedSuggestionEntity(trip, PackingItem.UMBRELLA))
        dao.insertOwnItem(OwnPackingItemEntity(tripId = trip, name = "Паспорт"))

        database.tripDao().deleteTrip(trip)

        assertTrue(dao.observePackedSuggestions(trip).first().isEmpty())
        assertTrue(dao.observeOwnItems(trip).first().isEmpty())
    }
}
