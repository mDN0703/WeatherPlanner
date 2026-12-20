package com.example.weathertripplanner.domain.logic

import com.example.weathertripplanner.domain.model.CurrentWeather
import com.example.weathertripplanner.domain.model.DailyForecast
import com.example.weathertripplanner.domain.model.WeatherCondition
import kotlin.math.min
import kotlin.math.pow

/** Киім дененің қай бөлігіне киіледі. Экранда киімдер осы ретпен тұрады. */
enum class BodyPart { HEAD, TOP, BOTTOM, FEET, EXTRA }

/** Киімдер мен керек заттар. Мәтіндері мен иконкалары UI қабатында. */
enum class ClothingItem(val bodyPart: BodyPart) {
    WARM_HAT(BodyPart.HEAD),
    LIGHT_HAT(BodyPart.HEAD),
    CAP(BodyPart.HEAD),

    T_SHIRT(BodyPart.TOP),
    LONG_SLEEVE(BodyPart.TOP),
    SWEATER(BodyPart.TOP),
    WARM_SWEATER(BodyPart.TOP),
    LIGHT_JACKET(BodyPart.TOP),
    RAINCOAT(BodyPart.TOP),
    WARM_JACKET(BodyPart.TOP),
    DOWN_JACKET(BodyPart.TOP),

    SHORTS(BodyPart.BOTTOM),
    LIGHT_PANTS(BodyPart.BOTTOM),
    JEANS(BodyPart.BOTTOM),
    WARM_PANTS(BodyPart.BOTTOM),
    THERMAL_UNDERWEAR(BodyPart.BOTTOM),

    SANDALS(BodyPart.FEET),
    SNEAKERS(BodyPart.FEET),
    CLOSED_SHOES(BodyPart.FEET),
    WATERPROOF_BOOTS(BodyPart.FEET),
    WINTER_BOOTS(BodyPart.FEET),

    GLOVES(BodyPart.EXTRA),
    SCARF(BodyPart.EXTRA),
    UMBRELLA(BodyPart.EXTRA),
    SUNGLASSES(BodyPart.EXTRA),
    SUNSCREEN(BodyPart.EXTRA),
    WATER_BOTTLE(BodyPart.EXTRA),
}

/** Ауа райы денсаулыққа қауіпті болуы мүмкін жағдайлар. */
enum class WeatherWarning { EXTREME_COLD, EXTREME_HEAT, STORM, STRONG_WIND, ICE }

/** Киім таңдауға әсер ететін мәндер. Қазіргі ауа райынан да, күндік болжамнан да алынады. */
data class OutfitWeather(
    /** Ең суық сәтте ауа қалай сезіледі. Жылы киім осыған қарап таңдалады. */
    val coldestFeelsLikeC: Double,
    /** Ең жылы сәттегі температура. */
    val warmestC: Double,
    val condition: WeatherCondition,
    val precipitationPercent: Int,
    val windKmh: Double,
)

/** Дайын кеңес: не кию керек және неден сақ болу керек. */
data class Outfit(
    val weather: OutfitWeather,
    val items: List<ClothingItem>,
    val warnings: List<WeatherWarning>,
)

/**
 * Ауа райына қарап киім таңдайды.
 *
 * [TripAdvisor] сияқты, мұнда да Android, интернет және дерекқор жоқ – тек ережелер.
 * Сондықтан кеңес интернетсіз де дайын болады.
 */
object OutfitAdvisor {

    /** Дәл қазір далаға шығуға арналған киім. Open-Meteo сезілетін температураны өзі береді. */
    fun forNow(current: CurrentWeather, today: DailyForecast?): Outfit = advise(
        OutfitWeather(
            coldestFeelsLikeC = current.apparentTemperatureC,
            warmestC = current.temperatureC,
            condition = current.condition,
            precipitationPercent = today?.precipitationProbabilityPercent ?: 0,
            windKmh = current.windSpeedKmh,
        ),
    )

    /**
     * Бүкіл күнге арналған киім.
     *
     * Адам далаға көбіне күндіз шығады, ал ең төмен температура таң алдында болады.
     * Сондықтан ең төмен мен ең жоғары температураның ортасын аламыз.
     */
    fun forDay(day: DailyForecast): Outfit {
        val coolHours = (day.minTemperatureC + day.maxTemperatureC) / 2
        return advise(
            OutfitWeather(
                coldestFeelsLikeC = feelsLike(coolHours, day.windSpeedKmh / 2),
                warmestC = day.maxTemperatureC,
                condition = day.condition,
                precipitationPercent = day.precipitationProbabilityPercent ?: 0,
                windKmh = day.windSpeedKmh,
            ),
        )
    }

