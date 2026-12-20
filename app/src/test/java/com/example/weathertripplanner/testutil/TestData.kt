package com.example.weathertripplanner.testutil

import com.example.weathertripplanner.data.remote.ForecastResponseDto
import com.example.weathertripplanner.data.remote.GeocodingResponseDto
import com.example.weathertripplanner.domain.model.City
import com.example.weathertripplanner.domain.model.DailyForecast
import com.example.weathertripplanner.domain.model.PredefinedCities
import com.example.weathertripplanner.domain.model.WeatherCondition
import com.google.gson.Gson
import java.time.LocalDate

/** Data that is used only in tests. The JSON has the same format as a real Open-Meteo answer. */
object TestData {

    val almaty: City = PredefinedCities.all.first { it.id == "almaty" }
    val tokyo: City = PredefinedCities.all.first { it.id == "tokyo" }

    /** Бір күннің болжамы. Тестке маңызды мәндер ғана жазылады, қалғаны – жайлы күн. */
    fun day(
        date: String = "2026-06-01",
        min: Double = 14.0,
        max: Double = 22.0,
        condition: WeatherCondition = WeatherCondition.CLEAR,
        rainPercent: Int? = 0,
        windKmh: Double = 10.0,
    ) = DailyForecast(
        date = LocalDate.parse(date),
        minTemperatureC = min,
        maxTemperatureC = max,
        condition = condition,
        precipitationProbabilityPercent = rainPercent,
        windSpeedKmh = windKmh,
    )

    fun citiesJson(): String =
        checkNotNull(javaClass.classLoader?.getResourceAsStream("cities.json"))
            .bufferedReader().use { it.readText() }

    fun citiesDto(): GeocodingResponseDto =
        Gson().fromJson(citiesJson(), GeocodingResponseDto::class.java)

    fun forecastJson(): String =
        checkNotNull(javaClass.classLoader?.getResourceAsStream("forecast.json"))
            .bufferedReader()
            .use { it.readText() }

    fun forecastDto(json: String = forecastJson()): ForecastResponseDto =
        Gson().fromJson(json, ForecastResponseDto::class.java)
}
