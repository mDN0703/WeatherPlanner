package com.example.weathertripplanner.qa

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.weathertripplanner.data.local.WeatherDatabase
import com.example.weathertripplanner.data.repository.CompareRepository
import com.example.weathertripplanner.data.repository.WeatherRepository
import com.example.weathertripplanner.domain.logic.ComparePeriod
import com.example.weathertripplanner.domain.logic.DayRating
import com.example.weathertripplanner.domain.model.City
import com.example.weathertripplanner.testutil.FakeWeatherApi
import com.example.weathertripplanner.testutil.TestData
import java.io.IOException
import java.time.Clock
import java.time.Instant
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

/** QA: сервердің JSON жауабынан қалалардың реттелген тізіміне дейінгі бүкіл жолды тексереді. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class CompareEndToEndTest {

    private val almaty = TestData.almaty
    private val tokyo = TestData.tokyo
    private val api = FakeWeatherApi { TestData.forecastDto() }
    private lateinit var database: WeatherDatabase
    private lateinit var weather: WeatherRepository
    private lateinit var compare: CompareRepository

    /** Дәл сол болжам, бірақ күндіз 20 градус жылы. */
    private val warmJson = TestData.forecastJson().replace(
        "[-1.2, 0.5, 2.1, 3.0, 1.4, 4.8, 6.6]",
        "[20.0, 20.0, 20.0, 20.0, 20.0, 20.0, 20.0]",
    )

    @Before
    fun openApp() {
        check(warmJson != TestData.forecastJson())
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            WeatherDatabase::class.java,
        ).build()
        weather = WeatherRepository(api, database.weatherDao())
        // 2026 жылғы 10 қаңтар – сенбі.
        val clock = Clock.fixed(Instant.parse("2026-01-10T06:00:00Z"), ZoneOffset.UTC)
        compare = CompareRepository(weather, clock)
    }

    @After
    fun closeApp() {
        database.close()
    }

    private suspend fun saveCity(city: City, json: String) {
        api.answer = { TestData.forecastDto(json) }
        weather.addCity(city)
        weather.refreshCity(city.id)
    }

    @Test
    fun `warm city wins in every period, also offline`() = runTest {
        saveCity(almaty, TestData.forecastJson())
        saveCity(tokyo, warmJson)
        api.answer = { throw IOException("offline") }

        ComparePeriod.entries.forEach { period ->
            val ranked = compare.observeComparison(period).first().ranked
            assertEquals(period.name, listOf(tokyo, almaty), ranked.map { it.city })
            assertTrue(period.name, ranked[0].score > ranked[1].score)
        }
    }

    @Test
    fun `scores of the weekend are correct`() = runTest {
        saveCity(almaty, TestData.forecastJson())

        val rank = compare.observeComparison(ComparePeriod.WEEKEND).first().ranked.single()

        // Сенбі: қар, 88 % – 32 ұпай. Жексенбі: бұлтты – 71 ұпай.
        assertEquals(52, rank.score)
        assertEquals(DayRating.FAIR, rank.rating)
        assertEquals("2026-01-11", rank.bestDay.date.toString())
        assertEquals(1, rank.goodDayCount)
    }

    @Test
    fun `removed city leaves the comparison`() = runTest {
        saveCity(almaty, TestData.forecastJson())
        saveCity(tokyo, warmJson)

        weather.removeCity(tokyo.id)

        val result = compare.observeComparison(ComparePeriod.TODAY).first()
        assertEquals(listOf(almaty), result.ranked.map { it.city })
        assertTrue(result.withoutForecast.isEmpty())
    }
}
