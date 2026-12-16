package com.example.weathertripplanner.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/*
 * Domain models: the data that the app works with.
 * They know nothing about Retrofit, Room or Compose.
 * Temperatures are always in Celsius here. The UI converts them if the user prefers Fahrenheit.
 */

/** Weather at this moment. */
data class CurrentWeather(
    val temperatureC: Double,
    val apparentTemperatureC: Double,
    val humidityPercent: Int,
    val precipitationMm: Double,
    val windSpeedKmh: Double,
    val condition: WeatherCondition,
)

/** Forecast for one day. */
data class DailyForecast(
    val date: LocalDate,
    val minTemperatureC: Double,
    val maxTemperatureC: Double,
    val condition: WeatherCondition,
    /** Null when Open-Meteo does not know the probability for this day. */
    val precipitationProbabilityPercent: Int?,
    val windSpeedKmh: Double,
)

/** One complete answer from the weather service. */
data class Forecast(
    val timeZone: ZoneId,
    val current: CurrentWeather,
    val daily: List<DailyForecast>,
)

/** A saved city together with its saved forecast. [forecast] is null until the first download. */
data class CityWeather(
    val city: City,
    val forecast: Forecast?,
    val updatedAt: Instant?,
)

/** Simple weather types. Every type has its own text and icon in the UI. */
enum class WeatherCondition {
    CLEAR,
    MAINLY_CLEAR,
    PARTLY_CLOUDY,
    OVERCAST,
    FOG,
    DRIZZLE,
    FREEZING_DRIZZLE,
    RAIN,
    FREEZING_RAIN,
    SNOW,
    RAIN_SHOWERS,
    SNOW_SHOWERS,
    THUNDERSTORM,
    THUNDERSTORM_WITH_HAIL,
    UNKNOWN;

    companion object {
        /**
         * Converts a WMO weather code (a number used by Open-Meteo) into a [WeatherCondition].
         * The full table is in docs/API.md.
         */
        fun fromCode(code: Int): WeatherCondition = when (code) {
            0 -> CLEAR
            1 -> MAINLY_CLEAR
            2 -> PARTLY_CLOUDY
            3 -> OVERCAST
            45, 48 -> FOG
            51, 53, 55 -> DRIZZLE
            56, 57 -> FREEZING_DRIZZLE
            61, 63, 65 -> RAIN
            66, 67 -> FREEZING_RAIN
            71, 73, 75, 77 -> SNOW
            80, 81, 82 -> RAIN_SHOWERS
            85, 86 -> SNOW_SHOWERS
            95, 97 -> THUNDERSTORM
            96, 99 -> THUNDERSTORM_WITH_HAIL
            else -> UNKNOWN
        }
    }
}

enum class TemperatureUnit {
    CELSIUS,
    FAHRENHEIT;

    /** Converts a Celsius value into this unit. */
    fun fromCelsius(celsius: Double): Double = when (this) {
        CELSIUS -> celsius
        FAHRENHEIT -> celsius * 9 / 5 + 32
    }
}

/** Why a weather update did not work. The UI turns each reason into a friendly message. */
enum class WeatherError {
    NO_INTERNET,
    TIMEOUT,
    SERVER,
    INVALID_DATA,
    CITY_NOT_SAVED,
    UNKNOWN,
}
