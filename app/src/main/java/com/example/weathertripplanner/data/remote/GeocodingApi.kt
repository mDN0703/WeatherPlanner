package com.example.weathertripplanner.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

/** Open-Meteo-ның қала іздеу сервисі: атауы бойынша қаланың координаталарын табады. */
interface GeocodingApi {

    @GET("v1/search")
    suspend fun searchCities(
        @Query("name") name: String,
        @Query("count") count: Int = 10,
        @Query("language") language: String = LANGUAGE,
        @Query("format") format: String = "json",
    ): GeocodingResponseDto

    companion object {
        /**
         * Сервистің құжатында қазақ тілі көрсетілмеген, ал аударма болмаса ол ағылшынша атау қайтарады.
         * Сондықтан қала атауларын кириллицамен аламыз. Елдің атауын қазақшаға GeocodingMapper аударады.
         */
        const val LANGUAGE = "ru"
    }
}
