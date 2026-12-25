package com.example.weathertripplanner.data

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.weathertripplanner.data.settings.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Баптауларды нағыз DataStore файлында тексереді. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class SettingsRepositoryTest {

    @Test
    fun `trip reminders are off until the user turns them on`() = runTest {
        val settings = SettingsRepository(ApplicationProvider.getApplicationContext())
        assertFalse(settings.tripRemindersEnabled.first())

        settings.setTripRemindersEnabled(true)
        assertTrue(settings.tripRemindersEnabled.first())

        settings.setTripRemindersEnabled(false)
        assertFalse(settings.tripRemindersEnabled.first())
    }
}
