package com.example.weathertripplanner.domain.model

import kotlin.math.abs

/** Қала және оның картадағы орны. Open-Meteo-ға ендік (latitude) пен бойлық (longitude) керек. */
data class City(
    val id: String,
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    /** Облыс немесе штат. Аттас қалаларды ажыратуға көмектеседі. */
    val region: String? = null,
) {
    /**
     * Екі жазба бір қаланы білдіре ме?
     * Әр дереккөзде координаталар сәл өзгеше болады, сондықтан шамамен 6 км айырмашылыққа рұқсат.
     */
    fun isSamePlace(other: City): Boolean =
        abs(latitude - other.latitude) < SAME_PLACE_DEGREES &&
            abs(longitude - other.longitude) < SAME_PLACE_DEGREES

    private companion object {
        const val SAME_PLACE_DEGREES = 0.06
    }
}

/** Дайын қалалар тізімі. Ол интернетсіз де жұмыс істейді. */
object PredefinedCities {

    /** Қала және оның басқа тілдердегі атаулары. Іздеу барлық атау бойынша жүреді. */
    private class Entry(val city: City, vararg val otherNames: String)

    private val entries = listOf(
        Entry(City("astana", "Астана", "Қазақстан", 51.1694, 71.4491), "Astana"),
        Entry(City("almaty", "Алматы", "Қазақстан", 43.2389, 76.8897), "Almaty"),
        Entry(City("uralsk", "Орал", "Қазақстан", 51.2333, 51.3667), "Uralsk", "Oral", "Уральск"),
        Entry(City("shymkent", "Шымкент", "Қазақстан", 42.3417, 69.5901), "Shymkent"),
        Entry(
            City("karaganda", "Қарағанды", "Қазақстан", 49.8047, 73.1094),
            "Karaganda", "Караганда",
        ),
        Entry(City("aktobe", "Ақтөбе", "Қазақстан", 50.2839, 57.1670), "Aktobe", "Актобе"),
        Entry(City("london", "Лондон", "Ұлыбритания", 51.5074, -0.1278), "London"),
        Entry(City("tokyo", "Токио", "Жапония", 35.6762, 139.6503), "Tokyo"),
    )

    val all: List<City> = entries.map { it.city }

    /** Атауында немесе елінде [query] бар қалаларды қайтарады. Бос сұраныс – барлық қала. */
    fun search(query: String): List<City> {
        val text = query.trim()
        if (text.isEmpty()) return all
        return entries
            .filter { entry ->
                val words = listOf(entry.city.name, entry.city.country) + entry.otherNames
                words.any { it.contains(text, ignoreCase = true) }
            }
            .map { it.city }
    }
}
