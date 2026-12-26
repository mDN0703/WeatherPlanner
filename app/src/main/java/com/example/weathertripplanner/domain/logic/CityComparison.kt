package com.example.weathertripplanner.domain.logic

import com.example.weathertripplanner.domain.model.City
import com.example.weathertripplanner.domain.model.CityWeather
import com.example.weathertripplanner.domain.model.DailyForecast
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

/** Қалалар қай күндер бойынша салыстырылады. */
enum class ComparePeriod { TODAY, WEEKEND, WEEK }

/** Бір қаланың нәтижесі. [days] ешқашан бос болмайды. */
data class CityRank(
    val city: City,
    val days: List<DailyForecast>,
    /** Күндердің орташа ұпайы, 0-ден 100-ге дейін. */
    val score: Int,
) {
    val rating: DayRating get() = TripAdvisor.rate(score)

    val bestDay: DailyForecast get() = checkNotNull(TripAdvisor.bestDay(days))

    val goodDayCount: Int get() = days.count { TripAdvisor.rate(it) == DayRating.GOOD }
}

/** [ranked] – ең жақсы қаладан басталады, [withoutForecast] – бұл күндерге болжамы жоқ қалалар. */
data class CityComparisonResult(
    val ranked: List<CityRank>,
    val withoutForecast: List<City>,
)

/**
 * Сақталған қалалардың қайсысында ауа райы жақсы екенін анықтайды.
 * Әр күнге ұпайды TripAdvisor береді, мұнда тек күндер таңдалып, орташа ұпай есептеледі.
 */
object CityComparison {

    fun compare(
        cities: List<CityWeather>,
        period: ComparePeriod,
        now: Instant = Instant.now(),
    ): CityComparisonResult {
        val ranked = cities.mapNotNull { rank(it, period, now) }
            // Ұпай тең болса, қалалар сақталған ретімен қалады.
            .sortedByDescending { it.score }
        val rankedIds = ranked.map { it.city.id }.toSet()
        return CityComparisonResult(
            ranked = ranked,
            withoutForecast = cities.map { it.city }.filter { it.id !in rankedIds },
        )
    }

    /** Кезеңнің күндері. Жексенбіде «демалыс» – тек бүгін, өйткені сенбі өтіп кетті. */
    fun dates(period: ComparePeriod, today: LocalDate): List<LocalDate> = when (period) {
        ComparePeriod.TODAY -> listOf(today)
        ComparePeriod.WEEKEND -> if (today.dayOfWeek == DayOfWeek.SUNDAY) {
            listOf(today)
        } else {
            val saturday = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY))
            listOf(saturday, saturday.plusDays(1))
        }
        ComparePeriod.WEEK -> List(DAYS_IN_WEEK) { today.plusDays(it.toLong()) }
    }

    private fun rank(weather: CityWeather, period: ComparePeriod, now: Instant): CityRank? {
        val forecast = weather.forecast ?: return null
        // Әр қаланың «бүгіні» өз уақытымен алынады.
        val dates = dates(period, forecast.today(now))
        val days = forecast.daily.filter { it.date in dates }.sortedBy { it.date }
        if (days.isEmpty()) return null
        return CityRank(
            city = weather.city,
            days = days,
            score = days.map { TripAdvisor.score(it) }.average().roundToInt(),
        )
    }

    private const val DAYS_IN_WEEK = 7
}
