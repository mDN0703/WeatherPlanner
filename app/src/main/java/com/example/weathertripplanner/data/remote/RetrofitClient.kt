package com.example.weathertripplanner.data.remote

import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/** Open-Meteo-мен сөйлесетін объектілерді жасайды. */
object RetrofitClient {

    const val FORECAST_URL = "https://api.open-meteo.com/"
    const val GEOCODING_URL = "https://geocoding-api.open-meteo.com/"

    private const val CONNECT_TIMEOUT_SECONDS = 10L
    private const val READ_TIMEOUT_SECONDS = 15L

    /** @param enableLogging әр сұранысты Logcat-қа жазады. Тек debug нұсқасында қосылады. */
    fun createHttpClient(enableLogging: Boolean): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)

        if (enableLogging) {
            val logging = HttpLoggingInterceptor()
            logging.level = HttpLoggingInterceptor.Level.BASIC
            builder.addInterceptor(logging)
        }
        return builder.build()
    }

    /** Тесттер [baseUrl] орнына жергілікті MockWebServer мекенжайын береді. */
    fun createWeatherApi(client: OkHttpClient, baseUrl: String = FORECAST_URL): WeatherApi =
        createRetrofit(client, baseUrl).create(WeatherApi::class.java)

    fun createGeocodingApi(client: OkHttpClient, baseUrl: String = GEOCODING_URL): GeocodingApi =
        createRetrofit(client, baseUrl).create(GeocodingApi::class.java)

    private fun createRetrofit(client: OkHttpClient, baseUrl: String): Retrofit =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
}
