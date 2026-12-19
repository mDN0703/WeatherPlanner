package com.example.weathertripplanner.data.remote

import com.google.gson.annotations.SerializedName

/*
 * DTO = Data Transfer Object. Бұл кластардың пішіні Open-Meteo жіберетін JSON-мен бірдей.
 *
 * Барлық өріс null бола алады, өйткені интернеттен келген дерекке сене беруге болмайды.
 * Қолданба деректі пайдаланбас бұрын WeatherMapper.kt оны тексереді.
 */

data class ForecastResponseDto(
    @SerializedName("timezone") val timezone: String?,
    @SerializedName("current") val current: CurrentWeatherDto?,
    @SerializedName("hourly") val hourly: HourlyForecastDto?,
    @SerializedName("daily") val daily: DailyForecastDto?,
)

data class CurrentWeatherDto(
    @SerializedName("temperature_2m") val temperature: Double?,
    @SerializedName("relative_humidity_2m") val relativeHumidity: Double?,
    @SerializedName("apparent_temperature") val apparentTemperature: Double?,
    @SerializedName("precipitation") val precipitation: Double?,
    @SerializedName("weather_code") val weatherCode: Int?,
    @SerializedName("wind_speed_10m") val windSpeed: Double?,
)

/** Open-Meteo әр мән үшін бөлек тізім жібереді. 0-индекс – бірінші сағат, 1-индекс – екінші... */
data class HourlyForecastDto(
    @SerializedName("time") val times: List<String?>?,
    @SerializedName("temperature_2m") val temperatures: List<Double?>?,
    @SerializedName("weather_code") val weatherCodes: List<Int?>?,
    @SerializedName("precipitation_probability") val precipitationProbabilities: List<Double?>?,
    /** 1 – күндіз, 0 – түн. */
    @SerializedName("is_day") val isDay: List<Int?>?,
)

/** Мұнда да әр мән бөлек тізім: 0-индекс – бірінші күн. */
data class DailyForecastDto(
    @SerializedName("time") val dates: List<String?>?,
    @SerializedName("weather_code") val weatherCodes: List<Int?>?,
    @SerializedName("temperature_2m_max") val maxTemperatures: List<Double?>?,
    @SerializedName("temperature_2m_min") val minTemperatures: List<Double?>?,
    @SerializedName("precipitation_probability_max") val precipitationProbabilities: List<Double?>?,
    @SerializedName("wind_speed_10m_max") val maxWindSpeeds: List<Double?>?,
)
