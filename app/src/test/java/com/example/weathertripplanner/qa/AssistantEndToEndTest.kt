package com.example.weathertripplanner.qa

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.weathertripplanner.R
import com.example.weathertripplanner.data.local.WeatherDatabase
import com.example.weathertripplanner.data.repository.AssistantRepository
import com.example.weathertripplanner.data.repository.TripRepository
import com.example.weathertripplanner.data.repository.WeatherRepository
import com.example.weathertripplanner.domain.logic.LocalAnswer
import com.example.weathertripplanner.domain.model.TripList
import com.example.weathertripplanner.testutil.FakeWeatherApi
import com.example.weathertripplanner.testutil.TestData
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * QA: көмекшіні басынан аяғына дейін тексереді.
 *
 * Мұнда жалған DAO жоқ: нағыз Room дерекқоры (жадта), нағыз репозиторийлер және
 * strings.xml ішіндегі нағыз дайын сұрақтар. Интернеттің орнына тек [FakeWeatherApi] тұр.
 * «Бүгін» – 2026 жылғы 10 қаңтар.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class AssistantEndToEndTest {

    private val context: Application = ApplicationProvider.getApplicationContext()
    private lateinit var database: WeatherDatabase
    private lateinit var weatherRepository: WeatherRepository
    private lateinit var tripRepository: TripRepository
    private lateinit var assistant: AssistantRepository

    @Before
    fun createApp() {
        database = Room.inMemoryDatabaseBuilder(context, WeatherDatabase::class.java).build()
        weatherRepository = WeatherRepository(
            api = FakeWeatherApi { TestData.forecastDto() },
            dao = database.weatherDao(),
        )
        tripRepository = TripRepository(database.tripDao())
        assistant = AssistantRepository(
            weatherRepository = weatherRepository,
            tripRepository = tripRepository,
            clock = Clock.fixed(Instant.parse("2026-01-10T06:00:00Z"), ZoneOffset.UTC),
        )
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    /** Экрандағы дайын сұрақтар. Олардың әрқайсысына «түсінбедім» деген жауап болмауы керек. */
    private val readyQuestions = listOf(
        R.string.question_today,
        R.string.question_umbrella,
        R.string.question_trip,
        R.string.question_best_day,
        R.string.question_tomorrow,
    ).map { context.getString(it) }

    @Test
    fun `every ready question from the screen is understood`() = runTest {
        weatherRepository.addCity(TestData.almaty)
        weatherRepository.refreshCity(TestData.almaty.id)

        readyQuestions.forEach { question ->
            assertNotEquals(question, LocalAnswer.Help, assistant.answer(question, null))
        }
    }

    @Test
    fun `answers follow the saved data`() = runTest {
        val clothes = context.getString(R.string.question_today)
        val packing = context.getString(R.string.question_trip)

        // 1. Қала жоқ.
        assertEquals(LocalAnswer.NoCities, assistant.answer(clothes, null))

        // 2. Қала қосылды, бірақ болжам әлі жүктелмеген (интернет жоқ сияқты).
        weatherRepository.addCity(TestData.almaty)
        assertEquals(LocalAnswer.NoForecast(TestData.almaty), assistant.answer(clothes, null))

        // 3. Болжам Room-ға сақталды: енді киім туралы кеңес бар.
        weatherRepository.refreshCity(TestData.almaty.id)
        assertTrue(assistant.answer(clothes, null) is LocalAnswer.Clothes)

        // 4. Сапар жоқ – зат тізімі де жоқ.
        assertEquals(LocalAnswer.NoTrips, assistant.answer(packing, null))

        // 5. Ертеңгі сапар қосылды: көмекші соған зат тізімін құрады.
        val tripId = tripRepository.addTrip(
            TestData.almaty.id, LocalDate.of(2026, 1, 11), LocalDate.of(2026, 1, 12), "",
        )
        val answer = assistant.answer(packing, null) as LocalAnswer.Packing
        assertEquals(tripId, answer.trip.id)
        assertTrue(answer.items.isNotEmpty())

        // 6. Сапар «Барып келдім» тізіміне жылжытылды: ол енді есепке алынбайды.
        tripRepository.moveTrip(tripId, TripList.VISITED)
        assertEquals(LocalAnswer.NoTrips, assistant.answer(packing, null))

        // 7. Қала жойылды: оның болжамы да, сапары да жоғалды.
        weatherRepository.removeCity(TestData.almaty.id)
        assertEquals(LocalAnswer.NoCities, assistant.answer(clothes, null))
    }
}
