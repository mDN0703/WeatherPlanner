package com.example.weathertripplanner.data.mapper

import com.example.weathertripplanner.data.local.CityEntity
import com.example.weathertripplanner.data.local.CityWithWeather
import com.example.weathertripplanner.data.local.CurrentWeatherEntity
import com.example.weathertripplanner.data.local.WeatherEntity
import com.example.weathertripplanner.data.remote.CurrentWeatherDto
import com.example.weathertripplanner.data.remote.DailyForecastDto
import com.example.weathertripplanner.data.remote.ForecastResponseDto
import com.example.weathertripplanner.domain.model.City
import com.example.weathertripplanner.domain.model.CityWeather
import com.example.weathertripplanner.domain.model.CurrentWeather
import com.example.weathertripplanner.domain.model.DailyForecast
import com.example.weathertripplanner.domain.model.Forecast
import com.example.weathertripplanner.domain.model.WeatherCondition
import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

/*
 * Mappers copy data from one model to another:
 *
 *   internet:  DTO    -> domain model -> entity -> Room
 *   screen:    entity -> domain model -> UI
 */

/** The server answered, but the answer does not contain a usable forecast. */
class InvalidWeatherDataException(message: String) : Exception(message)

// ---------- DTO -> domain ----------

/** @throws InvalidWeatherDataException if important data is missing. */
fun ForecastResponseDto.toForecast(): Forecast {
    val currentWeather = current?.toCurrentWeather()
        ?: throw InvalidWeatherDataException("Current weather is missing")

    val days = daily?.toDailyForecasts().orEmpty()
    if (days.isEmpty()) throw InvalidWeatherDataException("Daily forecast is missing")

    return Forecast(
        timeZone = parseTimeZone(timezone),
        current = currentWeather,
        daily = days,
    )
}

/** Returns null if one of the important values is missing. */
private fun CurrentWeatherDto.toCurrentWeather(): CurrentWeather? {
    return CurrentWeather(
        temperatureC = temperature ?: return null,
        apparentTemperatureC = apparentTemperature ?: return null,
        humidityPercent = relativeHumidity?.roundToInt() ?: return null,
        precipitationMm = precipitation ?: return null,
        windSpeedKmh = windSpeed ?: return null,
        condition = WeatherCondition.fromCode(weatherCode ?: return null),
    )
}

/** Joins the separate lists into one list of days. Days with missing values are skipped. */
private fun DailyForecastDto.toDailyForecasts(): List<DailyForecast> {
    return dates.orEmpty().mapIndexedNotNull { index, dateText ->
        DailyForecast(
            date = parseDate(dateText) ?: return@mapIndexedNotNull null,
            minTemperatureC = minTemperatures?.getOrNull(index) ?: return@mapIndexedNotNull null,
            maxTemperatureC = maxTemperatures?.getOrNull(index) ?: return@mapIndexedNotNull null,
            condition = WeatherCondition.fromCode(
                weatherCodes?.getOrNull(index) ?: return@mapIndexedNotNull null,
            ),
            precipitationProbabilityPercent = precipitationProbabilities
                ?.getOrNull(index)
                ?.roundToInt(),
            windSpeedKmh = maxWindSpeeds?.getOrNull(index) ?: return@mapIndexedNotNull null,
        )
    }
}

private fun parseDate(text: String?): LocalDate? =
    try {
        text?.let(LocalDate::parse)
    } catch (_: DateTimeException) {
        null
    }

private fun parseTimeZone(text: String?): ZoneId =
    try {
        ZoneId.of(text.orEmpty())
    } catch (_: DateTimeException) {
        ZoneId.systemDefault()
    }

// ---------- domain -> entity ----------

fun City.toEntity(addedAt: Instant): CityEntity = CityEntity(
    id = id,
    name = name,
    country = country,
    latitude = latitude,
    longitude = longitude,
    addedAt = addedAt.toEpochMilli(),
)

fun Forecast.toCurrentEntity(cityId: String, updatedAt: Instant): CurrentWeatherEntity =
    CurrentWeatherEntity(
        cityId = cityId,
        temperature = current.temperatureC,
        apparentTemperature = current.apparentTemperatureC,
        humidity = current.humidityPercent,
        precipitation = current.precipitationMm,
        windSpeed = current.windSpeedKmh,
        weatherCondition = current.condition,
        timeZone = timeZone.id,
        updatedAt = updatedAt.toEpochMilli(),
    )

fun Forecast.toDailyEntities(cityId: String): List<WeatherEntity> = daily.map { day ->
    WeatherEntity(
        cityId = cityId,
        date = day.date.toString(),
        minTemperature = day.minTemperatureC,
        maxTemperature = day.maxTemperatureC,
        weatherCondition = day.condition,
        precipitationProbability = day.precipitationProbabilityPercent,
        windSpeed = day.windSpeedKmh,
    )
}

// ---------- entity -> domain ----------

fun CityEntity.toCity(): City = City(
    id = id,
    name = name,
    country = country,
    latitude = latitude,
    longitude = longitude,
)

fun CityWithWeather.toCityWeather(): CityWeather {
    val savedCurrent = current
    return CityWeather(
        city = city.toCity(),
        forecast = savedCurrent?.let { entity ->
            Forecast(
                timeZone = parseTimeZone(entity.timeZone),
                current = entity.toCurrentWeather(),
                daily = daily.sortedBy { it.date }.map { it.toDailyForecast() },
            )
        },
        updatedAt = savedCurrent?.let { Instant.ofEpochMilli(it.updatedAt) },
    )
}

private fun CurrentWeatherEntity.toCurrentWeather(): CurrentWeather = CurrentWeather(
    temperatureC = temperature,
    apparentTemperatureC = apparentTemperature,
    humidityPercent = humidity,
    precipitationMm = precipitation,
    windSpeedKmh = windSpeed,
    condition = weatherCondition,
)

private fun WeatherEntity.toDailyForecast(): DailyForecast = DailyForecast(
    date = LocalDate.parse(date),
    minTemperatureC = minTemperature,
    maxTemperatureC = maxTemperature,
    condition = weatherCondition,
    precipitationProbabilityPercent = precipitationProbability,
    windSpeedKmh = windSpeed,
)
