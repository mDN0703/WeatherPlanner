package com.example.weathertripplanner.data.repository

import com.example.weathertripplanner.domain.logic.ClothingItem
import com.example.weathertripplanner.domain.logic.Outfit
import com.example.weathertripplanner.domain.logic.OutfitAdvisor
import java.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Сақталған ауа райын киім кеңесіне айналдырады.
 *
 * Жаңа сұраныс жіберілмейді: дерек Room-нан алынады, сондықтан кеңес интернетсіз де шығады.
 * Ауа райы жаңарса, Flow жаңа кеңес жібереді.
 */
class OutfitRepository(
    private val weatherRepository: WeatherRepository,
    private val tripRepository: TripRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
) {

    /** Осы қалада дәл қазір не киген дұрыс. Ауа райы әлі жүктелмесе, null жібереді. */
    fun observeOutfitNow(cityId: String): Flow<Outfit?> =
        weatherRepository.observeCityWeather(cityId)
            .map { weather ->
                weather?.forecast?.let { forecast ->
                    OutfitAdvisor.forNow(forecast.current, forecast.todayForecast(clock.instant()))
                }
            }
            .distinctUntilChanged()

    /** Сапардың барлық күніне керек киім. Бұл күндерге болжам әлі шықпаса, тізім бос болады. */
    fun observeTripClothes(tripId: Long): Flow<List<ClothingItem>> =
        tripRepository.observeTrip(tripId)
            .map { trip -> OutfitAdvisor.forTrip(trip?.forecastDays().orEmpty()) }
            .distinctUntilChanged()
}
