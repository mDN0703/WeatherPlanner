package com.example.weathertripplanner.ui

import com.example.weathertripplanner.domain.model.TemperatureUnit
import com.example.weathertripplanner.ui.format.formatDateRange
import com.example.weathertripplanner.ui.format.formatFullDay
import com.example.weathertripplanner.ui.format.formatTemperature
import com.example.weathertripplanner.ui.format.windSpeedMetersPerSecond
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

/** Экрандағы мәтіндердің пішінін тексереді. */
class FormattersTest {

    @Test
    fun `temperature is rounded and has a real minus sign`() {
        assertEquals("−3°", formatTemperature(-3.4, TemperatureUnit.CELSIUS))
        assertEquals("0°", formatTemperature(-0.3, TemperatureUnit.CELSIUS))
        assertEquals("22°", formatTemperature(21.6, TemperatureUnit.CELSIUS))
        assertEquals("70°", formatTemperature(21.0, TemperatureUnit.FAHRENHEIT))
    }

    @Test
    fun `wind is converted from kilometers per hour to meters per second`() {
        assertEquals(5, windSpeedMetersPerSecond(18.0))
        assertEquals(0, windSpeedMetersPerSecond(0.0))
    }

    @Test
    fun `dates are in Kazakh`() {
        assertEquals("Сенбі, 19 желтоқсан", formatFullDay(LocalDate.of(2026, 12, 19)))
    }

    @Test
    fun `date range is short when both days are in one month`() {
        val start = LocalDate.of(2026, 12, 18)

        assertEquals("18–21 желтоқсан", formatDateRange(start, LocalDate.of(2026, 12, 21)))
        assertEquals("18 желтоқсан – 4 қаңтар", formatDateRange(start, LocalDate.of(2027, 1, 4)))
        assertEquals("18 желтоқсан", formatDateRange(start, start))
    }
}
