package com.example.weathertripplanner.domain

import com.example.weathertripplanner.domain.logic.DayRating
import com.example.weathertripplanner.domain.logic.PackingItem
import com.example.weathertripplanner.domain.logic.TripAdvisor
import com.example.weathertripplanner.domain.model.WeatherCondition
import com.example.weathertripplanner.domain.model.DailyForecast
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Сапарға берілетін кеңестердің ережелерін тексереді. */
class TripAdvisorTest {

    @Test
    fun `warm clear calm day gets the highest score`() {
        assertEquals(100, TripAdvisor.score(day()))
        assertEquals(DayRating.GOOD, TripAdvisor.rate(day()))
    }

    @Test
    fun `clear frosty day is fair and a snowstorm is poor`() {
        val frostyDay = day(min = -18.0, max = -10.0)
        val snowstorm = day(
            min = -12.0,
            max = -6.0,
            condition = WeatherCondition.SNOW,
            rainPercent = 90,
            windKmh = 45.0,
        )

        assertEquals(DayRating.FAIR, TripAdvisor.rate(frostyDay))
        assertEquals(DayRating.POOR, TripAdvisor.rate(snowstorm))
    }

    @Test
    fun `rain, wind, heat and cold make the score lower`() {
        val best = TripAdvisor.score(day())

        assertTrue(TripAdvisor.score(day(rainPercent = 50)) < best)
        assertTrue(TripAdvisor.score(day(windKmh = 35.0)) < best)
        assertTrue(TripAdvisor.score(day(max = 38.0)) < best)
        assertTrue(TripAdvisor.score(day(max = 2.0)) < best)
        assertTrue(TripAdvisor.score(day(condition = WeatherCondition.THUNDERSTORM)) < best)
    }

    @Test
    fun `score is always between 0 and 100`() {
        val worstDay = day(
            max = 60.0,
            condition = WeatherCondition.THUNDERSTORM_WITH_HAIL,
            rainPercent = 100,
            windKmh = 200.0,
        )

        assertEquals(0, TripAdvisor.score(worstDay))
        assertEquals(100, TripAdvisor.score(day(rainPercent = null, windKmh = 0.0)))
    }

    @Test
    fun `best day has the highest score and the earlier day wins a draw`() {
        val days = listOf(
            day(date = "2026-06-01", condition = WeatherCondition.RAIN, rainPercent = 80),
            day(date = "2026-06-02"),
            day(date = "2026-06-03"),
        )

        assertEquals(LocalDate.of(2026, 6, 2), TripAdvisor.bestDay(days)?.date)
        assertNull(TripAdvisor.bestDay(emptyList()))
    }

    @Test
    fun `packing list for a snowy frost`() {
        val days = listOf(day(min = -19.0, max = -12.0, condition = WeatherCondition.SNOW, rainPercent = 70))

        assertEquals(
            listOf(
                PackingItem.WARM_JACKET,
                PackingItem.HAT_AND_GLOVES,
                PackingItem.WATERPROOF_SHOES,
            ),
            TripAdvisor.packingList(days),
        )
    }

    @Test
    fun `packing list for a cool rainy and windy trip`() {
        val days = listOf(
            day(min = 4.0, max = 9.0, condition = WeatherCondition.RAIN, windKmh = 40.0),
            day(min = 5.0, max = 12.0),
        )

        assertEquals(
            listOf(
                PackingItem.LIGHT_JACKET,
                PackingItem.UMBRELLA,
                PackingItem.WINDBREAKER,
                PackingItem.SUNGLASSES,
            ),
            TripAdvisor.packingList(days),
        )
    }

    @Test
    fun `packing list for a hot trip`() {
        assertEquals(
            listOf(PackingItem.SUNGLASSES, PackingItem.WATER_BOTTLE),
            TripAdvisor.packingList(listOf(day(min = 18.0, max = 33.0))),
        )
        assertTrue(TripAdvisor.packingList(emptyList()).isEmpty())
    }
}

private fun day(
    date: String = "2026-06-01",
    min: Double = 14.0,
    max: Double = 22.0,
    condition: WeatherCondition = WeatherCondition.CLEAR,
    rainPercent: Int? = 0,
    windKmh: Double = 10.0,
) = DailyForecast(LocalDate.parse(date), min, max, condition, rainPercent, windKmh)