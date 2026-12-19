package com.example.weathertripplanner.data.mapper

import com.example.weathertripplanner.data.remote.GeocodingCityDto
import com.example.weathertripplanner.data.remote.GeocodingResponseDto
import com.example.weathertripplanner.domain.model.City
import java.util.Locale

private val KAZAKH: Locale = Locale.forLanguageTag("kk")

/** Іздеу жауабын қалалар тізіміне айналдырады. Толық емес жазбалар өткізіліп жіберіледі. */
fun GeocodingResponseDto.toCities(): List<City> =
    results.orEmpty().mapNotNull { it?.toCity() }

private fun GeocodingCityDto.toCity(): City? {
    val cityName = name?.takeIf { it.isNotBlank() } ?: return null
    return City(
        id = "geo-${id ?: return null}",
        name = cityName,
        country = countryNameInKazakh(countryCode) ?: country.orEmpty(),
        latitude = latitude ?: return null,
        longitude = longitude ?: return null,
        // "Мәскеу, Мәскеу" сияқты қайталануды болдырмаймыз.
        region = region?.takeIf { it.isNotBlank() && it != cityName },
    )
}

/** Мысалы: "FR" -> "Франция". Елдердің қазақша атаулары Android жүйесінің өзінде бар. */
private fun countryNameInKazakh(code: String?): String? {
    if (code == null || !code.matches(Regex("[A-Za-z]{2}"))) return null
    val name = Locale.Builder().setRegion(code).build().getDisplayCountry(KAZAKH)
    return name.takeIf { it.isNotBlank() && !it.equals(code, ignoreCase = true) }
}
