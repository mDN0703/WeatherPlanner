package com.example.weathertripplanner.data.repository

import com.example.weathertripplanner.domain.logic.CityComparison
import com.example.weathertripplanner.domain.logic.CityComparisonResult
import com.example.weathertripplanner.domain.logic.ComparePeriod
import java.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Сақталған қалалардың ауа райын салыстырады.
 *
 * Жаңа сұраныс жіберілмейді: болжам Room-нан алынады, сондықтан салыстыру интернетсіз де істейді.
 * Қала қосылса, жойылса немесе ауа райы жаңарса, Flow жаңа нәтиже жібереді.
 */
class CompareRepository(
    private val weatherRepository: WeatherRepository,
    private val clock: Clock = Clock.systemUTC(),
) {

    fun observeComparison(period: ComparePeriod): Flow<CityComparisonResult> =
        weatherRepository.observeSavedCities()
            .map { cities -> CityComparison.compare(cities, period, clock.instant()) }
            .distinctUntilChanged()
}
