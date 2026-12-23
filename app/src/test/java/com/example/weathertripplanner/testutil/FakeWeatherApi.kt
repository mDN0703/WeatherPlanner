package com.example.weathertripplanner.testutil

import com.example.weathertripplanner.data.remote.ForecastResponseDto
import com.example.weathertripplanner.data.remote.WeatherApi

/** Тест «интернеттің» не жауап беретінін өзі шешеді. */
class FakeWeatherApi(
    var answer: suspend () -> ForecastResponseDto,
) : WeatherApi {

    var requestCount = 0
        private set

    /** Карта сұраған әр топтағы жерлердің саны. */
    val batchSizes = mutableListOf<Int>()

    /** Картаның жауабын өзгерту керек болса, тест осыны ауыстырады. */
    var batchAnswer: suspend (size: Int) -> List<ForecastResponseDto?> = { size ->
        List(size) { answer() }
    }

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

    override suspend fun getForecasts(
        latitudes: String,
        longitudes: String,
        current: String,
        daily: String,
        timezone: String,
        forecastDays: Int,
    ): List<ForecastResponseDto?> {
        val size = latitudes.split(",").size
        batchSizes += size
        return batchAnswer(size)
    }
}
