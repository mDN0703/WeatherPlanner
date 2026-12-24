package com.example.weathertripplanner.qa

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.weathertripplanner.data.local.WeatherDatabase
import com.example.weathertripplanner.data.repository.PackingRepository
import com.example.weathertripplanner.data.repository.TripRepository
import com.example.weathertripplanner.data.repository.WeatherRepository
import com.example.weathertripplanner.domain.logic.PackingEntry
import com.example.weathertripplanner.domain.model.TripList
import com.example.weathertripplanner.testutil.FakeWeatherApi
import com.example.weathertripplanner.testutil.TestData
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * QA: жинау тізімін басынан аяғына дейін тексереді.
 *
 * Дерекқор жадта емес, нағыз файлда тұрады, сондықтан «қолданбаны жауып, қайта ашуды»
 * тексеруге болады. Интернеттің орнында тек [FakeWeatherApi] тұр.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class PackingEndToEndTest {

    /** Іске қосылған қолданба: бір дерекқор және оның репозиторийлері. */
    private class RunningApp(context: Context) {
        val database = WeatherDatabase.create(context)
        val weather = WeatherRepository(
            api = FakeWeatherApi { TestData.forecastDto() },
            dao = database.weatherDao(),
        )
        val trips = TripRepository(database.tripDao())
        val packing = PackingRepository(database.packingDao(), trips)
    }

    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var app: RunningApp

    @Before
    fun openApp() {
        app = RunningApp(context)
    }

    @After
    fun deleteApp() {
        app.database.close()
        context.deleteDatabase("weather_trip_planner.db")
    }

    private suspend fun addTrip(): Long {
        app.weather.addCity(TestData.almaty)
        app.weather.refreshCity(TestData.almaty.id)
        return app.trips.addTrip(
            TestData.almaty.id, LocalDate.of(2026, 1, 10), LocalDate.of(2026, 1, 11), "",
        )
    }

    private suspend fun checklist(tripId: Long) = app.packing.observeChecklist(tripId).first()

    @Test
    fun `packed items are still marked after the app is opened again`() = runTest {
        val trip = addTrip()
        app.packing.addOwnItem(trip, "Паспорт")
        checklist(trip).entries.forEach { app.packing.setPacked(trip, it, isPacked = true) }
        val before = checklist(trip)
        assertTrue(before.isComplete)
        assertTrue(before.entries.any { it is PackingEntry.Suggested })

        app.database.close()
        app = RunningApp(context)

        assertEquals(before, checklist(trip))
    }

    @Test
    fun `list survives moving the trip and disappears with it`() = runTest {
        val trip = addTrip()
        app.packing.addOwnItem(trip, "Паспорт")

        app.trips.moveTrip(trip, TripList.TRAVELLING)
        assertTrue(checklist(trip).hasOwn("Паспорт"))

        app.trips.removeTrip(trip)
        assertTrue(checklist(trip).entries.isEmpty())
        assertTrue(app.database.packingDao().observeOwnItems(trip).first().isEmpty())
    }
}
