package com.example.weathertripplanner.domain

import com.example.weathertripplanner.domain.model.WeatherCondition
import com.example.weathertripplanner.domain.model.WeatherCondition.CLEAR
import com.example.weathertripplanner.domain.model.WeatherCondition.DRIZZLE
import com.example.weathertripplanner.domain.model.WeatherCondition.FOG
import com.example.weathertripplanner.domain.model.WeatherCondition.FREEZING_DRIZZLE
import com.example.weathertripplanner.domain.model.WeatherCondition.FREEZING_RAIN
import com.example.weathertripplanner.domain.model.WeatherCondition.MAINLY_CLEAR
import com.example.weathertripplanner.domain.model.WeatherCondition.OVERCAST
import com.example.weathertripplanner.domain.model.WeatherCondition.PARTLY_CLOUDY
import com.example.weathertripplanner.domain.model.WeatherCondition.RAIN
import com.example.weathertripplanner.domain.model.WeatherCondition.RAIN_SHOWERS
import com.example.weathertripplanner.domain.model.WeatherCondition.SNOW
import com.example.weathertripplanner.domain.model.WeatherCondition.SNOW_SHOWERS
import com.example.weathertripplanner.domain.model.WeatherCondition.THUNDERSTORM
import com.example.weathertripplanner.domain.model.WeatherCondition.THUNDERSTORM_WITH_HAIL
import com.example.weathertripplanner.domain.model.WeatherCondition.UNKNOWN
import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherConditionTest {

    /** The table from the Open-Meteo documentation. */
    private val expected = mapOf(
        CLEAR to listOf(0),
        MAINLY_CLEAR to listOf(1),
        PARTLY_CLOUDY to listOf(2),
        OVERCAST to listOf(3),
        FOG to listOf(45, 48),
        DRIZZLE to listOf(51, 53, 55),
        FREEZING_DRIZZLE to listOf(56, 57),
        RAIN to listOf(61, 63, 65),
        FREEZING_RAIN to listOf(66, 67),
        SNOW to listOf(71, 73, 75, 77),
        RAIN_SHOWERS to listOf(80, 81, 82),
        SNOW_SHOWERS to listOf(85, 86),
        THUNDERSTORM to listOf(95, 97),
        THUNDERSTORM_WITH_HAIL to listOf(96, 99),
    )

    @Test
    fun `every documented weather code has the correct condition`() {
        expected.forEach { (condition, codes) ->
            codes.forEach { code ->
                assertEquals("Weather code $code", condition, WeatherCondition.fromCode(code))
            }
        }
    }

    @Test
    fun `an unknown weather code does not crash the app`() {
        assertEquals(UNKNOWN, WeatherCondition.fromCode(1000))
        assertEquals(UNKNOWN, WeatherCondition.fromCode(-1))
    }
}
