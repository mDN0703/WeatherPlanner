package com.example.weathertripplanner.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/*
 * Домендік модельдер – қолданба жұмыс істейтін деректер.
 * Олар Retrofit, Room және Compose туралы ештеңе білмейді.
 * Мұнда температура әрқашан Цельсиймен, жел км/сағ өлшемімен сақталады.
 * Экранға шығарар кезде оларды UI түрлендіреді.
 */

/** Дәл қазіргі ауа райы. */
data class CurrentWeather(
    val temperatureC: Double,
    val apparentTemperatureC: Double,
    val humidityPercent: Int,
    val precipitationMm: Double,
    val windSpeedKmh: Double,
    val condition: WeatherCondition,
)

/** Бір сағаттың болжамы. [time] – қаланың жергілікті уақыты. */
data class HourlyForecast(
    val time: LocalDateTime,
    val temperatureC: Double,
    val condition: WeatherCondition,
    val precipitationProbabilityPercent: Int?,
    val isDay: Boolean,
)

/** Бір күннің болжамы. */
data class DailyForecast(
    val date: LocalDate,
    val minTemperatureC: Double,
    val maxTemperatureC: Double,
    val condition: WeatherCondition,
    /** Open-Meteo бұл күннің ықтималдығын білмесе, null болады. */
    val precipitationProbabilityPercent: Int?,
    val windSpeedKmh: Double,
)

/** Ауа райы сервисінің бір толық жауабы. */
data class Forecast(
    val timeZone: ZoneId,
    val current: CurrentWeather,
    val hourly: List<HourlyForecast>,
    val daily: List<DailyForecast>,
) {
    /** «Бүгін» – телефондағы емес, осы қаладағы бүгінгі күн. Токиода ертеңгі күн басталып кетуі мүмкін. */
    fun today(now: Instant = Instant.now()): LocalDate = now.atZone(timeZone).toLocalDate()

    /** Бүгінгі күннің болжамы. Сақталған болжам ескі болса, null қайтарады. */
    fun todayForecast(now: Instant = Instant.now()): DailyForecast? =
        daily.find { it.date == today(now) }

    /** Қазіргі сағаттан бастап келесі [count] сағат. Өтіп кеткен сағаттар көрсетілмейді. */
    fun nextHours(now: Instant = Instant.now(), count: Int = 24): List<HourlyForecast> {
        val currentHour = now.atZone(timeZone).toLocalDateTime().truncatedTo(ChronoUnit.HOURS)
        return hourly.filter { it.time >= currentHour }.take(count)
    }

    /** Қалада қазір күндіз бе? Сағаттық болжам болмаса, күндіз деп есептейміз. */
    fun isDayNow(now: Instant = Instant.now()): Boolean =
        nextHours(now, count = 1).firstOrNull()?.isDay ?: true
}

/** Сақталған қала және оның сақталған болжамы. Бірінші жүктеуге дейін [forecast] null болады. */
data class CityWeather(
    val city: City,
    val forecast: Forecast?,
    val updatedAt: Instant?,
)

/** Ауа райының қарапайым түрлері. Әр түрдің өз мәтіні мен иконкасы бар. */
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

    val isSunny: Boolean get() = this == CLEAR || this == MAINLY_CLEAR

    val isRainy: Boolean
        get() = this in setOf(
            DRIZZLE, FREEZING_DRIZZLE, RAIN, FREEZING_RAIN, RAIN_SHOWERS,
            THUNDERSTORM, THUNDERSTORM_WITH_HAIL,
        )

    val isSnowy: Boolean get() = this == SNOW || this == SNOW_SHOWERS

    val isStormy: Boolean get() = this == THUNDERSTORM || this == THUNDERSTORM_WITH_HAIL

    companion object {
        /**
         * WMO ауа райы кодын (Open-Meteo жіберетін сан) [WeatherCondition] мәніне айналдырады.
         * Толық кесте docs/API.md файлында.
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

    /** Цельсий мәнін осы бірлікке айналдырады. */
    fun fromCelsius(celsius: Double): Double = when (this) {
        CELSIUS -> celsius
        FAHRENHEIT -> celsius * 9 / 5 + 32
    }
}

/** Жаңарту неге сәтсіз болды. UI әр себепті түсінікті хабарламаға айналдырады. */
enum class WeatherError {
    NO_INTERNET,
    TIMEOUT,
    SERVER,
    INVALID_DATA,
    CITY_NOT_SAVED,
    UNKNOWN,
}
