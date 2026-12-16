package com.example.weathertripplanner.domain.model

/** A city with its position on the map. Open-Meteo needs the latitude and the longitude. */
data class City(
    val id: String,
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
)

/** Cities that the user can choose from on the "Add city" screen. */
object PredefinedCities {

    val all: List<City> = listOf(
        City("astana", "Astana", "Kazakhstan", latitude = 51.1694, longitude = 71.4491),
        City("almaty", "Almaty", "Kazakhstan", latitude = 43.2389, longitude = 76.8897),
        City("uralsk", "Uralsk", "Kazakhstan", latitude = 51.2333, longitude = 51.3667),
        City("shymkent", "Shymkent", "Kazakhstan", latitude = 42.3417, longitude = 69.5901),
        City("karaganda", "Karaganda", "Kazakhstan", latitude = 49.8047, longitude = 73.1094),
        City("aktobe", "Aktobe", "Kazakhstan", latitude = 50.2839, longitude = 57.1670),
        City("london", "London", "United Kingdom", latitude = 51.5074, longitude = -0.1278),
        City("tokyo", "Tokyo", "Japan", latitude = 35.6762, longitude = 139.6503),
    )

    /** Returns cities whose name or country contains [query]. An empty query returns every city. */
    fun search(query: String): List<City> {
        val text = query.trim()
        if (text.isEmpty()) return all
        return all.filter { city ->
            city.name.contains(text, ignoreCase = true) ||
                city.country.contains(text, ignoreCase = true)
        }
    }
}