    /** Бүкіл сапарға: әр күннің киімі бір тізімге қайталанбай жиналады. */
    fun forTrip(days: List<DailyForecast>): List<ClothingItem> =
        days.flatMap { forDay(it).items }.distinct().sorted()

    fun advise(weather: OutfitWeather): Outfit {
        val cold = weather.coldestFeelsLikeC
        val rain = weather.expectsRain()
        val snow = weather.condition.isSnowy

        val items = buildList {
            // Бас
            when {
                cold < 2 -> add(ClothingItem.WARM_HAT)
                cold < 8 -> add(ClothingItem.LIGHT_HAT)
                weather.condition.isSunny && weather.warmestC >= 24 -> add(ClothingItem.CAP)
            }

            // Үстіңгі киім: суық болған сайын қабат көбейеді.
            when {
                cold >= 20 -> add(ClothingItem.T_SHIRT)
                cold >= 14 -> {
                    add(ClothingItem.T_SHIRT)
                    add(ClothingItem.LONG_SLEEVE)
                }
                cold >= 8 -> {
                    add(ClothingItem.LONG_SLEEVE)
                    if (!rain) add(ClothingItem.LIGHT_JACKET)
                }
                cold >= 0 -> {
                    add(ClothingItem.SWEATER)
                    add(ClothingItem.WARM_JACKET)
                }
                else -> {
                    add(ClothingItem.WARM_SWEATER)
                    add(if (cold >= -8) ClothingItem.WARM_JACKET else ClothingItem.DOWN_JACKET)
                }
            }
            if (rain && cold >= 8) add(ClothingItem.RAINCOAT)

            // Шалбар
            when {
                cold >= 24 && !rain -> add(ClothingItem.SHORTS)
                cold >= 18 -> add(ClothingItem.LIGHT_PANTS)
                cold >= -3 -> add(ClothingItem.JEANS)
                else -> {
                    add(ClothingItem.WARM_PANTS)
                    if (cold < -12) add(ClothingItem.THERMAL_UNDERWEAR)
                }
            }

            // Аяқ киім
            add(
                when {
                    cold < -3 -> ClothingItem.WINTER_BOOTS
                    rain || snow -> ClothingItem.WATERPROOF_BOOTS
                    cold < 8 -> ClothingItem.CLOSED_SHOES
                    cold >= 24 -> ClothingItem.SANDALS
                    else -> ClothingItem.SNEAKERS
                },
            )

            // Қосымша заттар
            if (cold < -2) add(ClothingItem.GLOVES)
            if (cold < 3) add(ClothingItem.SCARF)
            if (rain && weather.windKmh < STRONG_WIND_KMH) add(ClothingItem.UMBRELLA)
            if (weather.condition.isSunny && weather.warmestC >= 12) add(ClothingItem.SUNGLASSES)
            if (weather.condition.isSunny && weather.warmestC >= 24) add(ClothingItem.SUNSCREEN)
            if (weather.warmestC >= 25) add(ClothingItem.WATER_BOTTLE)
        }
        return Outfit(weather, items, warnings(weather))
    }

    private fun warnings(weather: OutfitWeather): List<WeatherWarning> = buildList {
        val condition = weather.condition
        if (weather.coldestFeelsLikeC <= -25) add(WeatherWarning.EXTREME_COLD)
        if (weather.warmestC >= 35) add(WeatherWarning.EXTREME_HEAT)
        if (condition.isStormy) add(WeatherWarning.STORM)
        if (weather.windKmh >= STRONG_WIND_KMH) add(WeatherWarning.STRONG_WIND)
        val isFreezingRain = condition == WeatherCondition.FREEZING_RAIN ||
            condition == WeatherCondition.FREEZING_DRIZZLE
        if (isFreezingRain) add(WeatherWarning.ICE)
    }

    private fun OutfitWeather.expectsRain(): Boolean =
        condition.isRainy ||
            (precipitationPercent >= RAIN_PERCENT && !condition.isSnowy && warmestC > 1)

    /**
     * Жел ауаны суығырақ сездіреді. Бұл – АҚШ пен Канада метеорологтары қолданатын
     * «wind chill» формуласы. Ол тек салқын ауада және жел болғанда жұмыс істейді.
     */
    fun feelsLike(temperatureC: Double, windKmh: Double): Double {
        if (temperatureC > 10 || windKmh < 4.8) return temperatureC
        val wind = windKmh.pow(0.16)
        val result = 13.12 + 0.6215 * temperatureC - 11.37 * wind + 0.3965 * temperatureC * wind
        return min(result, temperatureC)
    }

    private const val RAIN_PERCENT = 50
    private const val STRONG_WIND_KMH = 40.0
}
