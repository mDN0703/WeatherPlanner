package com.example.weathertripplanner.data.mapper

import com.example.weathertripplanner.data.local.CityEntity
import com.example.weathertripplanner.data.local.CityWithWeather
import com.example.weathertripplanner.data.local.CurrentWeatherEntity
import com.example.weathertripplanner.data.local.HourlyWeatherEntity
import com.example.weathertripplanner.data.local.TripWithCity
import com.example.weathertripplanner.data.local.WeatherEntity
import com.example.weathertripplanner.data.remote.CurrentWeatherDto
import com.example.weathertripplanner.data.remote.DailyForecastDto
import com.example.weathertripplanner.data.remote.ForecastResponseDto
import com.example.weathertripplanner.data.remote.HourlyForecastDto
import com.example.weathertripplanner.domain.model.City
import com.example.weathertripplanner.domain.model.CityWeather
import com.example.weathertripplanner.domain.model.CurrentWeather
import com.example.weathertripplanner.domain.model.DailyForecast
import com.example.weathertripplanner.domain.model.Forecast
import com.example.weathertripplanner.domain.model.HourlyForecast
import com.example.weathertripplanner.domain.model.Trip
import com.example.weathertripplanner.domain.model.WeatherCondition
import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.roundToInt

/*
 * Mapper-лер деректі бір модельден екіншісіне көшіреді:
 *
 *   интернет:  DTO    -> домендік модель -> entity -> Room
 *   экран:     entity -> домендік модель -> UI
 */

/** Сервер жауап берді, бірақ жауапта пайдалануға жарайтын болжам жоқ. */
class InvalidWeatherDataException(message: String) : Exception(message)

// ---------- DTO -> домендік модель ----------

/** @throws InvalidWeatherDataException маңызды дерек жоқ болса. */
fun ForecastResponseDto.toForecast(): Forecast {
    val currentWeather = current?.toCurrentWeather()
        ?: throw InvalidWeatherDataException("Current weather is missing")

    val days = daily?.toDailyForecasts().orEmpty()
    if (days.isEmpty()) throw InvalidWeatherDataException("Daily forecast is missing")

    return Forecast(
        timeZone = parseTimeZone(timezone),
        current = currentWeather,
        // Сағаттық болжам – қосымша дерек. Ол болмаса да, қалған ауа райын көрсетеміз.
        hourly = hourly?.toHourlyForecasts().orEmpty(),
        daily = days,
    )
}

/** Маңызды мәндердің бірі жоқ болса, null қайтарады. */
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

/** Бөлек тізімдерді сағаттар тізіміне біріктіреді. Мәні толық емес сағаттар өткізіліп жіберіледі. */
private fun HourlyForecastDto.toHourlyForecasts(): List<HourlyForecast> {
    return times.orEmpty().mapIndexedNotNull { index, timeText ->
        HourlyForecast(
            time = parseDateTime(timeText) ?: return@mapIndexedNotNull null,
            temperatureC = temperatures?.getOrNull(index) ?: return@mapIndexedNotNull null,
            condition = WeatherCondition.fromCode(
                weatherCodes?.getOrNull(index) ?: return@mapIndexedNotNull null,
            ),
            precipitationProbabilityPercent = precipitationProbabilities
                ?.getOrNull(index)
                ?.roundToInt(),
            isDay = isDay?.getOrNull(index) != 0,
        )
    }
}

/** Бөлек тізімдерді күндер тізіміне біріктіреді. Мәні толық емес күндер өткізіліп жіберіледі. */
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

private fun parseDateTime(text: String?): LocalDateTime? =
    try {
        text?.let(LocalDateTime::parse)
    } catch (_: DateTimeException) {
        null
    }

internal fun parseTimeZone(text: String?): ZoneId =
    try {
        ZoneId.of(text.orEmpty())
    } catch (_: DateTimeException) {
        ZoneId.systemDefault()
    }

// ---------- Домендік модель -> entity ----------

fun City.toEntity(addedAt: Instant): CityEntity = CityEntity(
    id = id,
    name = name,
    country = country,
    region = region,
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

fun Forecast.toHourlyEntities(cityId: String): List<HourlyWeatherEntity> = hourly.map { hour ->
    HourlyWeatherEntity(
        cityId = cityId,
        time = hour.time.toString(),
        temperature = hour.temperatureC,
        weatherCondition = hour.condition,
        precipitationProbability = hour.precipitationProbabilityPercent,
        isDay = hour.isDay,
    )
}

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

// ---------- entity -> домендік модель ----------

fun CityEntity.toCity(): City = City(
    id = id,
    name = name,
    country = country,
    region = region,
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
                hourly = hourly.sortedBy { it.time }.map { it.toHourlyForecast() },
                daily = daily.sortedBy { it.date }.map { it.toDailyForecast() },
            )
        },
        updatedAt = savedCurrent?.let { Instant.ofEpochMilli(it.updatedAt) },
    )
}

fun TripWithCity.toTrip(): Trip = Trip(
    id = trip.id,
    startDate = LocalDate.parse(trip.startDate),
    endDate = LocalDate.parse(trip.endDate),
    note = trip.note,
    destination = city.toCityWeather(),
    list = trip.list,
    isFavorite = trip.isFavorite,
)

private fun CurrentWeatherEntity.toCurrentWeather(): CurrentWeather = CurrentWeather(
    temperatureC = temperature,
    apparentTemperatureC = apparentTemperature,
    humidityPercent = humidity,
    precipitationMm = precipitation,
    windSpeedKmh = windSpeed,
    condition = weatherCondition,
)

private fun HourlyWeatherEntity.toHourlyForecast(): HourlyForecast = HourlyForecast(
    time = LocalDateTime.parse(time),
    temperatureC = temperature,
    condition = weatherCondition,
    precipitationProbabilityPercent = precipitationProbability,
    isDay = isDay,
)

private fun WeatherEntity.toDailyForecast(): DailyForecast = DailyForecast(
    date = LocalDate.parse(date),
    minTemperatureC = minTemperature,
    maxTemperatureC = maxTemperature,
    condition = weatherCondition,
    precipitationProbabilityPercent = precipitationProbability,
    windSpeedKmh = windSpeed,
)
