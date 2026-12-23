package com.example.weathertripplanner.data.mapper

import com.example.weathertripplanner.data.local.MapCurrentEntity
import com.example.weathertripplanner.data.local.MapDailyEntity
import com.example.weathertripplanner.data.local.MapPlaceWeather
import com.example.weathertripplanner.domain.model.CurrentWeather
import com.example.weathertripplanner.domain.model.DailyForecast
import com.example.weathertripplanner.domain.model.Forecast
import com.example.weathertripplanner.domain.model.MapWeather
import java.time.Instant
import java.time.LocalDate

/* Карта деректерін домендік модель мен Room entity арасында көшіреді. */

fun Forecast.toMapCurrentEntity(placeId: String, updatedAt: Instant) = MapCurrentEntity(
    placeId = placeId,
    temperature = current.temperatureC,
    apparentTemperature = current.apparentTemperatureC,
    humidity = current.humidityPercent,
    precipitation = current.precipitationMm,
    windSpeed = current.windSpeedKmh,
    weatherCondition = current.condition,
    timeZone = timeZone.id,
    updatedAt = updatedAt.toEpochMilli(),
)

fun Forecast.toMapDailyEntities(placeId: String): List<MapDailyEntity> = daily.map { day ->
    MapDailyEntity(
        placeId = placeId,
        date = day.date.toString(),
        minTemperature = day.minTemperatureC,
        maxTemperature = day.maxTemperatureC,
        weatherCondition = day.condition,
        precipitationProbability = day.precipitationProbabilityPercent,
        windSpeed = day.windSpeedKmh,
    )
}

fun MapPlaceWeather.toMapWeather(): MapWeather = MapWeather(
    forecast = Forecast(
        timeZone = parseTimeZone(current.timeZone),
        current = CurrentWeather(
            temperatureC = current.temperature,
            apparentTemperatureC = current.apparentTemperature,
            humidityPercent = current.humidity,
            precipitationMm = current.precipitation,
            windSpeedKmh = current.windSpeed,
            condition = current.weatherCondition,
        ),
        // Картаға сағаттық болжам жүктелмейді.
        hourly = emptyList(),
        daily = daily.sortedBy { it.date }.map { day ->
            DailyForecast(
                date = LocalDate.parse(day.date),
                minTemperatureC = day.minTemperature,
                maxTemperatureC = day.maxTemperature,
                condition = day.weatherCondition,
                precipitationProbabilityPercent = day.precipitationProbability,
                windSpeedKmh = day.windSpeed,
            )
        },
    ),
    updatedAt = Instant.ofEpochMilli(current.updatedAt),
)
