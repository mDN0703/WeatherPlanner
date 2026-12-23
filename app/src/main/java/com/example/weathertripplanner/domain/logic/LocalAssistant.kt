package com.example.weathertripplanner.domain.logic

import com.example.weathertripplanner.domain.model.City
import com.example.weathertripplanner.domain.model.CityWeather
import com.example.weathertripplanner.domain.model.DailyForecast
import com.example.weathertripplanner.domain.model.Forecast
import com.example.weathertripplanner.domain.model.Trip
import com.example.weathertripplanner.domain.model.PredefinedCities
import com.example.weathertripplanner.domain.model.TripList
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Көмекші жауап бергенде қолданатын деректер. Бәрі телефонда сақталған. */
data class AssistantContext(
    val cities: List<CityWeather>,
    val trips: List<Trip>,
    /** Чаттың үстінде таңдалған қала. Сұрақта басқа қала аталса, сол қала алынады. */
    val selectedCityId: String?,
    val now: Instant,
    /** Телефонның уақыт белдеуі: сапарлардың «бүгіні» осыған қарап анықталады. */
    val zone: ZoneId = ZoneId.systemDefault(),
) {
    val selectedCity: CityWeather?
        get() = cities.find { it.city.id == selectedCityId } ?: cities.firstOrNull()

    /** Алда тұрған және қазір жүріп жатқан сапарлар, ең жақыны бірінші. */
    fun activeTrips(): List<Trip> {
        val today = now.atZone(zone).toLocalDate()
        return trips
            // «Арман», «Кейінге қалдырылды» және «Барып келдім» тізіміндегі сапарлар есепке алынбайды.
            .filter { trip -> trip.list in ACTIVE_LISTS && trip.endDate >= today }
            .sortedBy { it.startDate }
    }

    private companion object {
        val ACTIVE_LISTS = setOf(TripList.PLANNED, TripList.TRAVELLING)
    }
}

/** Жауап қай күнге арналған: 0 – бүгін, 1 – ертең... */
data class AnswerDay(val date: LocalDate, val daysFromToday: Int)

/** Офлайн көмекшінің жауабы. Мұнда мәтін жоқ: оны қазақшаға UI айналдырады. */
sealed interface LocalAnswer {
    data class Clothes(val city: City, val day: AnswerDay, val outfit: Outfit) : LocalAnswer

    data class Rain(val city: City, val day: AnswerDay, val forecast: DailyForecast) : LocalAnswer

    data class DayWeather(val city: City, val day: AnswerDay, val forecast: DailyForecast) :
        LocalAnswer

    data class BestDay(val city: City, val day: AnswerDay, val forecast: DailyForecast) :
        LocalAnswer

    data class Packing(val trip: Trip, val items: List<ClothingItem>) : LocalAnswer

    /** Сапар бар, бірақ оның күндеріне болжам әлі шықпаған. */
    data class TripWithoutForecast(val trip: Trip) : LocalAnswer

    /** Сұрақта аталған қала сақталмаған, сондықтан оның болжамы жоқ. */
    data class CityNotSaved(val city: City) : LocalAnswer

    data class NoForecast(val city: City) : LocalAnswer

    data object NoTrips : LocalAnswer
    data object NoCities : LocalAnswer

    /** Сұрақ түсініксіз: көмекші не істей алатынын айтады. */
    data object Help : LocalAnswer
}

/**
 * Интернетсіз жұмыс істейтін көмекші.
 *
 * Бұл нейрожелі емес: ол сұрақтан кілт сөздерді іздейді, сақталған болжамды алады және
 * [OutfitAdvisor] мен [TripAdvisor] ережелері бойынша жауап береді.
 * Сұрақты қазақша, орысша немесе ағылшынша қоюға болады.
 */
object LocalAssistant {

    private enum class Topic { CLOTHES, RAIN, WEATHER, BEST_DAY, PACKING }

    fun answer(question: String, context: AssistantContext): LocalAnswer {
        val words = question.toWords()
        val topic = findTopic(words) ?: return LocalAnswer.Help

        val mentionedCity = findCity(words, context.cities.map { it.city })
        if (topic == Topic.PACKING) return packing(context, mentionedCity)

        // Сақталмаған қала туралы сұраса, басқа қаланың ауа райын айтып, шатастырмаймыз.
        if (mentionedCity == null) {
            findWorldCity(words)?.let { city -> return LocalAnswer.CityNotSaved(city) }
        }
        val cityWeather = context.cities.find { it.city.id == mentionedCity?.id }
            ?: context.selectedCity
            ?: return LocalAnswer.NoCities
        val city = cityWeather.city
        val forecast = cityWeather.forecast ?: return LocalAnswer.NoForecast(city)
        val today = forecast.today(context.now)

        if (topic == Topic.BEST_DAY) {
            val best = TripAdvisor.bestDay(forecast.daily.filter { it.date >= today })
                ?: return LocalAnswer.NoForecast(city)
            return LocalAnswer.BestDay(city, answerDay(best.date, today), best)
        }

        val day = answerDay(findDate(words, today), today)
        val dayForecast = forecast.daily.find { it.date == day.date }
            ?: return LocalAnswer.NoForecast(city)
        return when (topic) {
            Topic.CLOTHES -> LocalAnswer.Clothes(city, day, outfit(forecast, dayForecast, day))
            Topic.RAIN -> LocalAnswer.Rain(city, day, dayForecast)
            else -> LocalAnswer.DayWeather(city, day, dayForecast)
        }
    }

