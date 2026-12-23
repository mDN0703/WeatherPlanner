package com.example.weathertripplanner.data

import com.example.weathertripplanner.data.remote.RetrofitClient
import com.example.weathertripplanner.data.repository.CitySearchRepository
import com.example.weathertripplanner.domain.model.PredefinedCities
import com.example.weathertripplanner.domain.model.WeatherError
import com.example.weathertripplanner.testutil.TestData
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Қала іздеуді нағыз Retrofit және MockWebServer арқылы тексереді. */
class CitySearchRepositoryTest {

    private val server = MockWebServer()
    private lateinit var repository: CitySearchRepository

    @Before
    fun setUp() {
        server.start()
        repository = CitySearchRepository(
            RetrofitClient.createGeocodingApi(OkHttpClient(), server.url("/").toString()),
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `cities from the internet are added without duplicates`() = runTest {
        server.enqueue(MockResponse().setBody(TestData.citiesJson()))

        val result = repository.search("алм")

        // Алматы дайын тізімде бар, сондықтан ол бір-ақ рет шығады. Координатасы жоқ жазба алынбайды.
        assertEquals(listOf("almaty", "geo-1514588"), result.cities.map { it.id })
        assertNull(result.error)
    }

    @Test
    fun `map cities are found without internet`() = runTest {
        // Бір әріп – интернетке сұраныс кетпейді.
        assertTrue("paris" in repository.searchOffline("Париж").map { it.id })
        val result = repository.search("П")
        assertTrue("paris" in result.cities.map { it.id })
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `country name is in Kazakh and region is kept`() = runTest {
        server.enqueue(MockResponse().setBody(TestData.citiesJson()))

        val city = repository.search("Алмалык").cities.single { it.id == "geo-1514588" }

        assertEquals("Алмалык", city.name)
        assertEquals("Өзбекстан", city.country)
        assertEquals("Ташкентская область", city.region)
        assertEquals(40.84472, city.latitude, 0.00001)
    }

    @Test
    fun `search text is sent to the server`() = runTest {
        server.enqueue(MockResponse().setBody("{}"))

        repository.search("  Париж ")

        val request = server.takeRequest()
        assertTrue(request.path!!.startsWith("/v1/search?"))
        assertEquals("Париж", request.requestUrl!!.queryParameter("name"))
    }

    @Test
    fun `answer without results is an empty list and not an error`() = runTest {
        server.enqueue(MockResponse().setBody("""{"generationtime_ms":0.1}"""))

        val result = repository.search("qwerty")

        assertTrue(result.cities.isEmpty())
        assertNull(result.error)
    }

    @Test
    fun `predefined cities are still found when the server fails`() = runTest {
        server.enqueue(MockResponse().setResponseCode(500))

        val result = repository.search("Токио")

        assertEquals(listOf("tokyo"), result.cities.map { it.id })
        assertEquals(WeatherError.SERVER, result.error)
    }

    @Test
    fun `empty and one-letter search does not use the internet`() = runTest {
        assertEquals(PredefinedCities.all, repository.search("").cities)
        repository.search("а")

        assertEquals(0, server.requestCount)
    }
}
