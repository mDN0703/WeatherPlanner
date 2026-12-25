package com.example.weathertripplanner.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.weathertripplanner.WeatherTripPlannerApp
import com.example.weathertripplanner.domain.logic.TripReminder
import com.example.weathertripplanner.domain.model.TemperatureUnit
import java.time.LocalDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

/** Shows one reminder to the user. The worker does not know how it looks. */
fun interface ReminderNotifier {
    fun show(reminder: TripReminder, temperatureUnit: TemperatureUnit)
}

/** Reminds about the trips that start tomorrow, even when the app is closed. */
class TripReminderWorker(
    context: Context,
    parameters: WorkerParameters,
) : CoroutineWorker(context, parameters) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as WeatherTripPlannerApp).container

        val isDone = try {
            val unit = container.settingsRepository.temperatureUnit.first()
            container.reminderRepository.getReminders(LocalDateTime.now())
                .forEach { container.reminderNotifier.show(it, unit) }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // For example, the database could not be opened. Never crash in the background.
            Log.w(TAG, "Trip reminder failed", e)
            if (runAttemptCount < MAX_RETRIES) return Result.retry()
            false
        }

        // Plan the next evening, so the time does not slowly move away from 19:00.
        // The "Check now" job does not touch the evening plan.
        if (TAG_EVENING in tags) container.workManagerScheduler.scheduleTripReminders()

        return if (isDone) Result.success() else Result.failure()
    }

    companion object {
        const val TAG_EVENING = "evening-reminder"
        private const val MAX_RETRIES = 3
        private const val TAG = "TripReminderWorker"
    }
}
