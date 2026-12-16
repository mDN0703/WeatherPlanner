package com.example.weathertripplanner.data

import com.example.weathertripplanner.data.local.CityWithWeather
import com.example.weathertripplanner.data.mapper.InvalidWeatherDataException
import com.example.weathertripplanner.data.mapper.toCityWeather
import com.example.weathertripplanner.data.mapper.toCurrentEntity
import com.example.weathertripplanner.data.mapper.toDailyEntities
import com.example.weathertripplanner.data.mapper.toEntity
import com.example.weathertripplanner.data.mapper.toForecast
import com.example.weathertripplanner.domain.model.CurrentWeather
import com.example.weathertripplanner.domain.model.DailyForecast
import com.example.weathertripplanner.domain.model.WeatherCondition
import com.example.weathertripplanner.testutil.TestData
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class WeatherMapperTest {

    @Test
    fun `current weather is converted from DTO to domain model`() {
        val forecast = TestData.forecastDto().toForecast()

        assertEquals(ZoneId.of("Asia/Almaty"), forecast.timeZone)
        assertEquals(
            CurrentWeather(
                temperatureC = -3.4,
                apparentTemperatureC = -7.9,
                humidityPercent = 81,
                precipitationMm = 0.2,
                windSpeedKmh = 9.7,
                condition = WeatherCondition.SNOW,
            ),
            forecast.current,
        )
    }

    @Test
    fun `lists from the API are joined into 7 days`() {
        val days = TestData.forecastDto().toForecast().daily

        assertEquals(7, days.size)
        assertEquals(
            DailyForecast(
                date = LocalDate.of(2026, 1, 15),
                minTemperatureC = -0.7,
                maxTemperatureC = 4.8,
                condition = WeatherCondition.RAIN,
                precipitationProbabilityPercent = 74,
                windSpeedKmh = 14.0,
            ),
            days[5],
        )
    }

    @Test
    fun `missing precipitation probability becomes null and the day is kept`() {
        val lastDay = TestData.forecastDto().toForecast().daily.last()

        assertEquals(LocalDate.of(2026, 1, 16), lastDay.date)
        assertNull(lastDay.precipitationProbabilityPercent)
    }

    @Test
    fun `a day without temperature is skipped`() {
        val dto = TestData.forecastDto()
        val brokenDaily = dto.daily!!.copy(
            maxTemperatures = listOf(null, 0.5, 2.1, 3.0, 1.4, 4.8, 6.6),
        )

        val days = dto.copy(daily = brokenDaily).toForecast().daily

        assertEquals(6, days.size)
        assertEquals(LocalDate.of(2026, 1, 11), days.first().date)
    }

    @Test
    fun `an answer without current or daily weather is rejected`() {
        val dto = TestData.forecastDto()

        assertThrows(InvalidWeatherDataException::class.java) {
            dto.copy(current = null).toForecast()
        }
        assertThrows(InvalidWeatherDataException::class.java) {
            dto.copy(daily = null).toForecast()
        }
        assertThrows(InvalidWeatherDataException::class.java) {
            dto.copy(daily = dto.daily!!.copy(dates = emptyList())).toForecast()
        }
    }

    @Test
    fun `nothing is lost when a forecast goes to the database and back`() {
        val forecast = TestData.forecastDto().toForecast()
        val savedAt = Instant.parse("2026-01-10T04:15:00Z")
        val row = CityWithWeather(
            city = TestData.almaty.toEntity(addedAt = savedAt),
            current = forecast.toCurrentEntity(TestData.almaty.id, updatedAt = savedAt),
            // Room does not promise the order of rows in a relation.
            daily = forecast.toDailyEntities(TestData.almaty.id).reversed(),
        )

        val result = row.toCityWeather()

        assertEquals(TestData.almaty, result.city)
        assertEquals(forecast, result.forecast)
        assertEquals(savedAt, result.updatedAt)
    }
}
