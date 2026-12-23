package com.example.weathertripplanner.domain

import com.example.weathertripplanner.domain.logic.AssistantContext
import com.example.weathertripplanner.domain.logic.LocalAnswer
import com.example.weathertripplanner.domain.logic.LocalAssistant
import com.example.weathertripplanner.domain.model.City
import com.example.weathertripplanner.domain.model.CityWeather
import com.example.weathertripplanner.domain.model.CurrentWeather
import com.example.weathertripplanner.domain.model.Forecast
import com.example.weathertripplanner.domain.model.Trip
import com.example.weathertripplanner.domain.model.TripList
import com.example.weathertripplanner.domain.model.WeatherCondition
import com.example.weathertripplanner.testutil.TestData
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Офлайн көмекшінің сұрақты түсінуін тексереді. «Бүгін» – 2026 жылғы 1 маусым, дүйсенбі. */
class LocalAssistantTest {

    private val today = LocalDate.of(2026, 6, 1)

    private fun weather(city: City, coldDay: Int = -1) = CityWeather(
        city = city,
        forecast = Forecast(
            timeZone = ZoneOffset.UTC,
            current = CurrentWeather(20.0, 19.0, 50, 0.0, 8.0, WeatherCondition.CLEAR),
            hourly = emptyList(),
            daily = List(7) { index ->
                // 4-күн (жұма) – ең жайлы күн, қалғаны жаңбырлы.
                val isBest = index == 4
                TestData.day(
                    date = today.plusDays(index.toLong()).toString(),
                    condition = if (isBest) WeatherCondition.CLEAR else WeatherCondition.RAIN,
                    rainPercent = if (isBest) 0 else 80,
                    min = if (index == coldDay) -20.0 else 14.0,
                    max = if (index == coldDay) -12.0 else 22.0,
                )
            },
        ),
        updatedAt = Instant.parse("2026-06-01T05:00:00Z"),
    )

    private val almaty = weather(TestData.almaty)
    private val tokyo = weather(TestData.tokyo)

    private fun trip(id: Long, start: LocalDate, list: TripList = TripList.PLANNED) =
        Trip(id, start, start.plusDays(1), "", tokyo, list)

    private fun ask(
        question: String,
        trips: List<Trip> = emptyList(),
        cities: List<CityWeather> = listOf(almaty, tokyo),
    ): LocalAnswer = LocalAssistant.answer(question, context(trips, cities))

    private fun context(
        trips: List<Trip> = emptyList(),
        cities: List<CityWeather> = listOf(almaty, tokyo),
    ) = AssistantContext(
        cities = cities,
        trips = trips,
        selectedCityId = "almaty",
        now = Instant.parse("2026-06-01T06:00:00Z"),
        zone = ZoneOffset.UTC,
    )

    @Test
    fun `ready questions are understood`() {
        // Дәл осы сұрақтар strings.xml файлында тұр.
        assertTrue(ask("Бүгін не киемін?") is LocalAnswer.Clothes)
        assertTrue(ask("Ертең қолшатыр керек пе?") is LocalAnswer.Rain)
        assertEquals(LocalAnswer.NoTrips, ask("Сапарға не алайын?"))
        assertTrue(ask("Қай күні серуендеген жақсы?") is LocalAnswer.BestDay)
        assertTrue(ask("Ертең не киемін?") is LocalAnswer.Clothes)
    }

    @Test
    fun `questions can be in Kazakh, Russian and English`() {
        listOf("Не кисем болады?", "Что мне надеть сегодня?", "What should I wear?").forEach {
            assertTrue(it, ask(it) is LocalAnswer.Clothes)
        }
        listOf("Жаңбыр жауа ма?", "Нужен ли зонт?", "Will it rain?").forEach {
            assertTrue(it, ask(it) is LocalAnswer.Rain)
        }
        listOf("Ауа райы қандай?", "Какая погода?", "Is it cold?").forEach {
            assertTrue(it, ask(it) is LocalAnswer.DayWeather)
        }
    }

    @Test
    fun `day is taken from the question`() {
        fun days(question: String) = (ask(question) as LocalAnswer.Clothes).day.daysFromToday

        assertEquals(0, days("Не киемін?"))
        assertEquals(0, days("Таңертең не киемін?"))
        assertEquals(1, days("Ертең не киемін?"))
        assertEquals(1, days("Что надеть завтра?"))
        assertEquals(2, days("Бүрсігүні не киемін?"))
        assertEquals(2, days("Что надеть послезавтра?"))
        assertEquals(5, days("Сенбіде не киемін?"))
        assertEquals(6, days("Жексенбіде не киемін?"))
        assertEquals(2, days("Что надеть в среду?"))
    }

    @Test
    fun `city from the question is more important than the selected one`() {
        fun city(question: String) = (ask(question) as LocalAnswer.Clothes).city.id

        assertEquals("almaty", city("Бүгін не киемін?"))
        assertEquals("tokyo", city("Токиода не киемін?"))
        assertEquals("tokyo", city("Что надеть в Токио?"))
        assertEquals("almaty", city("Алматыға не киемін?"))
        assertEquals("tokyo", city("What should I wear in Tokyo?"))
        assertEquals("almaty", city("Что надеть в Алма-Ате?"))
    }

    @Test
    fun `assistant does not guess the weather of a city that is not saved`() {
        fun missing(question: String) = (ask(question) as LocalAnswer.CityNotSaved).city.id

        assertEquals("astana", missing("Астанада не киемін?"))
        assertEquals("astana", missing("Что надеть в Астане?"))
        assertEquals("karaganda", missing("Какая погода в Караганде?"))
        assertEquals("london", missing("Лондонда жаңбыр жауа ма?"))
        assertEquals("london", missing("What is the weather in London?"))
        assertEquals("uralsk", missing("Какая погода в Уральске?"))
        // «Оралмаймын» – Орал қаласы емес, өйткені мұндай жалғау жоқ.
        assertTrue(ask("Жаңбыр жауса, оралмаймын ба?") is LocalAnswer.Rain)
    }

    @Test
    fun `best day is the one with the highest score`() {
        val answer = ask("Қай күн серуенге жақсы?") as LocalAnswer.BestDay

        assertEquals(LocalDate.of(2026, 6, 5), answer.day.date)
    }

    @Test
    fun `packing list is made for the nearest active trip`() {
        val later = trip(1, today.plusDays(5))
        val soon = trip(2, today.plusDays(2))
        val dream = trip(3, today.plusDays(1), TripList.DREAM)
        val postponed = trip(4, today.plusDays(1), TripList.POSTPONED)

        val answer = ask("Сапарға не алайын?", listOf(later, soon, dream, postponed))
            as LocalAnswer.Packing

        assertEquals(2, answer.trip.id)
        assertTrue(answer.items.isNotEmpty())
    }

    @Test
    fun `far trip has no forecast yet`() {
        val answer = ask("Сапарға не алайын?", listOf(trip(1, today.plusDays(40))))

        assertTrue(answer is LocalAnswer.TripWithoutForecast)
    }

    @Test
    fun `unclear question and empty list have their own answers`() {
        assertEquals(LocalAnswer.Help, ask("Сәлем!"))
        assertEquals(LocalAnswer.NoCities, ask("Бүгін не киемін?", cities = emptyList()))
    }

}
