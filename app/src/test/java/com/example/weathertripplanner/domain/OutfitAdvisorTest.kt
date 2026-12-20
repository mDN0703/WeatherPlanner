package com.example.weathertripplanner.domain

import com.example.weathertripplanner.data.mapper.toForecast
import com.example.weathertripplanner.domain.logic.BodyPart
import com.example.weathertripplanner.domain.logic.ClothingItem
import com.example.weathertripplanner.domain.logic.OutfitAdvisor
import com.example.weathertripplanner.domain.logic.OutfitWeather
import com.example.weathertripplanner.domain.logic.WeatherWarning
import com.example.weathertripplanner.domain.model.WeatherCondition
import com.example.weathertripplanner.testutil.TestData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Киім таңдау ережелерін тексереді. */
class OutfitAdvisorTest {

    private fun advise(
        feelsLike: Double,
        warmest: Double = feelsLike,
        condition: WeatherCondition = WeatherCondition.OVERCAST,
        rainPercent: Int = 0,
        windKmh: Double = 5.0,
    ) = OutfitAdvisor.advise(OutfitWeather(feelsLike, warmest, condition, rainPercent, windKmh))

    @Test
    fun `hard frost needs the warmest clothes and a warning`() {
        val outfit = advise(feelsLike = -30.0, condition = WeatherCondition.SNOW)

        val expected = listOf(
            ClothingItem.WARM_HAT, ClothingItem.DOWN_JACKET, ClothingItem.THERMAL_UNDERWEAR,
            ClothingItem.WINTER_BOOTS, ClothingItem.GLOVES, ClothingItem.SCARF,
        )
        assertTrue(outfit.items.containsAll(expected))
        assertFalse(ClothingItem.UMBRELLA in outfit.items)
        assertEquals(listOf(WeatherWarning.EXTREME_COLD), outfit.warnings)
    }

    @Test
    fun `hot sunny day needs light clothes and water`() {
        val outfit = advise(feelsLike = 30.0, warmest = 36.0, condition = WeatherCondition.CLEAR)

        assertTrue(ClothingItem.T_SHIRT in outfit.items)
        assertTrue(ClothingItem.CAP in outfit.items)
        assertTrue(ClothingItem.WATER_BOTTLE in outfit.items)
        assertTrue(outfit.items.none { it == ClothingItem.WARM_JACKET || it == ClothingItem.SCARF })
        assertEquals(listOf(WeatherWarning.EXTREME_HEAT), outfit.warnings)
    }

    @Test
    fun `rain adds a raincoat, an umbrella and waterproof boots`() {
        val outfit = advise(feelsLike = 12.0, condition = WeatherCondition.RAIN, rainPercent = 80)

        assertTrue(ClothingItem.RAINCOAT in outfit.items)
        assertTrue(ClothingItem.UMBRELLA in outfit.items)
        assertTrue(ClothingItem.WATERPROOF_BOOTS in outfit.items)
    }

    @Test
    fun `umbrella is useless in a strong wind`() {
        val outfit = advise(12.0, condition = WeatherCondition.RAIN, windKmh = 60.0)

        assertFalse(ClothingItem.UMBRELLA in outfit.items)
        assertTrue(WeatherWarning.STRONG_WIND in outfit.warnings)
    }

    @Test
    fun `clothes for now depend on how cold the air feels`() {
        val current = TestData.forecastDto().toForecast().current.copy(
            temperatureC = 10.0, apparentTemperatureC = 1.0, condition = WeatherCondition.OVERCAST,
        )

        val items = OutfitAdvisor.forNow(current, today = null).items

        assertTrue(ClothingItem.WARM_JACKET in items)
        assertFalse(ClothingItem.UMBRELLA in items)
    }

    @Test
    fun `there are always clothes for the body, legs and feet`() {
        for (temperature in -50..45) {
            WeatherCondition.entries.forEach { condition ->
                val parts = advise(temperature.toDouble(), condition = condition).items
                    .map { it.bodyPart }
                val needed = listOf(BodyPart.TOP, BodyPart.BOTTOM, BodyPart.FEET)
                assertTrue("$temperature $condition", parts.containsAll(needed))
            }
        }
    }

    @Test
    fun `wind makes cold air feel colder but not warm air`() {
        // Метеорологтардың кестесі: −10 °C және 30 км/сағ жел шамамен −20 °C болып сезіледі.
        assertEquals(-19.5, OutfitAdvisor.feelsLike(-10.0, 30.0), 0.5)
        assertEquals(-10.0, OutfitAdvisor.feelsLike(-10.0, 2.0), 0.0)
        assertEquals(25.0, OutfitAdvisor.feelsLike(25.0, 40.0), 0.0)
    }

    @Test
    fun `trip list covers every day without duplicates`() {
        val warm = TestData.day(date = "2026-06-01", min = 20.0, max = 30.0)
        val rainy = TestData.day(
            date = "2026-06-02", min = 8.0, max = 14.0,
            condition = WeatherCondition.RAIN, rainPercent = 90,
        )

        val items = OutfitAdvisor.forTrip(listOf(warm, rainy, rainy))

        assertEquals(items.distinct(), items)
        assertTrue(ClothingItem.T_SHIRT in items)
        assertTrue(ClothingItem.RAINCOAT in items)
    }
}
