package com.example.weathertripplanner.data

import com.example.weathertripplanner.data.remote.RetrofitClient
import com.example.weathertripplanner.testutil.TestData
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** Бірнеше қаланы бір сұраныспен жүктеу: координаталар үтірмен кетеді, жауап тізім болып келеді. */
class MapApiTest {

    private val server = MockWebServer()

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun `several places are asked in one request`() = runTest {
        server.enqueue(
            MockResponse().setBody("[${TestData.forecastJson()},${TestData.forecastJson()}]"),
        )
        val api = RetrofitClient.createWeatherApi(OkHttpClient(), server.url("/").toString())

        val answers = api.getForecasts(latitudes = "43.2,35.7", longitudes = "76.9,139.7")

        assertEquals(2, answers.size)
        assertEquals("Asia/Almaty", answers[1]?.timezone)
        val url = server.takeRequest().requestUrl!!
        assertEquals("43.2,35.7", url.queryParameter("latitude"))
        assertEquals("76.9,139.7", url.queryParameter("longitude"))
        assertEquals("auto", url.queryParameter("timezone"))
        assertEquals(null, url.queryParameter("hourly"))
    }
}
