package com.example.weathertripplanner.data

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.weathertripplanner.data.local.MapCurrentEntity
import com.example.weathertripplanner.data.local.MapDailyEntity
import com.example.weathertripplanner.data.local.WeatherDatabase
import com.example.weathertripplanner.domain.model.WeatherCondition
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Карта кестелерін нағыз Room дерекқорында тексереді. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class MapWeatherDaoTest {

    private lateinit var database: WeatherDatabase
    private val dao get() = database.mapWeatherDao()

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
    fun `new weather replaces the old one completely`() = runTest {
        dao.replacePlaces(listOf(current("paris", 1)), listOf(day("paris", "2026-01-01")))

        dao.replacePlaces(listOf(current("paris", 2)), listOf(day("paris", "2026-01-02")))

        val saved = dao.observePlaces().first().single()
        assertEquals(2, saved.current.updatedAt)
        assertEquals(listOf("2026-01-02"), saved.daily.map { it.date })
    }

    @Test
    fun `old places are deleted together with their days`() = runTest {
        dao.replacePlaces(
            places = listOf(current("paris", 10), current("rome", 20)),
            days = listOf(day("paris", "2026-01-01"), day("rome", "2026-01-01")),
        )
        assertEquals(1, dao.countUpdatedSince(15, listOf("paris", "rome")))

        dao.deleteOlderThan(15)

        val saved = dao.observePlaces().first()
        assertEquals(listOf("rome"), saved.map { it.current.placeId })
        assertTrue(saved.single().daily.isNotEmpty())
    }

    private fun current(id: String, updatedAt: Long) = MapCurrentEntity(
        placeId = id,
        temperature = 1.0,
        apparentTemperature = 0.0,
        humidity = 50,
        precipitation = 0.0,
        windSpeed = 3.0,
        weatherCondition = WeatherCondition.CLEAR,
        timeZone = "UTC",
        updatedAt = updatedAt,
    )

    private fun day(id: String, date: String) = MapDailyEntity(
        placeId = id,
        date = date,
        minTemperature = 0.0,
        maxTemperature = 2.0,
        weatherCondition = WeatherCondition.CLEAR,
        precipitationProbability = null,
        windSpeed = 3.0,
    )
}
