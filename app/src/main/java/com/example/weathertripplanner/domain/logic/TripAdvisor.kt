package com.example.weathertripplanner.domain.logic

import com.example.weathertripplanner.domain.model.DailyForecast
import com.example.weathertripplanner.domain.model.WeatherCondition
import kotlin.math.max

private val WeatherCondition.isSunny: Boolean
    get() = this == WeatherCondition.CLEAR || this == WeatherCondition.MAINLY_CLEAR

private val WeatherCondition.isSnowy: Boolean
    get() = this == WeatherCondition.SNOW || this == WeatherCondition.SNOW_SHOWERS

private val WeatherCondition.isStormy: Boolean
    get() = this == WeatherCondition.THUNDERSTORM || this == WeatherCondition.THUNDERSTORM_WITH_HAIL

private val WeatherCondition.isRainy: Boolean
    get() = this in setOf(
        WeatherCondition.DRIZZLE, WeatherCondition.FREEZING_DRIZZLE,
        WeatherCondition.RAIN, WeatherCondition.FREEZING_RAIN, WeatherCondition.RAIN_SHOWERS,
    ) || isStormy

/** Күннің серуенге қаншалықты қолайлы екені. */
enum class DayRating { GOOD, FAIR, POOR }

/** Сөмкеге салатын заттар. Мәтіндері мен иконкалары UI қабатында. */
enum class PackingItem {
    WARM_JACKET,
    LIGHT_JACKET,
    HAT_AND_GLOVES,
    UMBRELLA,
    WATERPROOF_SHOES,
    WINDBREAKER,
    SUNGLASSES,
    WATER_BOTTLE,
}

/**
 * Болжамға қарап сапарға кеңес береді.
 *
 * Мұнда интернет те, дерекқор да, Android та жоқ – тек есептеу.
 * Сондықтан бұл класты unit тестпен тексеру өте оңай.
 */
object TripAdvisor {

    /**
     * Күнге 0-ден 100-ге дейін ұпай береді. Басында 100 ұпай, жайсыз ауа райы үшін ұпай азаяды:
     * суық немесе аптап ыстық, жауын-шашын ықтималдығы, қатты жел, қар, жаңбыр, найзағай.
     */
    fun score(day: DailyForecast): Int {
        val tooCold = COMFORT_MIN_C - day.maxTemperatureC
        val tooHot = day.maxTemperatureC - COMFORT_MAX_C
        val temperaturePenalty = (max(max(tooCold, tooHot), 0.0) * 2).coerceAtMost(40.0)

        val rainPenalty = (day.precipitationProbabilityPercent ?: 0) * 0.3
        val windPenalty = (day.windSpeedKmh - CALM_WIND_KMH).coerceIn(0.0, 20.0)

        val condition = day.condition
        val conditionPenalty = when {
            condition.isStormy -> 30.0
            condition.isSnowy -> 15.0
            condition.isRainy -> 10.0
            else -> 0.0
        }

        val score = 100 - temperaturePenalty - rainPenalty - windPenalty - conditionPenalty
        return score.toInt().coerceIn(0, 100)
    }

    fun rate(day: DailyForecast): DayRating = rate(score(day))

    /** Ұпайды бағаға айналдырады. Бірнеше күннің орташа ұпайына да жарайды. */
    fun rate(score: Int): DayRating = when {
        score >= 70 -> DayRating.GOOD
        score >= 45 -> DayRating.FAIR
        else -> DayRating.POOR
    }

    /** Ұпайы ең жоғары күн. Ұпайлары тең болса, ертерек күн таңдалады. */
    fun bestDay(days: List<DailyForecast>): DailyForecast? = days.maxByOrNull { score(it) }

    /** Сапардың барлық күніне қарап, не алу керек екенін шешеді. */
    fun packingList(days: List<DailyForecast>): List<PackingItem> {
        if (days.isEmpty()) return emptyList()

        val coldest = days.minOf { it.minTemperatureC }
        val warmest = days.maxOf { it.maxTemperatureC }
        val hasSnow = days.any { it.condition.isSnowy }
        val hasRain = days.any { day ->
            val probability = day.precipitationProbabilityPercent ?: 0
            day.condition.isRainy || (probability >= 50 && !day.condition.isSnowy)
        }

        return buildList {
            if (coldest <= 0) add(PackingItem.WARM_JACKET)
            if (coldest > 0 && coldest < 12) add(PackingItem.LIGHT_JACKET)
            if (coldest <= -5) add(PackingItem.HAT_AND_GLOVES)
            if (hasRain) add(PackingItem.UMBRELLA)
            if (hasSnow) add(PackingItem.WATERPROOF_SHOES)
            if (days.any { it.windSpeedKmh >= STRONG_WIND_KMH }) add(PackingItem.WINDBREAKER)
            if (days.any { it.condition.isSunny && it.maxTemperatureC >= 10 }) {
                add(PackingItem.SUNGLASSES)
            }
            if (warmest >= 25) add(PackingItem.WATER_BOTTLE)
        }
    }

    /** Күндізгі ең жоғары температура осы аралықта болса, серуенге жайлы деп есептейміз. */
    private const val COMFORT_MIN_C = 12.0
    private const val COMFORT_MAX_C = 27.0
    private const val CALM_WIND_KMH = 20.0
    private const val STRONG_WIND_KMH = 35.0
}
