package com.example.weathertripplanner.domain

import com.example.weathertripplanner.domain.model.PredefinedCities
import com.example.weathertripplanner.domain.model.TemperatureUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Дайын қалалар тізімін, іздеуді және температура бірліктерін тексереді. */
class CityAndUnitTest {

    @Test
    fun `there are at least 8 cities and every city has its own id`() {
        val ids = PredefinedCities.all.map { it.id }

        assertTrue(ids.size >= 8)
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun `cities of Kazakhstan are inside the borders of Kazakhstan`() {
        val cities = PredefinedCities.all.filter { it.country == "Қазақстан" }

        assertEquals(6, cities.size)
        cities.forEach { city ->
            assertTrue(city.name, city.latitude in 40.5..55.5)
            assertTrue(city.name, city.longitude in 46.4..87.4)
        }
    }

    @Test
    fun `search ignores letter case and spaces`() {
        val result = PredefinedCities.search("  aLm ")

        assertEquals(listOf("almaty"), result.map { it.id })
    }

    @Test
    fun `city is found by its Kazakh, Russian and English names`() {
        listOf("орал", "уральск", "Uralsk").forEach { query ->
            assertEquals(query, listOf("uralsk"), PredefinedCities.search(query).map { it.id })
        }
    }

    @Test
    fun `search also looks at the country`() {
        assertEquals(listOf("tokyo"), PredefinedCities.search("жапония").map { it.id })
    }

    @Test
    fun `close coordinates mean the same city`() {
        val almaty = PredefinedCities.all.first { it.id == "almaty" }

        // Open-Meteo іздеу сервисіндегі Алматының координаталары сәл өзгеше.
        assertTrue(almaty.isSamePlace(almaty.copy(latitude = 43.25, longitude = 76.91667)))
        assertFalse(almaty.isSamePlace(PredefinedCities.all.first { it.id == "shymkent" }))
    }

    @Test
    fun `empty search shows every city and a wrong name shows nothing`() {
        assertEquals(PredefinedCities.all, PredefinedCities.search(""))
        assertTrue(PredefinedCities.search("qwerty").isEmpty())
    }

    @Test
    fun `celsius is converted to fahrenheit`() {
        assertEquals(32.0, TemperatureUnit.FAHRENHEIT.fromCelsius(0.0), 0.001)
        assertEquals(212.0, TemperatureUnit.FAHRENHEIT.fromCelsius(100.0), 0.001)
        assertEquals(-40.0, TemperatureUnit.FAHRENHEIT.fromCelsius(-40.0), 0.001)
        assertEquals(21.5, TemperatureUnit.CELSIUS.fromCelsius(21.5), 0.001)
    }
}
