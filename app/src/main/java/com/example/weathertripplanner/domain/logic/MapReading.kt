package com.example.weathertripplanner.domain.logic

import com.example.weathertripplanner.domain.model.Forecast
import com.example.weathertripplanner.domain.model.MapLayer
import com.example.weathertripplanner.domain.model.WeatherCondition
import java.time.Instant

/** Бір жердің картаға шығатын мәндері: таңдалған күн үшін. */
data class MapReading(
    val temperatureC: Double,
    val condition: WeatherCondition,
    val precipitationPercent: Int,
    val windKmh: Double,
) {
    fun valueOf(layer: MapLayer): Double = when (layer) {
        MapLayer.TEMPERATURE -> temperatureC
        MapLayer.PRECIPITATION -> precipitationPercent.toDouble()
        MapLayer.WIND -> windKmh
    }
}

/**
 * Картаға қай мәндерді шығару керегін анықтайды.
 *
 * @param daysFromToday 0 – дәл қазіргі ауа райы, 1 – ертеңгі күннің ең жоғары температурасы, т.б.
 * @return болжам ескіріп, бұл күн онда болмаса, null.
 */
fun Forecast.mapReading(daysFromToday: Int, now: Instant): MapReading? {
    // «Бүгін» әр қалада өз уақытымен есептеледі: Токиода ертеңгі күн ертерек басталады.
    val date = today(now).plusDays(daysFromToday.toLong())
    val day = daily.find { it.date == date } ?: return null
    val precipitation = day.precipitationProbabilityPercent ?: 0
    return if (daysFromToday == 0) {
        MapReading(current.temperatureC, current.condition, precipitation, current.windSpeedKmh)
    } else {
        MapReading(day.maxTemperatureC, day.condition, precipitation, day.windSpeedKmh)
    }
}
