package com.example.weathertripplanner.data.remote

import com.google.gson.annotations.SerializedName

/** Қала іздеу сервисінің жауабы. Ештеңе табылмаса, results өрісі болмауы мүмкін. */
data class GeocodingResponseDto(
    @SerializedName("results") val results: List<GeocodingCityDto?>?,
)

data class GeocodingCityDto(
    @SerializedName("id") val id: Long?,
    @SerializedName("name") val name: String?,
    @SerializedName("latitude") val latitude: Double?,
    @SerializedName("longitude") val longitude: Double?,
    @SerializedName("country") val country: String?,
    /** Елдің екі әріптік коды, мысалы "KZ". */
    @SerializedName("country_code") val countryCode: String?,
    /** Облыс немесе штат. */
    @SerializedName("admin1") val region: String?,
)