    private fun outfit(forecast: Forecast, dayForecast: DailyForecast, day: AnswerDay): Outfit =
        if (day.daysFromToday == 0) {
            OutfitAdvisor.forNow(forecast.current, dayForecast)
        } else {
            OutfitAdvisor.forDay(dayForecast)
        }

    private fun packing(context: AssistantContext, city: City?): LocalAnswer {
        val trips = context.activeTrips()
        val trip = trips.find { it.destination.city.id == city?.id }
            ?: trips.firstOrNull()
            ?: return LocalAnswer.NoTrips
        val days = trip.forecastDays()
        if (days.isEmpty()) return LocalAnswer.TripWithoutForecast(trip)
        return LocalAnswer.Packing(trip, OutfitAdvisor.forTrip(days))
    }

    // ---------- Сұрақты түсіну ----------

    private fun String.toWords(): List<String> =
        lowercase().split(Regex("[^\\p{L}\\p{N}-]+")).filter { it.isNotEmpty() }

    /** Реті маңызды: «Сапарыма қай күн жақсы?» – ең жақсы күн туралы сұрақ. */
    private fun findTopic(words: List<String>): Topic? = when {
        words.haveAny(bestDayWords) || words.isWhichDayQuestion() -> Topic.BEST_DAY
        words.haveAny(tripWords) -> Topic.PACKING
        words.haveAny(rainWords) -> Topic.RAIN
        words.haveAny(clothesWords) -> Topic.CLOTHES
        words.haveAny(weatherWords) -> Topic.WEATHER
        else -> null
    }

    /** «Қай күн...», «какой день...», «which day...» */
    private fun List<String>.isWhichDayQuestion(): Boolean =
        zipWithNext().any { (first, second) ->
            first.startsWithAny(listOf("қай", "как", "which")) &&
                second.startsWithAny(listOf("күн", "ден", "дня", "day"))
        }

    /** Сөздердің жалғауы өзгереді («киемін», «киейін»), сондықтан тек басын салыстырамыз. */
    private fun List<String>.haveAny(starts: List<String>): Boolean =
        any { it.startsWithAny(starts) }

    private fun String.startsWithAny(starts: List<String>): Boolean = starts.any { startsWith(it) }

    private val clothesWords = listOf(
        "киім", "киін", "киіп", "кие", "кию", "киг", "кисе", "күрте", "бөрік", "аяқкиім",
        "надет", "надев", "одет", "одев", "одеж", "куртк", "шапк", "обув",
        "wear", "cloth", "jacket", "outfit",
    )
    private val rainWords = listOf(
        "қолшатыр", "жаңбыр", "жауын", "жауа", "жауад", "зонт", "дожд", "осадк", "umbrella", "rain",
    )
    private val tripWords = listOf(
        "сапар", "сөмке", "жолға", "чемодан", "поезд", "поедк", "сумк", "собрат", "собира",
        "trip", "pack", "travel",
    )
    private val bestDayWords = listOf(
        "серуен", "қыдыр", "гуля", "погуля", "прогул", "best", "walk",
    )
    private val weatherWords = listOf(
        "ауа", "болжам", "температура", "суық", "ыстық", "жылы", "салқын", "жел", "қар", "градус",
        "погод", "прогноз", "холод", "жарк", "тепл", "ветер", "снег",
        "weather", "forecast", "cold", "hot", "wind", "snow",
    )

    /** Сұрақтағы күн. Ештеңе айтылмаса – бүгін. */
    private fun findDate(words: List<String>, today: LocalDate): LocalDate {
        // «Таңертең» сөзі «ертең» деп танылмайды, өйткені сөздің басын салыстырамыз.
        if (words.haveAny(listOf("бүрсігүн", "арғы", "послезавтра"))) return today.plusDays(2)
        if (words.haveAny(listOf("ертең", "завтра", "tomorrow"))) return today.plusDays(1)

        val weekday = weekdays.entries.find { (_, names) -> words.haveAny(names) }?.key
            ?: return today
        val daysLeft = (weekday.value - today.dayOfWeek.value + 7) % 7
        return today.plusDays(daysLeft.toLong())
    }

