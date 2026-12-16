package com.example.weathertripplanner.data.remote

import com.example.weathertripplanner.data.mapper.InvalidWeatherDataException
import com.example.weathertripplanner.domain.model.WeatherError
import com.google.gson.JsonParseException
import com.google.gson.stream.MalformedJsonException
import java.io.EOFException
import java.io.IOException
import java.io.InterruptedIOException
import retrofit2.HttpException

/**
 * Finds out what went wrong while loading the weather.
 *
 * The order matters: some exceptions are special kinds of IOException,
 * so they must be checked before the general IOException.
 */
fun Throwable.toWeatherError(): WeatherError = when (this) {
    // The answer came, but it is not correct JSON or important data is missing.
    is InvalidWeatherDataException,
    is JsonParseException,
    is MalformedJsonException,
    is EOFException,
    is KotlinNullPointerException, // Retrofit throws it when the answer has no body.
    -> WeatherError.INVALID_DATA

    // The server was too slow. SocketTimeoutException is a kind of InterruptedIOException.
    is InterruptedIOException -> WeatherError.TIMEOUT

    // The server answered with an error code, for example 404, 429 or 500.
    is HttpException -> WeatherError.SERVER

    // Any other connection problem: no Wi-Fi, no mobile data, DNS error...
    is IOException -> WeatherError.NO_INTERNET

    else -> WeatherError.UNKNOWN
}
