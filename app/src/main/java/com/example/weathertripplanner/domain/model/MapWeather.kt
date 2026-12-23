package com.example.weathertripplanner.domain.model

import java.time.Instant
import java.util.Locale
import kotlin.math.abs

/** Ауа райы картасындағы бір жердің сақталған болжамы. */
data class MapWeather(val forecast: Forecast, val updatedAt: Instant)

/** Картада не көрсету керек. */
enum class MapLayer { TEMPERATURE, PRECIPITATION, WIND }

/**
 * Картада бос жер басылғанда сол нүкте де «қала» сияқты қаралады.
 * Координата 0,1°-қа (шамамен 10 км) дейін дөңгелектенеді: болжамға бұл дәлдік жеткілікті.
 */
object MapPoints {

    private const val ID_PREFIX = "point"

    fun at(latitude: Double, longitude: Double): City {
        val lat = Math.round(latitude * 10) / 10.0
        val lon = Math.round(longitude * 10) / 10.0
        return City(
            id = "${ID_PREFIX}_${lat}_$lon",
            name = "${degrees(lat)} ${if (lat >= 0) "с.е." else "о.е."}, " +
                "${degrees(lon)} ${if (lon >= 0) "ш.б." else "б.б."}",
            country = "",
            latitude = lat,
            longitude = lon,
        )
    }

    /** Бұл – қала емес, картадан басылған нүкте ме? */
    fun isPoint(city: City): Boolean = city.id.startsWith(ID_PREFIX + "_")

    private fun degrees(value: Double): String =
        String.format(Locale.ROOT, "%.1f°", abs(value)).replace('.', ',')
}
