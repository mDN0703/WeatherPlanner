package com.example.weathertripplanner.data.remote

import com.google.gson.annotations.SerializedName

/*
 * DTO = Data Transfer Object. These classes have the same shape as the JSON from Open-Meteo.
 *
 * Every field can be null, because we cannot trust data that comes from the internet.
 * WeatherMapper.kt checks the fields before the app uses them.
 */

data class ForecastResponseDto(
    @SerializedName("timezone") val timezone: String?,
    @SerializedName("current") val current: CurrentWeatherDto?,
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

/** Open-Meteo sends one list per value. Index 0 is the first day, index 1 is the second day... */
data class DailyForecastDto(
    @SerializedName("time") val dates: List<String?>?,
    @SerializedName("weather_code") val weatherCodes: List<Int?>?,
    @SerializedName("temperature_2m_max") val maxTemperatures: List<Double?>?,
    @SerializedName("temperature_2m_min") val minTemperatures: List<Double?>?,
    @SerializedName("precipitation_probability_max") val precipitationProbabilities: List<Double?>?,
    @SerializedName("wind_speed_10m_max") val maxWindSpeeds: List<Double?>?,
)
