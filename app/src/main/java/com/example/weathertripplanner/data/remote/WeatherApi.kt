package com.example.weathertripplanner.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

/** Open-Meteo болжам API-ін сипаттайды. Желімен жұмыс істейтін нағыз кодты Retrofit жазады. */
interface WeatherApi {

    @GET("v1/forecast")
    suspend fun getForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = CURRENT_FIELDS,
        @Query("hourly") hourly: String = HOURLY_FIELDS,
        @Query("daily") daily: String = DAILY_FIELDS,
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") forecastDays: Int = 7,
    ): ForecastResponseDto

    /**
     * Бірнеше жердің ауа райы бір сұраныспен: координаталар үтір арқылы жазылады.
     * Жауап – тізім, оның реті сұраныстағы координаталар ретімен бірдей.
     * Картаға сағаттық болжам керек емес, сондықтан ол сұралмайды.
     *
     * Бір ғана координата берілсе, сервис тізім емес, жалғыз объект қайтарады.
     * Ондайда [getForecast] қолдану керек.
     */
    @GET("v1/forecast")
    suspend fun getForecasts(
        @Query("latitude") latitudes: String,
        @Query("longitude") longitudes: String,
        @Query("current") current: String = CURRENT_FIELDS,
        @Query("daily") daily: String = DAILY_FIELDS,
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") forecastDays: Int = 7,
    ): List<ForecastResponseDto?>

    companion object {
        const val CURRENT_FIELDS =
            "temperature_2m,relative_humidity_2m,apparent_temperature," +
                "precipitation,weather_code,wind_speed_10m"

        const val HOURLY_FIELDS =
            "temperature_2m,weather_code,precipitation_probability,is_day"

        const val DAILY_FIELDS =
            "weather_code,temperature_2m_max,temperature_2m_min," +
                "precipitation_probability_max,wind_speed_10m_max"
    }
}
