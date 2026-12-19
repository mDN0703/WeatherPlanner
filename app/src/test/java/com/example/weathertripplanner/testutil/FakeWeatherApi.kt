package com.example.weathertripplanner.testutil

import com.example.weathertripplanner.data.remote.ForecastResponseDto
import com.example.weathertripplanner.data.remote.WeatherApi

/** Lets a ViewModel test decide what "the internet" answers. */
class FakeWeatherApi(
    var answer: suspend () -> ForecastResponseDto,
) : WeatherApi {

    var requestCount = 0
        private set

    override suspend fun getForecast(
        latitude: Double,
        longitude: Double,
        current: String,
        hourly: String,
        daily: String,
        timezone: String,
        forecastDays: Int,
    ): ForecastResponseDto {
        requestCount++
        return answer()
    }
}
