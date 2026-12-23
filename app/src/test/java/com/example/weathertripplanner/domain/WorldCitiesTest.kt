package com.example.weathertripplanner.domain

import com.example.weathertripplanner.domain.logic.mapReading
import com.example.weathertripplanner.domain.model.CurrentWeather
import com.example.weathertripplanner.domain.model.Forecast
import com.example.weathertripplanner.domain.model.MapLayer
import com.example.weathertripplanner.domain.model.MapPoints
import com.example.weathertripplanner.domain.model.PredefinedCities
import com.example.weathertripplanner.domain.model.WeatherCondition
import com.example.weathertripplanner.domain.model.WorldCities
import com.example.weathertripplanner.testutil.TestData
import java.time.Instant
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Картадағы қалалар тізімін және картаға шығатын мәндерді тексереді. */
class WorldCitiesTest {

    private val cities = WorldCities.all.map { it.city }

    @Test
    fun `every city has its own id and place`() {
        assertEquals(cities.size, cities.map { it.id }.toSet().size)
        cities.forEachIndexed { index, city ->
            val twin = cities.drop(index + 1).find { it.isSamePlace(city) }
            assertNull("${city.name} and ${twin?.name}", twin)
            assertTrue(city.name, city.latitude in -58.0..84.0 && city.longitude in -180.0..180.0)
        }
        assertTrue(cities.containsAll(PredefinedCities.all))
    }

    @Test
    fun `cities of Kazakhstan are inside Kazakhstan`() {
        val own = cities.filter { it.country == "Қазақстан" }

        assertEquals(21, own.size)
        own.forEach { city ->
            assertTrue(city.name, city.latitude in 40.5..55.5 && city.longitude in 46.4..87.4)
        }
    }

    @Test
    fun `city is found by Kazakh, Russian and English names and by country`() {
        listOf("Мәскеу", "москва", "Moscow").forEach { query ->
            assertEquals(query, listOf("moscow"), WorldCities.search(query).map { it.id })
        }
        assertEquals(listOf("kostanay"), WorldCities.search("Костанай").map { it.id })
        assertEquals(listOf("new-york"), WorldCities.search("new york").map { it.id })
        assertTrue(WorldCities.search("Түркия").size >= 3)
        assertTrue(WorldCities.search(" ").isEmpty())
    }

    @Test
    fun `map shows current weather now and the warmest hour on other days`() {
        val now = Instant.parse("2026-06-01T06:00:00Z")
        val forecast = Forecast(
            timeZone = ZoneOffset.UTC,
            current = CurrentWeather(15.5, 14.0, 50, 0.0, 12.0, WeatherCondition.FOG),
            hourly = emptyList(),
            daily = listOf(
                TestData.day("2026-06-01", max = 21.0, rainPercent = 30),
                TestData.day("2026-06-02", max = 25.0, rainPercent = null, windKmh = 40.0),
            ),
        )

        val current = forecast.mapReading(daysFromToday = 0, now)!!
        assertEquals(15.5, current.valueOf(MapLayer.TEMPERATURE), 0.0)
        assertEquals(30.0, current.valueOf(MapLayer.PRECIPITATION), 0.0)

        val tomorrow = forecast.mapReading(daysFromToday = 1, now)!!
        assertEquals(25.0, tomorrow.valueOf(MapLayer.TEMPERATURE), 0.0)
        assertEquals(0.0, tomorrow.valueOf(MapLayer.PRECIPITATION), 0.0)
        assertEquals(40.0, tomorrow.valueOf(MapLayer.WIND), 0.0)

        assertNull(forecast.mapReading(daysFromToday = 2, now))
    }

    @Test
    fun `touched point gets a name from its coordinates`() {
        val point = MapPoints.at(48.0172, -66.9237)

        assertEquals("48,0° с.е., 66,9° б.б.", point.name)
        assertTrue(MapPoints.isPoint(point))
        assertFalse(MapPoints.isPoint(TestData.almaty))
        // Қасындағы нүкте сол ауа райын қайта жүктемейді.
        assertEquals(point.id, MapPoints.at(48.02, -66.91).id)
    }
}
