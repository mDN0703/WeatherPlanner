package com.example.weathertripplanner.testutil

import com.example.weathertripplanner.data.remote.GeocodingApi
import com.example.weathertripplanner.data.remote.GeocodingResponseDto

class FakeGeocodingApi(
    var answer: suspend () -> GeocodingResponseDto,
) : GeocodingApi {
    val searchedNames = mutableListOf<String>()

    override suspend fun searchCities(
        name: String, count: Int, language: String, format: String,
    ): GeocodingResponseDto {
        searchedNames += name
        return answer()
    }
}
