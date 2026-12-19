package com.example.weathertripplanner.data

import com.example.weathertripplanner.data.remote.RetrofitClient
import com.example.weathertripplanner.data.repository.RefreshResult
import com.example.weathertripplanner.data.repository.WeatherRepository
import com.example.weathertripplanner.domain.model.WeatherCondition
import com.example.weathertripplanner.domain.model.WeatherError
import com.example.weathertripplanner.testutil.FakeWeatherDao
import com.example.weathertripplanner.testutil.TestData
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** The real Retrofit client talks to MockWebServer, a small web server that runs inside the test. */
class WeatherRepositoryTest {

    private val now = Instant.parse("2026-01-10T04:15:00Z")
    private val almaty = TestData.almaty
    private val server = MockWebServer()
    private lateinit var repository: WeatherRepository

    @Before
    fun setUp() {
        server.start()
        val client = OkHttpClient.Builder()
            .connectTimeout(500, TimeUnit.MILLISECONDS)
            .readTimeout(500, TimeUnit.MILLISECONDS)
            .build()
        repository = WeatherRepository(
            api = RetrofitClient.createWeatherApi(client, server.url("/").toString()),
            dao = FakeWeatherDao(),
            clock = Clock.fixed(now, ZoneOffset.UTC),
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun answerWithForecast() {
        server.enqueue(MockResponse().setBody(TestData.forecastJson()))
    }

    @Test
    fun `successful answer is saved and the flow sends it`() = runTest {
        repository.addCity(almaty)
        answerWithForecast()

        val result = repository.refreshCity(almaty.id)

        assertEquals(RefreshResult.Success, result)
        val weather = repository.observeCityWeather(almaty.id).first()!!
        assertEquals(now, weather.updatedAt)
        assertEquals(-3.4, weather.forecast!!.current.temperatureC, 0.001)
        assertEquals(WeatherCondition.SNOW, weather.forecast!!.current.condition)
        assertEquals(7, weather.forecast!!.daily.size)
        assertTrue(repository.refreshErrors.value.isEmpty())
    }

    @Test
    fun `request has all parameters that Open-Meteo needs`() = runTest {
        repository.addCity(almaty)
        answerWithForecast()

        repository.refreshCity(almaty.id)

        val request = server.takeRequest()
        assertTrue(request.path!!.startsWith("/v1/forecast?"))
        val url = request.requestUrl!!
        assertEquals(almaty.latitude.toString(), url.queryParameter("latitude"))
        assertEquals(almaty.longitude.toString(), url.queryParameter("longitude"))
        assertEquals(
            "temperature_2m,relative_humidity_2m,apparent_temperature," +
                "precipitation,weather_code,wind_speed_10m",
            url.queryParameter("current"),
        )
        assertEquals(
            "weather_code,temperature_2m_max,temperature_2m_min," +
                "precipitation_probability_max,wind_speed_10m_max",
            url.queryParameter("daily"),
        )
        assertEquals("auto", url.queryParameter("timezone"))
        assertEquals("7", url.queryParameter("forecast_days"))
    }

    @Test
    fun `server error is returned as a failure and nothing is saved`() = runTest {
        repository.addCity(almaty)
        server.enqueue(MockResponse().setResponseCode(500))

        val result = repository.refreshCity(almaty.id)

        assertEquals(RefreshResult.Failure(WeatherError.SERVER), result)
        assertNull(repository.observeCityWeather(almaty.id).first()!!.forecast)
        assertEquals(mapOf(almaty.id to WeatherError.SERVER), repository.refreshErrors.value)
    }

    @Test
    fun `saved weather is still available when there is no connection`() = runTest {
        repository.addCity(almaty)
        answerWithForecast()
        repository.refreshCity(almaty.id)
        val savedWeather = repository.observeCityWeather(almaty.id).first()

        server.shutdown() // From now on nobody answers, like in airplane mode.
        val result = repository.refreshCity(almaty.id)

        assertEquals(RefreshResult.Failure(WeatherError.NO_INTERNET), result)
        assertEquals(7, savedWeather!!.forecast!!.daily.size)
        assertEquals(savedWeather, repository.observeCityWeather(almaty.id).first())
    }

    @Test
    fun `slow server is reported as a timeout`() = runTest {
        repository.addCity(almaty)
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))

        val result = repository.refreshCity(almaty.id)

        assertEquals(RefreshResult.Failure(WeatherError.TIMEOUT), result)
    }

    @Test
    fun `broken, empty and incomplete answers are reported as invalid data`() = runTest {
        repository.addCity(almaty)
        val badAnswers = listOf(
            "{ this is not json",
            "",
            "null",
            "{}",
            """{"timezone":"GMT","current":"wrong type"}""",
        )

        badAnswers.forEach { body ->
            server.enqueue(MockResponse().setBody(body))
            assertEquals(
                "Answer: $body",
                RefreshResult.Failure(WeatherError.INVALID_DATA),
                repository.refreshCity(almaty.id),
            )
        }
    }

    @Test
    fun `second update replaces the old forecast and removes the error`() = runTest {
        repository.addCity(almaty)
        server.enqueue(MockResponse().setResponseCode(503))
        repository.refreshCity(almaty.id)
        answerWithForecast()
        repository.refreshCity(almaty.id)
        server.enqueue(
            MockResponse().setBody(
                TestData.forecastJson().replace("\"temperature_2m\": -3.4", "\"temperature_2m\": 5.0"),
            ),
        )

        repository.refreshCity(almaty.id)

        val forecast = repository.observeCityWeather(almaty.id).first()!!.forecast!!
        assertEquals(5.0, forecast.current.temperatureC, 0.001)
        assertEquals(7, forecast.daily.size)
        assertTrue(repository.refreshErrors.value.isEmpty())
    }

    @Test
    fun `the same city cannot be saved twice`() = runTest {
        repository.addCity(almaty)
        repository.addCity(almaty)

        assertEquals(listOf(almaty), repository.observeSavedCities().first().map { it.city })
    }

    @Test
    fun `all saved cities are updated and one failure does not stop the others`() = runTest {
        repository.addCity(almaty)
        repository.addCity(TestData.tokyo)
        answerWithForecast()
        server.enqueue(MockResponse().setResponseCode(500))

        val results = repository.refreshAllCities()

        assertEquals(setOf(almaty.id, TestData.tokyo.id), results.keys)
        assertEquals(1, results.values.count { it is RefreshResult.Success })
        assertEquals(
            1,
            results.values.count { it == RefreshResult.Failure(WeatherError.SERVER) },
        )
    }

    @Test
    fun `update of a removed city does not use the internet`() = runTest {
        repository.addCity(almaty)
        repository.removeCity(almaty.id)

        val result = repository.refreshCity(almaty.id)

        assertEquals(RefreshResult.Failure(WeatherError.CITY_NOT_SAVED), result)
        assertEquals(0, server.requestCount)
    }
}
