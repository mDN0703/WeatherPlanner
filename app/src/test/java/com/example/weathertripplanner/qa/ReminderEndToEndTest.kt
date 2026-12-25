package com.example.weathertripplanner.qa

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.weathertripplanner.data.local.WeatherDatabase
import com.example.weathertripplanner.data.repository.PackingRepository
import com.example.weathertripplanner.data.repository.ReminderRepository
import com.example.weathertripplanner.data.repository.TripRepository
import com.example.weathertripplanner.data.repository.WeatherRepository
import com.example.weathertripplanner.domain.model.TemperatureUnit
import com.example.weathertripplanner.testutil.FakeWeatherApi
import com.example.weathertripplanner.testutil.TestData
import com.example.weathertripplanner.ui.notification.TripReminderNotifications
import com.example.weathertripplanner.ui.notification.reminderTripId
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** QA: сақталған сапардан телефондағы хабарландыруға дейінгі бүкіл жолды тексереді. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class ReminderEndToEndTest {

    private val context: Application = ApplicationProvider.getApplicationContext()
    private val manager = shadowOf(context.getSystemService(NotificationManager::class.java))
    private lateinit var database: WeatherDatabase
    private lateinit var weather: WeatherRepository
    private lateinit var trips: TripRepository
    private lateinit var packing: PackingRepository

    private val startDate = LocalDate.of(2026, 1, 11)

    @Before
    fun openApp() {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        database = Room.inMemoryDatabaseBuilder(context, WeatherDatabase::class.java).build()
        weather = WeatherRepository(
            api = FakeWeatherApi { TestData.forecastDto() },
            dao = database.weatherDao(),
        )
        trips = TripRepository(database.tripDao())
        packing = PackingRepository(database.packingDao(), trips)
    }

    @After
    fun closeApp() {
        database.close()
    }

    /** Кешкі жұмыс істейтін әрекет: еске салуларды жинап, бәрін көрсетеді. */
    private suspend fun runEveningCheck(now: String) {
        val notifications = TripReminderNotifications(context)
        ReminderRepository(trips, packing).getReminders(LocalDateTime.parse(now))
            .forEach { notifications.show(it, TemperatureUnit.CELSIUS) }
    }

    private suspend fun addTrip(): Long {
        weather.addCity(TestData.almaty)
        weather.refreshCity(TestData.almaty.id)
        return trips.addTrip(TestData.almaty.id, startDate, startDate.plusDays(1), "")
    }

    private fun text(tripId: Long): String = manager.getNotification(tripId.toInt())
        .extras.getCharSequence(Notification.EXTRA_TEXT).toString()

    @Test
    fun `evening before the trip shows dates, weather and the bag`() = runTest {
        val trip = addTrip()

        runEveningCheck("2026-01-10T19:00")

        assertEquals(1, manager.size())
        assertEquals(3, text(trip).lines().size)
        val intent = shadowOf(manager.getNotification(trip.toInt()).contentIntent).savedIntent
        assertEquals(trip, intent.reminderTripId())
    }

    @Test
    fun `text changes when everything is packed`() = runTest {
        val trip = addTrip()
        runEveningCheck("2026-01-10T19:00")
        val before = text(trip)

        packing.observeChecklist(trip).first().entries
            .forEach { packing.setPacked(trip, it, isPacked = true) }
        runEveningCheck("2026-01-10T19:30")

        assertEquals(1, manager.size())
        assertTrue(before != text(trip))
        assertTrue(text(trip).endsWith("Сөмке дайын. Жолыңыз болсын!"))
    }

    @Test
    fun `other days are quiet`() = runTest {
        addTrip()

        listOf("2026-01-09T19:00", "2026-01-11T19:00", "2026-01-12T07:00")
            .forEach { runEveningCheck(it) }

        assertEquals(0, manager.size())
    }
}