    private val weekdays = mapOf(
        DayOfWeek.MONDAY to listOf("дүйсенбі", "понедельник", "monday"),
        DayOfWeek.TUESDAY to listOf("сейсенбі", "вторник", "tuesday"),
        DayOfWeek.WEDNESDAY to listOf("сәрсенбі", "сред", "wednesday"),
        DayOfWeek.THURSDAY to listOf("бейсенбі", "четверг", "thursday"),
        DayOfWeek.FRIDAY to listOf("жұма", "пятниц", "friday"),
        DayOfWeek.SATURDAY to listOf("сенбі", "суббот", "saturday"),
        DayOfWeek.SUNDAY to listOf("жексенбі", "воскрес", "sunday"),
    )

    /** Сұрақта аталған қаланы табады: «Астанада», «в Астане», «Караганде»... */
    private fun findCity(words: List<String>, cities: List<City>): City? =
        cities.find { words.mention(it) }

    /** Қолданбадағы дайын қалалардың бірі аталды ма? Ол әлі тізімге қосылмаған болуы мүмкін. */
    private fun findWorldCity(words: List<String>): City? =
        PredefinedCities.all.find { words.mention(it) }

    /** Қала атауымен немесе оның басқа тілдегі атауымен аталды ма? */
    private fun List<String>.mention(city: City): Boolean =
        mention(city.name) || OTHER_NAMES[city.id].orEmpty().any { mention(it) }

    /**
     * Дайын қалалардың орысша және ағылшынша атаулары. Қолданбада атау қазақша сақталады,
     * сондықтан «What about Tokyo?» сұрағы басқа жолмен «Токио» қаласын таппайды.
     */
    private val OTHER_NAMES = mapOf(
        "astana" to listOf("astana"),
        "almaty" to listOf("almaty", "алма-ата"),
        "uralsk" to listOf("уральск", "uralsk", "oral"),
        "shymkent" to listOf("чимкент", "shymkent"),
        "karaganda" to listOf("караганда", "karaganda"),
        "aktobe" to listOf("актобе", "актюбинск", "aktobe"),
        "london" to listOf("london"),
        "tokyo" to listOf("tokyo"),
    )

    private fun List<String>.mention(cityName: String): Boolean {
        val name = cityName.simplified()
        // Бірнеше сөзден тұратын атау жалғаусыз іздейміз.
        if (' ' in name) return name in joinToString(" ") { it.simplified() }
        return any { it.simplified().isFormOf(name) }
    }

    /**
     * Сөз – [name] атауының жалғау жалғанған түрі ме?
     * «мале» -> «малеге» – иә, ал «маленький» – жоқ, өйткені мұндай жалғау жоқ.
     */
    private fun String.isFormOf(name: String): Boolean {
        if (startsWith(name) && removePrefix(name) in endings) return true
        // Орыс тілінде соңғы дауысты дыбыс өзгереді: «Астана» -> «в Астане».
        val stem = name.trimEnd(*VOWELS)
        return stem.length >= 3 && startsWith(stem) && removePrefix(stem) in russianEndings
    }

    private val endings: Set<String> = buildSet {
        add("")
        // Қазақша: -да, -ға, -дан, -ның... ([simplified] қолданылған соң «ғ» – «г», «ң» – «н»).
        addAll(listOf("да", "де", "та", "те", "га", "ге", "ка", "ке", "на", "не", "нда", "нде"))
        addAll(listOf("дан", "ден", "тан", "тен", "нан", "нен", "дагы", "деги", "тагы", "теги"))
        addAll(listOf("нын", "нин", "дын", "дин", "тын", "тин", "ды", "ди", "ты", "ти", "ны", "ни"))
        // Орысша: в Париже, из Лондона, к Бишкеку.
        addAll(listOf("е", "а", "у", "ом"))
    }
    private val russianEndings = setOf("е", "ы", "и", "у", "ой", "ей", "ью")
    private val VOWELS = "аеиоуыэюяь".toCharArray()

    private fun answerDay(date: LocalDate, today: LocalDate) =
        AnswerDay(date, daysFromToday = (date.toEpochDay() - today.toEpochDay()).toInt())

    /** Қазақ әріптерін орыс әріптеріне ауыстырады: «Қарағанды» мен «Караганда» салыстыруға келеді. */
    private fun String.simplified(): String =
        lowercase().map { KAZAKH_LETTERS[it] ?: it }.joinToString("")

    private val KAZAKH_LETTERS = mapOf(
        'ә' to 'а', 'ғ' to 'г', 'қ' to 'к', 'ң' to 'н', 'ө' to 'о',
        'ұ' to 'у', 'ү' to 'у', 'һ' to 'х', 'і' to 'и',
    )
}
