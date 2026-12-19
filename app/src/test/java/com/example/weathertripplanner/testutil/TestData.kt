package com.example.weathertripplanner.testutil

import com.example.weathertripplanner.data.remote.ForecastResponseDto
import com.example.weathertripplanner.data.remote.GeocodingResponseDto
import com.example.weathertripplanner.domain.model.City
import com.example.weathertripplanner.domain.model.PredefinedCities
import com.google.gson.Gson

/** Data that is used only in tests. The JSON has the same format as a real Open-Meteo answer. */
object TestData {

    val almaty: City = PredefinedCities.all.first { it.id == "almaty" }
    val tokyo: City = PredefinedCities.all.first { it.id == "tokyo" }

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
