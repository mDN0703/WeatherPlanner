package com.example.weathertripplanner.ui.notification

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.weathertripplanner.domain.logic.PackingChecklist
import com.example.weathertripplanner.domain.logic.PackingEntry
import com.example.weathertripplanner.domain.logic.TripReminder
import com.example.weathertripplanner.domain.model.CityWeather
import com.example.weathertripplanner.domain.model.TemperatureUnit
import com.example.weathertripplanner.domain.model.Trip
import com.example.weathertripplanner.testutil.TestData
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Хабарландырудың мәтінін және оны басқанда не ашылатынын тексереді. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class TripReminderNotificationsTest {

    private val context: Application = ApplicationProvider.getApplicationContext()
    private val manager = shadowOf(context.getSystemService(NotificationManager::class.java))
    private val notifications = TripReminderNotifications(context)
    private val passport = PackingEntry.Own(id = 1, name = "Паспорт", isPacked = false)

    @Before
    fun allowNotifications() {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun show(startsToday: Boolean = false, vararg items: PackingEntry): Notification? {
        val start = LocalDate.of(2026, 1, 11)
        val trip = Trip(7, start, start.plusDays(1), "", CityWeather(TestData.almaty, null, null))
        val reminder = TripReminder(trip, startsToday, PackingChecklist(items.toList()))
        notifications.show(reminder, TemperatureUnit.CELSIUS)
        return manager.getNotification(7)
    }

    private fun Notification?.title() = this!!.extras.getString(Notification.EXTRA_TITLE)
    private fun Notification?.text() = this!!.extras.getCharSequence(Notification.EXTRA_TEXT).toString()

    @Test
    fun `notification names the city and the items that are left`() {
        val notification = show(items = arrayOf(passport))

        assertEquals("Ертең сапар: Алматы", notification.title())
        assertTrue(notification.text().endsWith("Сөмкеге әлі салынбаған зат: 1"))
    }

    @Test
    fun `packed bag and a trip today have their own texts`() {
        val notification = show(startsToday = true, passport.copy(isPacked = true))

        assertEquals("Бүгін сапар: Алматы", notification.title())
        assertTrue(notification.text().endsWith("Сөмке дайын. Жолыңыз болсын!"))
    }

    @Test
    fun `empty list is not mentioned and the same trip is shown once`() {
        show()
        val notification = show()

        assertEquals(1, notification.text().lines().size)
        assertEquals(1, manager.size())
    }

    @Test
    fun `tap opens the trip but the list of recent apps does not`() {
        val intent = shadowOf(show()!!.contentIntent).savedIntent
        assertEquals(7L, intent.reminderTripId())

        intent.addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)
        assertNull(intent.reminderTripId())
        assertNull(Intent().reminderTripId())
    }

    @Test
    fun `nothing is shown when notifications are blocked`() {
        manager.setNotificationsEnabled(false)

        assertNull(show())
    }
}
