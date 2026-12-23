package com.example.weathertripplanner.qa

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.weathertripplanner.data.local.WeatherDatabase
import com.example.weathertripplanner.data.repository.MapRepository
import com.example.weathertripplanner.data.repository.RefreshResult
import com.example.weathertripplanner.data.repository.WeatherRepository
import com.example.weathertripplanner.domain.model.MapPoints
import com.example.weathertripplanner.domain.model.WeatherError
import com.example.weathertripplanner.domain.model.WorldCities
import com.example.weathertripplanner.testutil.FakeWeatherApi
import com.example.weathertripplanner.testutil.TestData
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * QA: ауа райы картасын нағыз Room дерекқорымен тексереді.
 * Интернеттің орнында тек [FakeWeatherApi] тұр, уақытты тест өзі жылжытады.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class MapEndToEndTest {

    private class MovingClock(var time: Instant) : Clock() {
        override fun instant(): Instant = time
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId): Clock = this
    }

    private val clock = MovingClock(Instant.parse("2026-01-10T04:15:00Z"))
    private val api = FakeWeatherApi { TestData.forecastDto() }
    private lateinit var database: WeatherDatabase
    private lateinit var map: MapRepository

    @Before
    fun createApp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Application>(),
            WeatherDatabase::class.java,
        ).build()
        map = MapRepository(api = api, dao = database.mapWeatherDao(), clock = clock)
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun `map is saved, reused for an hour and kept without internet`() = runTest {
        // 1. Бірінші ашылу: бүкіл әлем топ-топпен жүктеліп, Room-ға сақталады.
        assertEquals(RefreshResult.Success, map.refreshWorld())
        val requests = api.batchSizes.size
        assertEquals(WorldCities.all.size, map.observeWeather().first().size)

        // 2. Бір сағат ішінде қайта ашылса, интернетке сұраныс кетпейді.
        clock.time = clock.time.plusSeconds(30 * 60)
        assertEquals(RefreshResult.Success, map.refreshWorld())
        assertEquals(requests, api.batchSizes.size)

        // 3. Интернет жоқ: жаңарту сәтсіз, бірақ сақталған карта сол күйінде.
        clock.time = clock.time.plusSeconds(2 * 60 * 60)
        api.batchAnswer = { throw IOException("No internet") }
        assertEquals(RefreshResult.Failure(WeatherError.NO_INTERNET), map.refreshWorld())
        assertEquals(WorldCities.all.size, map.observeWeather().first().size)
    }

    @Test
    fun `map does not touch the saved cities and trips`() = runTest {
        val weather = WeatherRepository(api, database.weatherDao())
        weather.addCity(TestData.almaty)

        map.refreshWorld()
        map.refreshPlace(MapPoints.at(48.0, -66.9))

        // Картадағы қалалар мен нүктелер «Қалалар» тізіміне өздігінен қосылмайды.
        assertEquals(listOf(TestData.almaty), weather.observeSavedCities().first().map { it.city })
        val saved = map.observeWeather().first()
        assertTrue(saved.keys.any { it.startsWith("point_") })
    }
}
