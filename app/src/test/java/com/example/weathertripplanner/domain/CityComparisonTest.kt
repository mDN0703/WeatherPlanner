package com.example.weathertripplanner.domain

import com.example.weathertripplanner.domain.logic.CityComparison
import com.example.weathertripplanner.domain.logic.ComparePeriod
import com.example.weathertripplanner.domain.logic.DayRating
import com.example.weathertripplanner.domain.model.City
import com.example.weathertripplanner.domain.model.CityWeather
import com.example.weathertripplanner.domain.model.CurrentWeather
import com.example.weathertripplanner.domain.model.DailyForecast
import com.example.weathertripplanner.domain.model.Forecast
import com.example.weathertripplanner.domain.model.WeatherCondition
import com.example.weathertripplanner.testutil.TestData
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Қалаларды салыстыру ережелері. 2026 жылғы 1 маусым – дүйсенбі. */
class CityComparisonTest {

    private val almaty = TestData.almaty
    private val tokyo = TestData.tokyo
    private val monday = Instant.parse("2026-06-01T06:00:00Z")

    private fun weather(city: City, vararg days: DailyForecast, zone: String = "UTC") = CityWeather(
        city = city,
        forecast = Forecast(
            timeZone = ZoneId.of(zone),
            current = CurrentWeather(20.0, 20.0, 50, 0.0, 5.0, WeatherCondition.CLEAR),
            hourly = emptyList(),
            daily = days.toList(),
        ),
        updatedAt = monday,
    )

    private fun storm(date: String) =
        TestData.day(date, condition = WeatherCondition.THUNDERSTORM, rainPercent = 100)

    @Test
    fun `city with better weather is first`() {
        val result = CityComparison.compare(
            listOf(weather(almaty, storm("2026-06-01")), weather(tokyo, TestData.day())),
            ComparePeriod.TODAY,
            monday,
        )

        assertEquals(listOf(tokyo, almaty), result.ranked.map { it.city })
        assertEquals(listOf(100, 40), result.ranked.map { it.score })
        assertEquals(listOf(DayRating.GOOD, DayRating.POOR), result.ranked.map { it.rating })
    }

    @Test
    fun `equal cities keep the saved order`() {
        val cities = listOf(weather(tokyo, TestData.day()), weather(almaty, TestData.day()))

        val result = CityComparison.compare(cities, ComparePeriod.TODAY, monday)

        assertEquals(listOf(tokyo, almaty), result.ranked.map { it.city })
    }

    @Test
    fun `week uses the average score and finds the best day`() {
        val city = weather(
            almaty,
            storm("2026-06-01"),
            TestData.day("2026-06-02"),
            TestData.day("2026-06-08", max = 45.0),
        )

        val rank = CityComparison.compare(listOf(city), ComparePeriod.WEEK, monday).ranked.single()

        // 8 маусым жеті күнге кірмейді, сондықтан екі күн ғана саналады: (40 + 100) / 2.
        assertEquals(2, rank.days.size)
        assertEquals(70, rank.score)
        assertEquals(1, rank.goodDayCount)
        assertEquals(LocalDate.parse("2026-06-02"), rank.bestDay.date)
    }

    @Test
    fun `weekend is the next Saturday and Sunday`() {
        fun weekend(today: String) =
            CityComparison.dates(ComparePeriod.WEEKEND, LocalDate.parse(today)).map { it.toString() }

        assertEquals(listOf("2026-06-06", "2026-06-07"), weekend("2026-06-01"))
        assertEquals(listOf("2026-06-06", "2026-06-07"), weekend("2026-06-06"))
        assertEquals(listOf("2026-06-07"), weekend("2026-06-07"))
    }

    @Test
    fun `every city uses its own today`() {
        // UTC бойынша 1 маусым 20:00, ал Токиода 2 маусым басталып кетті.
        val evening = Instant.parse("2026-06-01T20:00:00Z")
        val days = arrayOf(TestData.day("2026-06-01"), TestData.day("2026-06-02"))
        val cities = listOf(
            weather(almaty, *days),
            weather(tokyo, *days, zone = "Asia/Tokyo"),
        )

        val result = CityComparison.compare(cities, ComparePeriod.TODAY, evening)

        assertEquals(
            listOf("2026-06-01", "2026-06-02"),
            result.ranked.map { it.days.single().date.toString() },
        )
    }

    @Test
    fun `cities without a forecast for these days are listed separately`() {
        val cities = listOf(
            CityWeather(almaty, forecast = null, updatedAt = null),
            weather(tokyo, TestData.day("2026-05-20")),
        )

        val result = CityComparison.compare(cities, ComparePeriod.WEEK, monday)

        assertTrue(result.ranked.isEmpty())
        assertEquals(listOf(almaty, tokyo), result.withoutForecast)
    }
}
