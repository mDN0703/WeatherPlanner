package com.example.weathertripplanner.data

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.weathertripplanner.data.local.CityEntity
import com.example.weathertripplanner.data.local.CurrentWeatherEntity
import com.example.weathertripplanner.data.local.WeatherDao
import com.example.weathertripplanner.data.local.WeatherDatabase
import com.example.weathertripplanner.data.local.WeatherEntity
import com.example.weathertripplanner.domain.model.WeatherCondition
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Tests the real Room database and real SQL.
 * Robolectric gives us Android classes on a normal computer, so no emulator is needed.
 * The database is in memory: it is new for every test and disappears after it.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class WeatherDaoTest {

    private lateinit var database: WeatherDatabase
    private lateinit var dao: WeatherDao

    @Before
    fun createDatabase() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            WeatherDatabase::class.java,
        ).build()
        dao = database.weatherDao()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun `insert and read weather`() = runTest {
        dao.insertCity(city("astana"))
        dao.upsertCurrentWeather(current("astana", temperature = -12.5))
        dao.upsertDailyWeather(listOf(day("astana", "2026-01-10"), day("astana", "2026-01-11")))

        val saved = dao.observeCityWithWeather("astana").first()!!

        assertEquals(city("astana"), saved.city)
        assertEquals(current("astana", temperature = -12.5), saved.current)
        assertEquals(
            listOf(day("astana", "2026-01-10"), day("astana", "2026-01-11")),
            saved.daily.sortedBy { it.date },
        )
    }

    @Test
    fun `update existing weather without duplicates`() = runTest {
        dao.insertCity(city("astana"))
        dao.upsertDailyWeather(listOf(day("astana", "2026-01-10", max = 1.0)))
        dao.upsertCurrentWeather(current("astana", temperature = 1.0))

        dao.upsertDailyWeather(listOf(day("astana", "2026-01-10", max = 9.0)))
        dao.upsertCurrentWeather(current("astana", temperature = 2.0))

        val saved = dao.observeCityWithWeather("astana").first()!!
        assertEquals(listOf(day("astana", "2026-01-10", max = 9.0)), saved.daily)
        assertEquals(2.0, saved.current!!.temperature, 0.001)
    }

    @Test
    fun `delete weather of one city and keep the other city`() = runTest {
        listOf("astana", "tokyo").forEach { id ->
            dao.insertCity(city(id))
            dao.upsertCurrentWeather(current(id))
            dao.upsertDailyWeather(listOf(day(id, "2026-01-10")))
        }

        dao.deleteDailyWeather("astana")
        dao.deleteCurrentWeather("astana")

        val astana = dao.observeCityWithWeather("astana").first()!!
        val tokyo = dao.observeCityWithWeather("tokyo").first()!!
        assertNull(astana.current)
        assertTrue(astana.daily.isEmpty())
        assertEquals(current("tokyo"), tokyo.current)
        assertEquals(1, tokyo.daily.size)
    }

    @Test
    fun `replaceWeather removes old days`() = runTest {
        dao.insertCity(city("astana"))
        dao.replaceWeather(current("astana"), listOf(day("astana", "2026-01-10")))

        val wasSaved = dao.replaceWeather(
            current("astana"),
            listOf(day("astana", "2026-01-11"), day("astana", "2026-01-12")),
        )

        assertTrue(wasSaved)
        val dates = dao.observeCityWithWeather("astana").first()!!.daily.map { it.date }
        assertEquals(setOf("2026-01-11", "2026-01-12"), dates.toSet())
    }

    @Test
    fun `replaceWeather does nothing if the city was removed`() = runTest {
        val wasSaved = dao.replaceWeather(current("astana"), listOf(day("astana", "2026-01-10")))

        assertFalse(wasSaved)
        assertTrue(dao.observeCitiesWithWeather().first().isEmpty())
    }

    @Test
    fun `deleting a city also deletes its weather`() = runTest {
        dao.insertCity(city("astana"))
        dao.replaceWeather(current("astana"), listOf(day("astana", "2026-01-10")))

        dao.deleteCity("astana")
        dao.insertCity(city("astana"))

        val saved = dao.observeCityWithWeather("astana").first()!!
        assertNull(saved.current)
        assertTrue(saved.daily.isEmpty())
    }

    @Test
    fun `adding a saved city again keeps its weather`() = runTest {
        dao.insertCity(city("astana"))
        dao.replaceWeather(current("astana"), listOf(day("astana", "2026-01-10")))

        dao.insertCity(city("astana").copy(addedAt = 999))

        val cities = dao.observeCitiesWithWeather().first()
        assertEquals(1, cities.size)
        assertEquals(city("astana"), cities.single().city)
        assertEquals(1, cities.single().daily.size)
    }

    private fun city(id: String) = CityEntity(
        id = id,
        name = id,
        country = "Country",
        latitude = 51.0,
        longitude = 71.0,
        addedAt = 1,
    )

    private fun current(cityId: String, temperature: Double = 0.0) = CurrentWeatherEntity(
        cityId = cityId,
        temperature = temperature,
        apparentTemperature = -3.0,
        humidity = 70,
        precipitation = 0.0,
        windSpeed = 12.0,
        weatherCondition = WeatherCondition.OVERCAST,
        timeZone = "Asia/Almaty",
        updatedAt = 1_000,
    )

    private fun day(cityId: String, date: String, max: Double = 5.0) = WeatherEntity(
        cityId = cityId,
        date = date,
        minTemperature = -5.0,
        maxTemperature = max,
        weatherCondition = WeatherCondition.SNOW,
        precipitationProbability = null,
        windSpeed = 20.0,
    )
}
